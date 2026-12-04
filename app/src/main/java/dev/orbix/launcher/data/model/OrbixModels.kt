package dev.orbix.launcher.data.model

import android.os.UserHandle

enum class HomeMode(val title: String, val subtitle: String) {
    IOS_GLASS("iPhone 18 Pro Glass", "Liquid glass widgets, bento grid & clean dock"),
    LOCK_STYLE("Lock Screen Style", "Giant iOS depth clock & quick stack"),
    ZEN_MINIMAL("Zen Minimize", "Distraction-free ultra-minimal focus mode"),
    HOLO_SPHERE("Holo 3D Globe", "Momentum-spin 3D orbital app globe"),
    CYBER_ARC("Cyber Arc Wheel", "Telemetry gauges & rotatable radial wheel"),
    CLASSIC_GRID("Classic Glass", "Multi-page grid & spotlight search"),
    MINIMAL_AZ("Minimal A–Z", "One-handed dynamic list & scrubber"),
    APP_LIBRARY("App Library", "Auto-categorized frosted cards")
}

enum class IconShape(val label: String, val cornerPercent: Int) {
    SQUIRCLE("Squircle", 26),
    CIRCLE("Circle", 50),
    ROUNDED("Rounded", 18),
    SHARP("Sharp", 10)
}

enum class DarkModeStrategy(val label: String) {
    FOLLOW_SYSTEM("Follow System"),
    ALWAYS_DARK("Always Dark"),
    ALWAYS_LIGHT("Always Light"),
    CUSTOM_SCHEDULE("Custom Schedule")
}

enum class AppCategory(val title: String) {
    SUGGESTIONS("Suggestions"),
    RECENTLY_ADDED("Recently Added"),
    GAMES("Games"),
    SOCIAL("Social & Chat"),
    MEDIA("Music & Video"),
    PRODUCTIVITY("Productivity"),
    UTILITIES("Utilities & Tools")
}

data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val userHandle: UserHandle,
    val category: AppCategory,
    val firstInstallTime: Long,
    val isWorkProfile: Boolean = false
) {
    val cacheKey: String get() = "${packageName}:${userHandle.hashCode()}"
}

data class AppShortcutItem(
    val id: String,
    val label: String,
    val packageName: String,
    val userHandle: UserHandle
)

data class AppPair(
    val id: String,
    val title: String,
    val primaryPackage: String,
    val secondaryPackage: String
)

data class LauncherSettings(
    val homeMode: HomeMode = HomeMode.IOS_GLASS,
    val iconShape: IconShape = IconShape.SQUIRCLE,
    val iconSizeScale: Float = 1.0f,
    val blurRadiusDp: Float = 22f,
    val showLabels: Boolean = true,
    val glassDockEnabled: Boolean = true,
    val darkModeStrategy: DarkModeStrategy = DarkModeStrategy.FOLLOW_SYSTEM,
    val lightStartHour: Int = 8,
    val darkStartHour: Int = 20,
    val onboardingCompleted: Boolean = false,
    val dockPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val lockedPackages: Set<String> = emptySet(),
    val appPairs: List<AppPair> = emptyList()
)

data class SystemTelemetry(
    val batteryPercent: Int = 80,
    val freeStorageGb: Float = 32.0f,
    val totalStorageGb: Float = 128.0f
)
