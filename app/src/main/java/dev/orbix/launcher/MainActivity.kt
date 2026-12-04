package dev.orbix.launcher

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.HomeMode
import dev.orbix.launcher.ui.components.AppContextPopupDialog
import dev.orbix.launcher.ui.components.AppIconItem
import dev.orbix.launcher.ui.components.AppLibraryView
import dev.orbix.launcher.ui.components.AppPairCreatorDialog
import dev.orbix.launcher.ui.components.ClassicGridView
import dev.orbix.launcher.ui.components.CyberArcView
import dev.orbix.launcher.ui.components.HiddenVaultDialog
import dev.orbix.launcher.ui.components.HoloSphereView
import dev.orbix.launcher.ui.components.IosGlassHomeView
import dev.orbix.launcher.ui.components.LockStyleHomeView
import dev.orbix.launcher.ui.components.ZenMinimalHomeView
import dev.orbix.launcher.ui.components.MinimalAZView
import dev.orbix.launcher.ui.components.NavigationSliderContent
import dev.orbix.launcher.ui.onboarding.OnboardingScreen
import dev.orbix.launcher.ui.theme.OrbixCyan
import dev.orbix.launcher.ui.theme.OrbixTheme
import dev.orbix.launcher.ui.theme.shouldUseDarkTheme
import dev.orbix.launcher.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            OrbixLauncherRoot(
                onAuthenticate = { title, onSuccess ->
                    promptBiometric(title, onSuccess)
                }
            )
        }
    }

    private fun promptBiometric(title: String, onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val canAuth = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        )
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        prompt.authenticate(info)
    }
}

