package dev.orbix.launcher.ui.viewmodel

import android.app.Application
import android.content.pm.LauncherApps
import android.os.UserHandle
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.orbix.launcher.data.local.LauncherPreferences
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.AppPair
import dev.orbix.launcher.data.model.AppShortcutItem
import dev.orbix.launcher.data.model.DarkModeStrategy
import dev.orbix.launcher.data.model.HomeMode
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.model.LauncherSettings
import dev.orbix.launcher.data.model.SystemTelemetry
import dev.orbix.launcher.data.repository.AppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class LauncherUiState(
    val apps: List<AppInfo> = emptyList(),
    val visibleApps: List<AppInfo> = emptyList(),
    val dockApps: List<AppInfo> = emptyList(),
    val icons: Map<String, ImageBitmap> = emptyMap(),
    val searchQuery: String = "",
    val settings: LauncherSettings = LauncherSettings(),
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val selectedAppForMenu: AppInfo? = null,
    val selectedAppShortcuts: List<AppShortcutItem> = emptyList()
)

private data class CoreLauncherData(
    val apps: List<AppInfo>,
    val icons: Map<String, ImageBitmap>,
    val query: String,
    val settings: LauncherSettings
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    val repository = AppRepository(application)
    private val prefs = LauncherPreferences(application)

    private val _apps = MutableStateFlow(emptyList<AppInfo>())
    private val _icons = MutableStateFlow(emptyMap<String, ImageBitmap>())
    private val _searchQuery = MutableStateFlow("")
    private val _telemetry = MutableStateFlow(repository.getTelemetry())
    private val _selectedApp = MutableStateFlow<AppInfo?>(null)
    private val _shortcuts = MutableStateFlow(emptyList<AppShortcutItem>())

    val settingsFlow: StateFlow<LauncherSettings> = prefs.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        LauncherSettings()
    )

    private val coreDataFlow = combine(
        _apps,
        _icons,
        _searchQuery,
        settingsFlow
    ) { apps, icons, query, settings ->
        CoreLauncherData(apps, icons, query, settings)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        coreDataFlow,
        _telemetry,
        _selectedApp,
        _shortcuts
    ) { core, telemetry, selected, shortcuts ->
        val visible = core.apps.filter { app ->
            !core.settings.hiddenPackages.contains(app.packageName) &&
                (core.query.isBlank() || app.label.contains(core.query, ignoreCase = true))
        }

        val dock = if (core.settings.dockPackages.isNotEmpty()) {
            core.settings.dockPackages.mapNotNull { pkg -> core.apps.firstOrNull { it.packageName == pkg } }
        } else {
            core.apps.take(4)
        }

        LauncherUiState(
            apps = core.apps,
            visibleApps = visible,
            dockApps = dock,
            icons = core.icons,
            searchQuery = core.query,
            settings = core.settings,
            telemetry = telemetry,
            selectedAppForMenu = selected,
            selectedAppShortcuts = shortcuts
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LauncherUiState())

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            repository.clearIconCacheForPackage(packageName)
            refreshApps()
        }
        override fun onPackageAdded(packageName: String, user: UserHandle) = refreshApps()
        override fun onPackageChanged(packageName: String, user: UserHandle) {
            repository.clearIconCacheForPackage(packageName)
            refreshApps()
        }
        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refreshApps()
        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) = refreshApps()
    }

    init {
        repository.registerCallback(packageCallback)
        refreshApps()
    }

    override fun onCleared() {
        super.onCleared()
        repository.unregisterCallback(packageCallback)
    }

    fun refreshApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = repository.loadInstalledApps()
            _apps.value = loaded
            _telemetry.value = repository.getTelemetry()

            val map = HashMap<String, ImageBitmap>(loaded.size)
            for (app in loaded) {
                repository.getAppIcon(app)?.let { map[app.cacheKey] = it }
            }
            _icons.value = map
        }
    }

    fun updateSearch(query: String) {
        _searchQuery.value = query
    }

    fun openContextMenu(app: AppInfo) {
        _selectedApp.value = app
        _shortcuts.value = repository.getDynamicShortcuts(app)
    }

    fun dismissContextMenu() {
        _selectedApp.value = null
        _shortcuts.value = emptyList()
    }

    fun setHomeMode(mode: HomeMode) = viewModelScope.launch { prefs.setHomeMode(mode) }
    fun setIconShape(shape: IconShape) = viewModelScope.launch { prefs.setIconShape(shape) }
    fun setIconSize(scale: Float) = viewModelScope.launch { prefs.setIconSize(scale) }
    fun setBlurRadius(dp: Float) = viewModelScope.launch { prefs.setBlurRadius(dp) }
    fun setShowLabels(show: Boolean) = viewModelScope.launch { prefs.setShowLabels(show) }
    fun setGlassDock(enabled: Boolean) = viewModelScope.launch { prefs.setGlassDock(enabled) }
    fun setDarkStrategy(strategy: DarkModeStrategy) = viewModelScope.launch { prefs.setDarkStrategy(strategy) }
    fun setScheduleHours(light: Int, dark: Int) = viewModelScope.launch { prefs.setScheduleHours(light, dark) }
    fun completeOnboarding() = viewModelScope.launch { prefs.setOnboardingDone(true) }
    fun toggleHidden(pkg: String) = viewModelScope.launch { prefs.toggleHidden(pkg) }
    fun toggleLocked(pkg: String) = viewModelScope.launch { prefs.toggleLocked(pkg) }

    fun toggleDockPin(pkg: String) = viewModelScope.launch {
        val current = settingsFlow.value.dockPackages.toMutableList()
        if (current.contains(pkg)) current.remove(pkg) else if (current.size < 4) current.add(pkg)
        prefs.setDockPackages(current)
    }

    fun createAppPair(title: String, pkg1: String, pkg2: String) = viewModelScope.launch {
        prefs.addAppPair(AppPair(UUID.randomUUID().toString(), title, pkg1, pkg2))
    }
}
