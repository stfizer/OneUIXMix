package io.github.soclear.oneuix.ui

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.soclear.oneuix.common.IgnoreUnknownKeysJson
import io.github.soclear.oneuix.common.Preference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import java.io.InputStream
import java.io.OutputStream

class SettingViewModel(application: Application) : ViewModel() {

    private val dataStore: DataStore<Preference> = application.dataStore
    private val rebootPending = RebootPendingStore(application)

    val preference = dataStore.data.stateIn(
        scope = viewModelScope, started = SharingStarted.Eagerly, initialValue = Preference()
    )

    /** 已改动但尚未软重启生效的偏好 key 集合 */
    private val _pendingRebootKeys = MutableStateFlow(rebootPending.refresh())
    val pendingRebootKeys: StateFlow<Set<String>> = _pendingRebootKeys.asStateFlow()

    fun refreshPendingReboot() {
        _pendingRebootKeys.value = rebootPending.refresh()
    }

    fun updateData(nextPreference: (currentPreference: Preference) -> Preference) {
        viewModelScope.launch {
            dataStore.updateData { current ->
                val next = nextPreference(current)
                rebootPending.onPreferenceChanged(current, next)
                next
            }
            refreshPendingReboot()
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun backupTo(output: OutputStream) = withContext(Dispatchers.IO) {
        IgnoreUnknownKeysJson.encodeToStream(
            Preference.serializer(),
            dataStore.data.first(),
            output
        )
    }

    @OptIn(ExperimentalSerializationApi::class)
    suspend fun restoreFrom(input: InputStream) = withContext(Dispatchers.IO) {
        val restored = IgnoreUnknownKeysJson.decodeFromStream<Preference>(input)
        val current = dataStore.data.first()
        rebootPending.onPreferenceChanged(current, restored)
        dataStore.updateData { restored }
        refreshPendingReboot()
    }
}
