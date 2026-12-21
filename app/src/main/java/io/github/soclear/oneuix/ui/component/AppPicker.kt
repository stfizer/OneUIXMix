package io.github.soclear.oneuix.ui.component

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import io.github.soclear.oneuix.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class PickerApp(val info: ApplicationInfo, val label: String)

@Composable
fun AppPicker(
    selectedPackages: Set<String>,
    onSelectionChange: (Set<String>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    singleSelection: Boolean = false,
    launchableOnly: Boolean = false,
    excludedPackages: Set<String> = emptySet(),
) {
    val packageManager = LocalContext.current.applicationContext.packageManager
    var query by rememberSaveable { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<PickerApp>?>(null) }
    val filteredApps = remember(apps, query, selectedPackages) {
        val search = query.trim()
        val (selectedApps, otherApps) = apps.orEmpty().filter {
            it.label.contains(search, ignoreCase = true) ||
                it.info.packageName.contains(search, ignoreCase = true)
        }.partition { it.info.packageName in selectedPackages }
        selectedApps + otherApps
    }

    val isWindowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(isWindowFocused, launchableOnly, excludedPackages) {
        // Reload when returning from the app-list permission dialog.
        if (isWindowFocused) {
            apps = withContext(Dispatchers.IO) {
                packageManager.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
                    .filter {
                        it.packageName !in excludedPackages &&
                            (!launchableOnly || (it.enabled && packageManager.getLaunchIntentForPackage(it.packageName) != null))
                    }
                    .map { PickerApp(it, it.loadLabel(packageManager).toString()) }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
            }
        }
    }

    OneUIPage(
        title = stringResource(R.string.app_picker_title),
        onBack = onBack,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                placeholder = {
                    Text(
                        text = stringResource(R.string.app_picker_search_hint),
                        color = OneUIImageDim
                    )
                },
                shape = RoundedCornerShape(26.dp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = OneUICardColor,
                    unfocusedContainerColor = OneUICardColor,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = OneUIBlue
                )
            )
            Text(
                text = stringResource(R.string.app_picker_selected_count, selectedPackages.size),
                color = OneUIImageDim,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 26.dp, end = 20.dp, top = 4.dp, bottom = 4.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                when {
                    apps == null -> CircularProgressIndicator(color = OneUIBlue)
                    filteredApps.isEmpty() -> Text(
                        text = stringResource(R.string.app_picker_empty),
                        color = OneUIImageDim
                    )

                    else -> LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(OneUICardColor)
                    ) {
                        items(filteredApps, key = { it.info.packageName }) { app ->
                            val packageName = app.info.packageName
                            val checked = packageName in selectedPackages
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .toggleable(
                                        value = checked,
                                        role = Role.Checkbox,
                                        onValueChange = { selected ->
                                            onSelectionChange(
                                                if (singleSelection) setOf(packageName)
                                                else if (selected) selectedPackages + packageName
                                                else selectedPackages - packageName
                                            )
                                        }
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AppPickerIcon(app.info, packageManager)
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = packageName,
                                            color = OneUIImageDim,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = null,
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = OneUIBlue,
                                            uncheckedColor = Color(0xFF6E6E72),
                                            checkmarkColor = Color.White
                                        )
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                                    thickness = 0.5.dp,
                                    color = OneUIDividerColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppPickerIcon(
    info: ApplicationInfo,
    packageManager: PackageManager
) {
    val iconSizePx = with(LocalDensity.current) { 40.dp.roundToPx() }
    val icon by produceState<ImageBitmap?>(null, info, packageManager, iconSizePx) {
        value = withContext(Dispatchers.IO) {
            info.loadIcon(packageManager)
                .toBitmap(width = iconSizePx, height = iconSizePx)
                .asImageBitmap()
        }
    }
    Box(modifier = Modifier.size(40.dp)) {
        icon?.let { Image(bitmap = it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
    }
}