@Composable
private fun OrbixLauncherRoot(
    viewModel: LauncherViewModel = viewModel(),
    onAuthenticate: (String, () -> Unit) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val settings = state.settings
    val isDark = shouldUseDarkTheme(settings.darkModeStrategy, settings.lightStartHour, settings.darkStartHour)

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showPairCreator by remember { mutableStateOf(false) }
    var showHiddenVault by remember { mutableStateOf(false) }
    var islandExpanded by remember { mutableStateOf(false) }

    val launchSafely: (AppInfo) -> Unit = { app ->
        if (settings.lockedPackages.contains(app.packageName)) {
            onAuthenticate("Unlock ${app.label}") {
                viewModel.repository.launchApp(app)
            }
        } else {
            viewModel.repository.launchApp(app)
        }
    }

    OrbixTheme(darkTheme = isDark) {
        if (!settings.onboardingCompleted) {
            OnboardingScreen(
                selectedMode = settings.homeMode,
                selectedShape = settings.iconShape,
                onSelectMode = viewModel::setHomeMode,
                onSelectShape = viewModel::setIconShape,
                onFinish = viewModel::completeOnboarding
            )
            return@OrbixTheme
        }

        BackHandler {
            when {
                islandExpanded -> islandExpanded = false
                drawerState.isOpen -> scope.launch { drawerState.close() }
                state.searchQuery.isNotBlank() -> viewModel.updateSearch("")
                settings.homeMode != HomeMode.IOS_GLASS -> viewModel.setHomeMode(HomeMode.IOS_GLASS)
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                NavigationSliderContent(
                    settings = settings,
                    onModeSelect = viewModel::setHomeMode,
                    onShapeSelect = viewModel::setIconShape,
                    onIconSizeChange = viewModel::setIconSize,
                    onBlurChange = viewModel::setBlurRadius,
                    onShowLabelsChange = viewModel::setShowLabels,
                    onGlassDockChange = viewModel::setGlassDock,
                    onDarkStrategyChange = viewModel::setDarkStrategy,
                    onLaunchAppPair = { pair ->
                        viewModel.repository.launchAppPair(pair.primaryPackage, pair.secondaryPackage)
                    },
                    onOpenPairCreator = { showPairCreator = true },
                    onOpenHiddenVault = {
                        onAuthenticate("Unlock Hidden Vault") {
                            showHiddenVault = true
                        }
                    },
                    onCloseSlider = { scope.launch { drawerState.close() } }
                )
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = { scope.launch { drawerState.open() } }
                        )
                    }
            ) {
                when (settings.homeMode) {
                    HomeMode.IOS_GLASS -> IosGlassHomeView(
                        apps = state.visibleApps,
                        icons = state.icons,
                        telemetry = state.telemetry,
                        repository = viewModel.repository,
                        iconShape = settings.iconShape,
                        iconScale = settings.iconSizeScale,
                        showLabels = settings.showLabels,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu,
                        onOpenStudio = { scope.launch { drawerState.open() } }
                    )
                    HomeMode.HOLO_SPHERE -> HoloSphereView(
                        apps = state.visibleApps,
                        icons = state.icons,
                        repository = viewModel.repository,
                        iconShape = settings.iconShape,
                        iconScale = settings.iconSizeScale,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu
                    )
                    HomeMode.CLASSIC_GRID -> ClassicGridView(
                        apps = state.visibleApps,
                        searchQuery = state.searchQuery,
                        onSearchChange = viewModel::updateSearch,
                        repository = viewModel.repository,
                        iconShape = settings.iconShape,
                        iconScale = settings.iconSizeScale,
                        showLabels = settings.showLabels,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu
                    )
                    HomeMode.MINIMAL_AZ -> MinimalAZView(
                        apps = state.visibleApps,
                        repository = viewModel.repository,
                        iconShape = settings.iconShape,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu
                    )
                    HomeMode.LOCK_STYLE -> LockStyleHomeView(
                        apps = state.visibleApps,
                        icons = state.icons,
                        telemetry = state.telemetry,
                        repository = viewModel.repository,
                        iconShape = settings.iconShape,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu
                    )
                    HomeMode.ZEN_MINIMAL -> ZenMinimalHomeView(
                        apps = state.visibleApps,
                        telemetry = state.telemetry,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu
                    )
                    HomeMode.CYBER_ARC -> CyberArcView(
                        apps = state.visibleApps,
                        telemetry = state.telemetry,
                        repository = viewModel.repository,
                        iconShape = settings.iconShape,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu
                    )
                    HomeMode.APP_LIBRARY -> AppLibraryView(
                        apps = state.visibleApps,
                        repository = viewModel.repository,
                        iconShape = settings.iconShape,
                        onAppClick = launchSafely,
                        onAppLongClick = viewModel::openContextMenu
                    )
                }

                // Top iPhone 18 Pro Dynamic Island Control Pill
                DynamicIslandPill(
                    expanded = islandExpanded,
                    currentMode = settings.homeMode,
                    batteryPercent = state.telemetry.batteryPercent,
                    onToggleExpand = { islandExpanded = !islandExpanded },
                    onOpenStudio = {
                        islandExpanded = false
                        scope.launch { drawerState.open() }
                    },
                    onOpenLibrary = {
                        islandExpanded = false
                        val next = if (settings.homeMode == HomeMode.APP_LIBRARY) HomeMode.IOS_GLASS else HomeMode.APP_LIBRARY
                        viewModel.setHomeMode(next)
                    },
                    onOpenSearch = {
                        islandExpanded = false
                        viewModel.setHomeMode(HomeMode.CLASSIC_GRID)
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 6.dp)
                )

                // Clean iPhone-style Liquid Glass Bottom Dock (4 real apps only)
                if (settings.homeMode != HomeMode.CYBER_ARC) {
                    val dockShape = RoundedCornerShape(32.dp)
                    val dockBg = if (settings.glassDockEnabled) {
                        Brush.verticalGradient(listOf(Color(0x99192133), Color(0x800D121E)))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                    val dockBorder = if (settings.glassDockEnabled) {
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f)))
                    } else {
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                            .fillMaxWidth()
                            .clip(dockShape)
                            .background(dockBg)
                            .border(1.dp, dockBorder, dockShape)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        state.dockApps.take(4).forEach { dockApp ->
                            AppIconItem(
                                app = dockApp,
                                repository = viewModel.repository,
                                iconShape = settings.iconShape,
                                iconSize = 52.dp,
                                showLabel = false,
                                preloadedBitmap = state.icons[dockApp.cacheKey],
                                onClick = { launchSafely(dockApp) },
                                onLongClick = { viewModel.openContextMenu(dockApp) }
                            )
                        }
                    }
                }
            }
        }

        state.selectedAppForMenu?.let { app ->
            AppContextPopupDialog(
                app = app,
                shortcuts = state.selectedAppShortcuts,
                isPinnedToDock = settings.dockPackages.contains(app.packageName),
                isLocked = settings.lockedPackages.contains(app.packageName),
                onDismiss = viewModel::dismissContextMenu,
                onShortcutClick = viewModel.repository::launchShortcut,
                onOpenPopUpWindow = { viewModel.repository.launchInPopUpWindow(app) },
                onToggleDockPin = { viewModel.toggleDockPin(app.packageName) },
                onToggleHide = { viewModel.toggleHidden(app.packageName) },
                onToggleLock = { viewModel.toggleLocked(app.packageName) },
                onAppInfo = { viewModel.repository.openAppInfo(app.packageName) },
                onUninstall = { viewModel.repository.uninstallApp(app.packageName) }
            )
        }

        if (showPairCreator) {
            AppPairCreatorDialog(
                apps = state.apps,
                onDismiss = { showPairCreator = false },
                onCreate = viewModel::createAppPair
            )
        }

        if (showHiddenVault) {
            val hiddenList = state.apps.filter { settings.hiddenPackages.contains(it.packageName) }
            HiddenVaultDialog(
                hiddenApps = hiddenList,
                onDismiss = { showHiddenVault = false },
                onLaunchApp = { viewModel.repository.launchApp(it) },
                onUnhideApp = viewModel::toggleHidden
            )
        }
    }
}

@Composable
private fun DynamicIslandPill(
    expanded: Boolean,
    currentMode: HomeMode,
    batteryPercent: Int,
    onToggleExpand: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium))
            .clip(shape)
            .background(Color(0xEB090C14))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = if (expanded) 18.dp else 14.dp, vertical = if (expanded) 12.dp else 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(OrbixCyan))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (expanded) "Orbix Control Island" else currentMode.title,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = "$batteryPercent%", color = OrbixCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        AnimatedVisibility(visible = expanded) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 10.dp)
            ) {
                IconButton(onClick = onOpenStudio) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Customize", tint = OrbixCyan)
                }
                IconButton(onClick = onOpenLibrary) {
                    Icon(Icons.Rounded.Apps, contentDescription = "App Library", tint = Color.White)
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color.White)
                }
                IconButton(onClick = onToggleExpand) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.7f))
                }
            }
        }
    }
}
