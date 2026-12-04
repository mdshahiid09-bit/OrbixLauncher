package dev.orbix.launcher

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
                drawerState.isOpen -> scope.launch { drawerState.close() }
                state.searchQuery.isNotBlank() -> viewModel.updateSearch("")
                settings.homeMode == HomeMode.APP_LIBRARY -> viewModel.setHomeMode(HomeMode.HOLO_SPHERE)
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
            Box(modifier = Modifier.fillMaxSize()) {
                when (settings.homeMode) {
                    HomeMode.HOLO_SPHERE -> HoloSphereView(
                        apps = state.visibleApps,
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

                // Bottom Glass Dock / Quick Controls
                if (settings.homeMode != HomeMode.CYBER_ARC) {
                    val dockBg = if (settings.glassDockEnabled) {
                        Color.Black.copy(alpha = 0.36f)
                    } else {
                        Color.Transparent
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 22.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(dockBg)
                            .border(
                                width = if (settings.glassDockEnabled) 1.dp else 0.dp,
                                color = Color.White.copy(alpha = if (settings.glassDockEnabled) 0.22f else 0f),
                                shape = RoundedCornerShape(28.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Orbix Studio", tint = OrbixCyan, modifier = Modifier.size(26.dp))
                        }
                        state.dockApps.take(4).forEach { dockApp ->
                            AppIconItem(
                                app = dockApp,
                                repository = viewModel.repository,
                                iconShape = settings.iconShape,
                                iconSize = 46.dp,
                                showLabel = false,
                                onClick = { launchSafely(dockApp) },
                                onLongClick = { viewModel.openContextMenu(dockApp) }
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextMode = if (settings.homeMode == HomeMode.APP_LIBRARY) HomeMode.HOLO_SPHERE else HomeMode.APP_LIBRARY
                                viewModel.setHomeMode(nextMode)
                            }
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = "App Library", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
        }

        // Long-press App Context Popup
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
