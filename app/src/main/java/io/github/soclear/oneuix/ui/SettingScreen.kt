package io.github.soclear.oneuix.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.soclear.oneuix.R
import io.github.soclear.oneuix.ui.category.AboutPane
import io.github.soclear.oneuix.ui.category.Category
import io.github.soclear.oneuix.ui.category.DetailPaneAndroid
import io.github.soclear.oneuix.ui.category.DetailPaneBrowser
import io.github.soclear.oneuix.ui.category.DetailPaneCalendar
import io.github.soclear.oneuix.ui.category.DetailPaneCall
import io.github.soclear.oneuix.ui.category.DetailPaneCamera
import io.github.soclear.oneuix.ui.category.DetailPaneDualApp
import io.github.soclear.oneuix.ui.category.DetailPaneGalaxyStore
import io.github.soclear.oneuix.ui.category.DetailPaneGallery
import io.github.soclear.oneuix.ui.category.DetailPaneHealthMonitor
import io.github.soclear.oneuix.ui.category.DetailPaneMessaging
import io.github.soclear.oneuix.ui.category.DetailPaneNotes
import io.github.soclear.oneuix.ui.category.DetailPanePhotoRetouching
import io.github.soclear.oneuix.ui.category.DetailPaneSettings
import io.github.soclear.oneuix.ui.category.DetailPaneSketchBook
import io.github.soclear.oneuix.ui.category.DetailPaneSystemUI
import io.github.soclear.oneuix.ui.category.DetailPaneVideo
import io.github.soclear.oneuix.ui.category.DetailPaneWatchManager
import io.github.soclear.oneuix.ui.category.DetailPaneWeather
import io.github.soclear.oneuix.ui.category.ExtraPaneNetworkSpeed
import io.github.soclear.oneuix.ui.category.ListPaneCategory
import io.github.soclear.oneuix.ui.category.onAndroidEvent
import io.github.soclear.oneuix.ui.category.onBrowserEvent
import io.github.soclear.oneuix.ui.category.onCalendarEvent
import io.github.soclear.oneuix.ui.category.onCallEvent
import io.github.soclear.oneuix.ui.category.onCameraEvent
import io.github.soclear.oneuix.ui.category.onDualAppEvent
import io.github.soclear.oneuix.ui.category.onGalaxyStoreEvent
import io.github.soclear.oneuix.ui.category.onGalleryEvent
import io.github.soclear.oneuix.ui.category.onHealthMonitorEvent
import io.github.soclear.oneuix.ui.category.onMessagingEvent
import io.github.soclear.oneuix.ui.category.onNotesEvent
import io.github.soclear.oneuix.ui.category.onPhotoRetouchingEvent
import io.github.soclear.oneuix.ui.category.onSettingsEvent
import io.github.soclear.oneuix.ui.category.SettingsEvent
import io.github.soclear.oneuix.ui.category.onSketchBookEvent
import io.github.soclear.oneuix.ui.category.onSystemUIEvent
import io.github.soclear.oneuix.ui.category.onVideoEvent
import io.github.soclear.oneuix.ui.category.onWatchManagerEvent
import io.github.soclear.oneuix.ui.category.onWeatherEvent
import io.github.soclear.oneuix.ui.category.DetailPaneWallet
import io.github.soclear.oneuix.ui.category.DetailPaneSamsungHealth
import io.github.soclear.oneuix.ui.category.onWalletEvent
import io.github.soclear.oneuix.ui.category.onSamsungHealthEvent
import io.github.soclear.oneuix.ui.component.AppPicker
import io.github.soclear.oneuix.ui.component.OneUIPage
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun SettingScreen(viewModel: SettingViewModel, modifier: Modifier = Modifier) {
    val scaffoldNavigator = rememberListDetailPaneScaffoldNavigator<SettingDestination>()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val preference by viewModel.preference.collectAsStateWithLifecycle()
    val pendingRebootKeys by viewModel.pendingRebootKeys.collectAsStateWithLifecycle()
    var selectedCategory by rememberSaveable { mutableStateOf<Category?>(null) }
    var showAbout by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refreshPendingReboot() }

    fun navigateToExtra(destination: SettingDestination.Extra) {
        scope.launch {
            scaffoldNavigator.navigateTo(ListDetailPaneScaffoldRole.Extra, destination)
        }
    }

    val onBack: () -> Unit = { scope.launch { scaffoldNavigator.navigateBack() } }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            scope.launch {
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    viewModel.backupTo(stream)
                }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            scope.launch {
                context.contentResolver.openInputStream(it)?.use { stream ->
                    try {
                        viewModel.restoreFrom(stream)
                    } catch (_: Throwable) {
                        Toast.makeText(context, R.string.restore_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    NavigableListDetailPaneScaffold(
        navigator = scaffoldNavigator,
        listPane = {
            AnimatedPane {
                ListPaneCategory(
                    onItemClick = { category ->
                        showAbout = false
                        selectedCategory = category
                        scope.launch {
                            scaffoldNavigator.navigateTo(
                                ListDetailPaneScaffoldRole.Detail,
                                SettingDestination.Detail(category)
                            )
                        }
                    },
                    onAboutClick = {
                        showAbout = true
                        scope.launch {
                            scaffoldNavigator.navigateTo(
                                ListDetailPaneScaffoldRole.Detail,
                                SettingDestination.About
                            )
                        }
                    },
                    onBackup = {
                        val name = "OneUIXMix_backup_${
                            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
                        }.json"
                        backupLauncher.launch(name)
                    },
                    onRestore = { restoreLauncher.launch(arrayOf("application/json")) }
                )
            }
        },
        detailPane = {
            AnimatedPane {
                if (showAbout) {
                    AboutPane(onBack = onBack)
                } else selectedCategory?.let { category ->
                    OneUIPage(
                        title = stringResource(categoryTitleRes(category)),
                        onBack = onBack
                    ) {
                    when (category) {
                        Category.Android -> DetailPaneAndroid(
                            uiState = preference.android,
                            onEvent = viewModel::onAndroidEvent,
                            pendingRebootKeys = pendingRebootKeys
                        )

                        Category.SystemUI -> DetailPaneSystemUI(
                            uiState = preference.systemUI,
                            onEvent = viewModel::onSystemUIEvent,
                            onNavigateToNetworkSpeed = {
                                navigateToExtra(SettingDestination.Extra.NetworkSpeed)
                            }
                        )

                        Category.Settings -> DetailPaneSettings(
                            uiState = preference.settings,
                            uiStateOther = preference.other,
                            onEvent = viewModel::onSettingsEvent,
                            onNavigateToScreenshotDetectionApps = {
                                navigateToExtra(SettingDestination.Extra.HideScreenshotDetectionApps)
                            },
                            pendingRebootKeys = pendingRebootKeys
                        )

                        Category.Call -> DetailPaneCall(
                            uiState = preference.call,
                            onEvent = viewModel::onCallEvent
                        )

                        Category.Camera -> DetailPaneCamera(
                            uiState = preference.camera,
                            onEvent = viewModel::onCameraEvent
                        )

                        Category.Browser -> DetailPaneBrowser(
                            uiState = preference.other,
                            onEvent = viewModel::onBrowserEvent
                        )

                        Category.Calendar -> DetailPaneCalendar(
                            uiState = preference.other,
                            onEvent = viewModel::onCalendarEvent
                        )

                        Category.DualApp -> DetailPaneDualApp(
                            uiState = preference.other,
                            onEvent = viewModel::onDualAppEvent
                        )

                        Category.Gallery -> DetailPaneGallery(
                            uiState = preference.other,
                            onEvent = viewModel::onGalleryEvent
                        )

                        Category.GalaxyStore -> DetailPaneGalaxyStore(
                            uiState = preference.other,
                            onEvent = viewModel::onGalaxyStoreEvent
                        )

                        Category.HealthMonitor -> DetailPaneHealthMonitor(
                            uiState = preference.other,
                            onEvent = viewModel::onHealthMonitorEvent
                        )

                        Category.Messaging -> DetailPaneMessaging(
                            uiState = preference.other,
                            onEvent = viewModel::onMessagingEvent
                        )

                        Category.Notes -> DetailPaneNotes(
                            uiState = preference.other,
                            onEvent = viewModel::onNotesEvent
                        )

                        Category.PhotoRetouching -> DetailPanePhotoRetouching(
                            uiState = preference.other,
                            onEvent = viewModel::onPhotoRetouchingEvent
                        )

                        Category.SketchBook -> DetailPaneSketchBook(
                            uiState = preference.other,
                            onEvent = viewModel::onSketchBookEvent
                        )

                        Category.Video -> DetailPaneVideo(
                            uiState = preference.other,
                            onEvent = viewModel::onVideoEvent
                        )

                        Category.WatchManager -> DetailPaneWatchManager(
                            uiState = preference.other,
                            onEvent = viewModel::onWatchManagerEvent
                        )

                        Category.Weather -> DetailPaneWeather(
                            uiState = preference.other,
                            onEvent = viewModel::onWeatherEvent
                        )

                        Category.Wallet -> DetailPaneWallet(
                            uiState = preference.other,
                            onEvent = viewModel::onWalletEvent
                        )

                        Category.SamsungHealth -> DetailPaneSamsungHealth(
                            uiState = preference.other,
                            onEvent = viewModel::onSamsungHealthEvent
                        )
                    }
                    }
                }
            }
        },
        extraPane = {
            AnimatedPane {
                when (scaffoldNavigator.currentDestination?.contentKey) {
                    SettingDestination.Extra.NetworkSpeed -> ExtraPaneNetworkSpeed(
                        uiState = preference.systemUI,
                        onEvent = viewModel::onSystemUIEvent,
                        onBack = onBack
                    )

                    SettingDestination.Extra.HideScreenshotDetectionApps -> AppPicker(
                        selectedPackages = preference.other.hideScreenshotDetectionPackages,
                        onSelectionChange = { viewModel.onSettingsEvent(SettingsEvent.HideScreenshotDetectionPackages(it)) },
                        onBack = onBack
                    )

                    else -> Unit
                }
            }
        },
        modifier = modifier.fillMaxSize(),
    )
}

private fun categoryTitleRes(category: Category): Int = when (category) {
    Category.Android -> R.string.category_android
    Category.SystemUI -> R.string.category_systemui
    Category.Settings -> R.string.category_settings
    Category.Call -> R.string.category_call
    Category.Camera -> R.string.category_camera
    Category.Browser -> R.string.category_browser
    Category.Calendar -> R.string.category_calendar
    Category.DualApp -> R.string.category_dual_app
    Category.Gallery -> R.string.category_gallery
    Category.GalaxyStore -> R.string.category_galaxy_store
    Category.HealthMonitor -> R.string.category_health_monitor
    Category.Messaging -> R.string.category_messaging
    Category.Notes -> R.string.category_notes
    Category.PhotoRetouching -> R.string.category_photo_retouching
    Category.SketchBook -> R.string.category_sketch_book
    Category.Video -> R.string.category_video
    Category.WatchManager -> R.string.category_watch_manager
    Category.Weather -> R.string.category_weather
    Category.Wallet -> R.string.category_wallet
    Category.SamsungHealth -> R.string.category_shealth
}
