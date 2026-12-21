package io.github.soclear.oneuix

import android.app.Application
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import io.github.soclear.oneuix.ui.SettingScreen
import io.github.soclear.oneuix.ui.SettingViewModel
import io.github.soclear.oneuix.ui.theme.OneUIXTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setSettingScreen()
    }

    private fun setSettingScreen() {
        val viewModel: SettingViewModel by viewModels {
            SettingViewModelFactory(this.application)
        }

        setContent {
            OneUIXTheme(darkTheme = true) {
                SettingScreen(viewModel = viewModel, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

private class SettingViewModelFactory(private val application: Application) :
    ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SettingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST") return SettingViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
