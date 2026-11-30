package me.marosi.inputs.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import me.marosi.inputs.ui.home.HomeScreen
import me.marosi.inputs.ui.icons.LocalGlassAvatars
import me.marosi.inputs.ui.settings.AdbSetupScreen
import me.marosi.inputs.ui.settings.AiSetupScreen
import me.marosi.inputs.ui.settings.AutoSelectScreen
import me.marosi.inputs.ui.settings.BackgroundPickerScreen
import me.marosi.inputs.ui.settings.ClockPickerScreen
import me.marosi.inputs.ui.settings.ColorPickerScreen
import me.marosi.inputs.ui.settings.DefaultPickerScreen
import me.marosi.inputs.ui.settings.DelayPickerScreen
import me.marosi.inputs.ui.settings.DevicePickerScreen
import me.marosi.inputs.ui.settings.HomeButtonScreen
import me.marosi.inputs.ui.settings.IconPickerScreen
import me.marosi.inputs.ui.settings.RenameScreen
import me.marosi.inputs.ui.settings.RemoteButtonsConsentScreen
import me.marosi.inputs.ui.settings.ReorderScreen
import me.marosi.inputs.ui.settings.SettingsScreen
import me.marosi.inputs.ui.settings.SolidColorPickerScreen
import me.marosi.inputs.ui.settings.SourceEditScreen
import me.marosi.inputs.ui.theme.backgroundBrush

@Composable
fun LauncherApp(viewModel: LauncherViewModel, onExit: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backStack by viewModel.backStack.collectAsStateWithLifecycle()
    val countdown by viewModel.countdown.collectAsStateWithLifecycle()
    val system by viewModel.system.collectAsStateWithLifecycle()
    val homeVisits by viewModel.homeVisits.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val screen = backStack.last()

    BackHandler {
        val wentBack = viewModel.back()
        if (!wentBack) {
            viewModel.cancelCountdown()
            onExit()
        }
    }

    CompositionLocalProvider(LocalGlassAvatars provides state.settings.glassIcons) {
        Box(modifier = Modifier.fillMaxSize().background(state.settings.backgroundBrush())) {
            key(screen.key) {
                val alpha = remember { Animatable(0f) }
                LaunchedEffect(Unit) { alpha.animateTo(1f, tween(220)) }
                Box(modifier = Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }) {
                    when (screen) {
                        Screen.Home -> HomeScreen(
                            state = state,
                            countdown = countdown,
                            photo = photo,
                            homeVisit = homeVisits,
                            focusMemory = viewModel.focusMemory,
                            onSwitch = viewModel::switchTo,
                            onOpenSettings = { viewModel.navigate(Screen.Settings) },
                            onEnableDemo = { viewModel.updateSettings { it.copy(demoMode = true) } },
                        )
                        Screen.Settings -> SettingsScreen(viewModel, state, system)
                        is Screen.SourceEdit -> SourceEditScreen(viewModel, state, screen.id)
                        is Screen.Rename -> RenameScreen(viewModel, state, screen.id)
                        is Screen.DevicePicker -> DevicePickerScreen(viewModel, state, screen.id)
                        is Screen.IconPicker -> IconPickerScreen(viewModel, state, screen.id)
                        is Screen.ColorPicker -> ColorPickerScreen(viewModel, state, screen.id)
                        Screen.Reorder -> ReorderScreen(viewModel, state)
                        Screen.DefaultPicker -> DefaultPickerScreen(viewModel, state)
                        Screen.DelayPicker -> DelayPickerScreen(viewModel, state)
                        Screen.ClockPicker -> ClockPickerScreen(viewModel, state)
                        Screen.AutoSelect -> AutoSelectScreen(viewModel, state)
                        Screen.HomeButton -> HomeButtonScreen(viewModel, state, system)
                        Screen.BackgroundPicker -> BackgroundPickerScreen(viewModel, state, photos)
                        Screen.SolidColorPicker -> SolidColorPickerScreen(viewModel, state)
                        Screen.AiSetup -> AiSetupScreen(viewModel)
                        Screen.AdbSetup -> AdbSetupScreen(viewModel)
                        is Screen.RemoteButtonsConsent -> RemoteButtonsConsentScreen(viewModel, screen.next)
                    }
                }
            }
        }
    }
}
