package me.marosi.inputs.ui

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import me.marosi.inputs.appGraph
import me.marosi.inputs.catalog.IconPreset
import me.marosi.inputs.data.DailyPhoto
import me.marosi.inputs.model.AutoSelectPolicy
import me.marosi.inputs.model.HomeBackground
import me.marosi.inputs.model.LauncherSettings
import me.marosi.inputs.model.PhotoSource
import me.marosi.inputs.model.ResolvedSource
import me.marosi.inputs.model.SourceOrder
import me.marosi.inputs.model.SourceOverride
import me.marosi.inputs.model.SourceResolver
import me.marosi.inputs.model.automatic
import me.marosi.inputs.model.isPhoto
import me.marosi.inputs.model.nextRandomPhotoSource
import me.marosi.inputs.model.photoSource
import me.marosi.inputs.model.withPreset
import me.marosi.inputs.service.HomeButtonService
import me.marosi.inputs.service.HomeGuard
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Screens of the single-activity UI. The back stack lives in the ViewModel. */
sealed interface Screen {
    val key: String

    data object Home : Screen { override val key = "home" }
    data object Settings : Screen { override val key = "settings" }
    data class SourceEdit(val id: String) : Screen { override val key = "edit:$id" }
    data class Rename(val id: String) : Screen { override val key = "rename:$id" }
    data class DevicePicker(val id: String) : Screen { override val key = "device:$id" }
    data class IconPicker(val id: String) : Screen { override val key = "icons:$id" }
    data class ColorPicker(val id: String) : Screen { override val key = "colors:$id" }
    data object Reorder : Screen { override val key = "reorder" }
    data object DefaultPicker : Screen { override val key = "default" }
    data object DelayPicker : Screen { override val key = "delay" }
    data object ClockPicker : Screen { override val key = "clock" }
    data object AutoSelect : Screen { override val key = "autoselect" }
    data object BackgroundPicker : Screen { override val key = "background" }
    data object SolidColorPicker : Screen { override val key = "solidcolor" }
    data object HomeButton : Screen { override val key = "homebutton" }
    data object AiSetup : Screen { override val key = "aisetup" }
    data object AdbSetup : Screen { override val key = "adbsetup" }
    data class RemoteButtonsConsent(val next: RemoteButtonsStep) : Screen { override val key = "consent:$next" }
}

data class LauncherState(
    val loaded: Boolean = false,
    val settings: LauncherSettings = LauncherSettings(),
    val all: List<ResolvedSource> = emptyList(),
    val home: List<ResolvedSource> = emptyList(),
) {
    fun source(id: String?): ResolvedSource? = all.firstOrNull { it.id == id }
}

/** A running auto-select countdown. [token] changes for every new countdown. */
data class Countdown(val targetId: String, val durationMillis: Long, val token: Long)

data class SystemStatus(
    val isDefaultHome: Boolean = false,
    val isHomeServiceEnabled: Boolean = false,
    val hasStockHome: Boolean = false,
)

/** Where turning on the remote buttons service continues after the user agrees to it. */
enum class RemoteButtonsStep { ACCESSIBILITY_SETTINGS, AI_SETUP, TERMINAL_SETUP }

