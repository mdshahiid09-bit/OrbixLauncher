package dev.orbix.launcher.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.orbix.launcher.data.model.AppPair
import dev.orbix.launcher.data.model.DarkModeStrategy
import dev.orbix.launcher.data.model.HomeMode
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.model.LauncherSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "orbix_launcher_prefs")

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val HOME_MODE = stringPreferencesKey("home_mode")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SIZE = floatPreferencesKey("icon_size")
        val BLUR_RADIUS = floatPreferencesKey("blur_radius")
        val SHOW_LABELS = booleanPreferencesKey("show_labels")
        val GLASS_DOCK = booleanPreferencesKey("glass_dock")
        val DARK_STRATEGY = stringPreferencesKey("dark_strategy")
        val LIGHT_HOUR = intPreferencesKey("light_hour")
        val DARK_HOUR = intPreferencesKey("dark_hour")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val LOCKED_PACKAGES = stringSetPreferencesKey("locked_packages")
        val APP_PAIRS = stringSetPreferencesKey("app_pairs")
    }

    val settingsFlow: Flow<LauncherSettings> = context.dataStore.data.map { prefs ->
        val mode = prefs[Keys.HOME_MODE]?.let { runCatching { HomeMode.valueOf(it) }.getOrNull() } ?: HomeMode.HOLO_SPHERE
        val shape = prefs[Keys.ICON_SHAPE]?.let { runCatching { IconShape.valueOf(it) }.getOrNull() } ?: IconShape.SQUIRCLE
        val strategy = prefs[Keys.DARK_STRATEGY]?.let { runCatching { DarkModeStrategy.valueOf(it) }.getOrNull() } ?: DarkModeStrategy.FOLLOW_SYSTEM
        val dockRaw = prefs[Keys.DOCK_PACKAGES].orEmpty()
        val dockList = if (dockRaw.isBlank()) emptyList() else dockRaw.split(",").filter { it.isNotBlank() }
        val pairs = (prefs[Keys.APP_PAIRS] ?: emptySet()).mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size == 4) AppPair(parts[0], parts[1], parts[2], parts[3]) else null
        }

        LauncherSettings(
            homeMode = mode,
            iconShape = shape,
            iconSizeScale = prefs[Keys.ICON_SIZE] ?: 1.0f,
            blurRadiusDp = prefs[Keys.BLUR_RADIUS] ?: 20f,
            showLabels = prefs[Keys.SHOW_LABELS] ?: true,
            glassDockEnabled = prefs[Keys.GLASS_DOCK] ?: true,
            darkModeStrategy = strategy,
            lightStartHour = prefs[Keys.LIGHT_HOUR] ?: 8,
            darkStartHour = prefs[Keys.DARK_HOUR] ?: 20,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            dockPackages = dockList,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            lockedPackages = prefs[Keys.LOCKED_PACKAGES] ?: emptySet(),
            appPairs = pairs
        )
    }

    suspend fun setHomeMode(mode: HomeMode) = context.dataStore.edit { it[Keys.HOME_MODE] = mode.name }
    suspend fun setIconShape(shape: IconShape) = context.dataStore.edit { it[Keys.ICON_SHAPE] = shape.name }
    suspend fun setIconSize(scale: Float) = context.dataStore.edit { it[Keys.ICON_SIZE] = scale }
    suspend fun setBlurRadius(dp: Float) = context.dataStore.edit { it[Keys.BLUR_RADIUS] = dp }
    suspend fun setShowLabels(show: Boolean) = context.dataStore.edit { it[Keys.SHOW_LABELS] = show }
    suspend fun setGlassDock(enabled: Boolean) = context.dataStore.edit { it[Keys.GLASS_DOCK] = enabled }
    suspend fun setDarkStrategy(strategy: DarkModeStrategy) = context.dataStore.edit { it[Keys.DARK_STRATEGY] = strategy.name }
    suspend fun setScheduleHours(lightHour: Int, darkHour: Int) = context.dataStore.edit {
        it[Keys.LIGHT_HOUR] = lightHour
        it[Keys.DARK_HOUR] = darkHour
    }
    suspend fun setOnboardingDone(done: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }

    suspend fun setDockPackages(packages: List<String>) = context.dataStore.edit {
        it[Keys.DOCK_PACKAGES] = packages.take(5).joinToString(",")
    }

    suspend fun toggleHidden(packageName: String) = context.dataStore.edit { prefs ->
        val current = prefs[Keys.HIDDEN_PACKAGES]?.toMutableSet() ?: mutableSetOf()
        if (!current.add(packageName)) current.remove(packageName)
        prefs[Keys.HIDDEN_PACKAGES] = current
    }

    suspend fun toggleLocked(packageName: String) = context.dataStore.edit { prefs ->
        val current = prefs[Keys.LOCKED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
        if (!current.add(packageName)) current.remove(packageName)
        prefs[Keys.LOCKED_PACKAGES] = current
    }

    suspend fun addAppPair(pair: AppPair) = context.dataStore.edit { prefs ->
        val current = prefs[Keys.APP_PAIRS]?.toMutableSet() ?: mutableSetOf()
        current.add("${pair.id}|${pair.title}|${pair.primaryPackage}|${pair.secondaryPackage}")
        prefs[Keys.APP_PAIRS] = current
    }

    suspend fun removeAppPair(pairId: String) = context.dataStore.edit { prefs ->
        val current = prefs[Keys.APP_PAIRS]?.filterNot { it.startsWith("$pairId|") }?.toSet() ?: emptySet()
        prefs[Keys.APP_PAIRS] = current
    }
}