/** A TV settings page the app opened, whose instructions are shown beside it. */
enum class SettingsGuide { ACCESSIBILITY, ABOUT, DEVELOPER }

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val graph = application.appGraph

    val state: StateFlow<LauncherState> = combine(graph.settings.settings, graph.sources.sources) { settings, sources ->
        val all = SourceResolver.resolve(sources, settings)
        LauncherState(
            loaded = true,
            settings = settings,
            all = all,
            home = SourceResolver.visibleOnHome(all, settings),
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, LauncherState())

    private val _backStack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val backStack: StateFlow<List<Screen>> = _backStack.asStateFlow()

    private val _countdown = MutableStateFlow<Countdown?>(null)
    val countdown: StateFlow<Countdown?> = _countdown.asStateFlow()

    private val _system = MutableStateFlow(SystemStatus())
    val system: StateFlow<SystemStatus> = _system.asStateFlow()

    /**
     * Which TV settings page is open on top of a setup screen, if any. Android TV slides them in as a
     * panel from the right, so the screen shows what to do there on the left instead of its list.
     */
    private val _settingsGuide = MutableStateFlow<SettingsGuide?>(null)
    val settingsGuide: StateFlow<SettingsGuide?> = _settingsGuide.asStateFlow()

    /** Incremented whenever Home is pressed, so the home screen can reset its focus. */
    private val _homeVisits = MutableStateFlow(0L)
    val homeVisits: StateFlow<Long> = _homeVisits.asStateFlow()

    /** The source the random background shows; a new one is picked each time Home opens. */
    private val randomPhotoSource = MutableStateFlow(nextRandomPhotoSource(previous = null, available = emptySet()))

    /** The photo for the chosen background, once it has loaded; null for the plain backgrounds. */
    val photo: StateFlow<DailyPhoto?> = combine(state.map { it.settings.background }, randomPhotoSource, graph.photos.photos) { background, pick, photos ->
        background.photoSource(pick)?.let(photos::get)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Every source's last photo, for the previews in the background picker. */
    val photos: StateFlow<Map<PhotoSource, DailyPhoto>> = graph.photos.photos

    fun loadPhotoPreviews() = graph.photos.loadPreviews()

    /** Photo backgrounds can only be picked while online; a chosen one keeps its last photo offline. */
    val isOnline: StateFlow<Boolean> = graph.network.isOnline

    /** A newer version on GitHub, if there is one. */
    val newerVersion: StateFlow<String?> = graph.updates.newerVersion
    val currentVersion: String get() = graph.updates.currentVersion

    fun checkForUpdate() = graph.updates.check()

    /** Opens the Play Store listing when the Play Store installed this app; otherwise does nothing. */
    fun openUpdate() {
        if (graph.updates.isFromPlayStore) graph.switcher.openPlayStoreListing(getApplication())
    }

    /** Last focused item per screen, so going back restores the focus where the user left it. */
    val focusMemory: MutableMap<String, String> = mutableMapOf()

    private var autoSelectArmed = false
    private var countdownJob: Job? = null
    private var countdownToken = 0L

    /**
     * Picks up the remote buttons service being turned on or off while the app stays in front, such as
     * when an AI assistant or the user runs the adb command during the computer setup.
     */
    private val accessibilityObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refreshSystemStatus()
    }

    init {
        viewModelScope.launch {
            state.collect { maybeStartCountdown(it) }
        }
        viewModelScope.launch {
            // Photos change with the day even while the home screen stays open, so this checks every
            // hour (a refresh does nothing until the day changes). collectLatest stops the loop when
            // the background changes.
            state.map { it.settings.background }.distinctUntilChanged().collectLatest { background ->
                while (background.isPhoto) {
                    refreshPhoto()
                    delay(untilNextHour())
                }
            }
        }
        application.contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
            false,
            accessibilityObserver,
        )
    }

    override fun onCleared() {
        getApplication<Application>().contentResolver.unregisterContentObserver(accessibilityObserver)
    }

    // region Navigation

    fun navigate(screen: Screen) {
        cancelCountdown()
        _backStack.value = _backStack.value + screen
    }

    /** Returns false when already on the root screen. */
    fun back(): Boolean {
        val stack = _backStack.value
        if (stack.size <= 1) return false
        _backStack.value = stack.dropLast(1)
        return true
    }

    // endregion

    // region Home & auto-select

    /** The launcher was brought up by the Home button (or launched fresh). */
    fun onHomeRequested() {
        _backStack.value = listOf(Screen.Home)
        focusMemory.remove(Screen.Home.key)
        autoSelectArmed = true
        graph.sources.refresh()
        if (state.value.settings.background == HomeBackground.RANDOM_PHOTO) {
            randomPhotoSource.value = nextRandomPhotoSource(randomPhotoSource.value, graph.photos.photos.value.keys)
        }
        refreshPhoto()
        maybeStartCountdown(state.value)
        _homeVisits.value += 1
    }

    /** Opened from the service's settings button in the TV's accessibility settings: Settings › Remote buttons. */
    fun openHomeButtonSettings() {
        cancelCountdown()
        autoSelectArmed = false
        closeSettingsGuide()
        // Start from the top of the screen rather than wherever focus was on an earlier visit.
        focusMemory.remove(Screen.HomeButton.key)
        _backStack.value = listOf(Screen.Home, Screen.Settings, Screen.HomeButton)
    }

    fun onUserInteraction() {
        autoSelectArmed = false
        cancelCountdown()
    }

    fun cancelCountdown() {
        countdownJob?.cancel()
        countdownJob = null
        _countdown.value = null
    }

    private fun maybeStartCountdown(current: LauncherState) {
        if (!autoSelectArmed || !current.loaded) return
        autoSelectArmed = false
        val isOnHome = _backStack.value.lastOrNull() == Screen.Home
        if (!isOnHome) return
        val target = AutoSelectPolicy.target(current.home, current.settings) ?: return
        val durationMillis = current.settings.autoSelectSeconds.coerceAtLeast(1) * 1000L
        countdownJob?.cancel()
        val countdown = Countdown(target.id, durationMillis, ++countdownToken)
        _countdown.value = countdown
        countdownJob = viewModelScope.launch {
            delay(durationMillis)
            val isStillCurrent = _countdown.value == countdown
            _countdown.value = null
            val fresh = state.value.home.firstOrNull { it.id == target.id }
            if (isStillCurrent && fresh != null) switchTo(fresh)
        }
    }

    fun switchTo(source: ResolvedSource) {
        cancelCountdown()
        updateSettings { it.copy(lastUsedSourceId = source.id) }
        // Otherwise "Replace the TV home screen" would bring this launcher straight back.
        if (source.isTvHome) HomeGuard.stockHomeAllowed = true
        graph.switcher.switchTo(getApplication(), source)
    }

    // endregion

    // region System

    fun openTvSettings() = graph.switcher.openTvSettings(getApplication())

    /**
     * Every way of turning on the remote buttons service starts here. Google Play requires the user
     * to read what the accessibility service does and agree before being asked to enable it.
     */
    fun startRemoteButtonsSetup(step: RemoteButtonsStep) {
        if (state.value.settings.remoteButtonsConsent) continueRemoteButtonsSetup(step)
        else navigate(Screen.RemoteButtonsConsent(step))
    }

    fun acceptRemoteButtonsConsent(step: RemoteButtonsStep) {
        updateSettings { it.copy(remoteButtonsConsent = true) }
        back()
        continueRemoteButtonsSetup(step)
    }

    private fun continueRemoteButtonsSetup(step: RemoteButtonsStep) = when (step) {
        RemoteButtonsStep.ACCESSIBILITY_SETTINGS -> openAccessibilitySettings()
        RemoteButtonsStep.AI_SETUP -> navigate(Screen.AiSetup)
        RemoteButtonsStep.TERMINAL_SETUP -> navigate(Screen.AdbSetup)
    }

    private fun openAccessibilitySettings() {
        _settingsGuide.value = SettingsGuide.ACCESSIBILITY
        graph.switcher.openAccessibilitySettings(getApplication())
    }

    fun closeSettingsGuide() {
        _settingsGuide.value = null
    }

    /** Called when the activity comes back to the front, for example after the accessibility panel closes. */
    fun onResumed() {
        closeSettingsGuide()
        refreshSystemStatus()
    }

    private fun refreshPhoto() {
        val background = state.value.settings.background
        // The random background keeps every source's photo of the day ready, so switching is instant.
        if (background == HomeBackground.RANDOM_PHOTO) PhotoSource.entries.forEach(graph.photos::refresh)
        else background.photoSource?.let(graph.photos::refresh)
    }

    private fun untilNextHour(): Long {
        val now = java.time.LocalDateTime.now()
        val next = now.truncatedTo(java.time.temporal.ChronoUnit.HOURS).plusHours(1)
        // A few seconds late, so the new hour has surely started.
        return java.time.Duration.between(now, next).toMillis() + 5_000
    }

    fun openHomeAppSettings() = graph.switcher.openHomeAppSettings(getApplication())

    fun openAboutSettings() {
        _settingsGuide.value = SettingsGuide.ABOUT
        graph.switcher.openAboutSettings(getApplication())
    }

    fun openDeveloperSettings() {
        _settingsGuide.value = SettingsGuide.DEVELOPER
        graph.switcher.openDeveloperSettings(getApplication())
    }

    fun openStockHome(): Boolean {
        HomeGuard.stockHomeAllowed = true
        return graph.switcher.openStockHome(getApplication())
    }

    fun refreshSystemStatus() {
        val app = getApplication<Application>()
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val defaultHome = app.packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
        val serviceComponent = ComponentName(app, HomeButtonService::class.java)
        val enabledServices = Settings.Secure.getString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val isServiceEnabled = enabledServices.split(':').any { entry ->
            val component = ComponentName.unflattenFromString(entry)
            component == serviceComponent
        }
        _system.value = SystemStatus(
            isDefaultHome = defaultHome == app.packageName,
            isHomeServiceEnabled = isServiceEnabled,
            hasStockHome = graph.switcher.stockHomeComponent() != null,
        )
        graph.sources.refresh()
    }

    // endregion

    // region Settings

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { graph.settings.update(transform) }
    }

    fun updateOverride(id: String, transform: (SourceOverride) -> SourceOverride) =
        updateSettings { it.withOverride(id, transform) }

    fun rename(id: String, name: String?) = updateOverride(id) { it.copy(name = name?.trim()?.takeIf(String::isNotEmpty)) }

    fun setGlyph(id: String, glyph: String?) = updateOverride(id) { it.copy(glyph = glyph) }

    /** Sets name, icon and colour from a catalogue device, or back to what the TV detected when [preset] is null. */
    fun applyDevice(source: ResolvedSource, preset: IconPreset?) = updateOverride(source.id) {
        if (preset == null) it.automatic() else it.withPreset(preset, source.detectedName, source.detectedAppearance)
    }

    fun setPalette(id: String, palette: String?) = updateOverride(id) { it.copy(palette = palette) }

    fun setHidden(source: ResolvedSource, hidden: Boolean) = updateOverride(source.id) {
        val matchesDefault = hidden == source.source.hiddenByDefault
        it.copy(hidden = if (matchesDefault) null else hidden)
    }

    fun setDefault(id: String?) = updateSettings { it.copy(defaultSourceId = id) }

    fun move(id: String, delta: Int) = updateSettings { settings ->
        // Recompute from the latest saved order so quick repeated moves don't race the UI state.
        val ids = state.value.all.map { it.id }
        val currentOrder = SourceOrder.apply(ids, settings.order) { it }
        settings.copy(order = SourceOrder.move(currentOrder, id, delta))
    }

    // endregion
}
