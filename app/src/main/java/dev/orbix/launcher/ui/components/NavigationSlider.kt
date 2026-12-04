package dev.orbix.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.orbix.launcher.data.model.AppPair
import dev.orbix.launcher.data.model.DarkModeStrategy
import dev.orbix.launcher.data.model.HomeMode
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.model.LauncherSettings
import dev.orbix.launcher.service.OrbixAccessibilityService
import dev.orbix.launcher.ui.theme.OrbixCyan
import dev.orbix.launcher.ui.theme.OrbixViolet

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NavigationSliderContent(
    settings: LauncherSettings,
    onModeSelect: (HomeMode) -> Unit,
    onShapeSelect: (IconShape) -> Unit,
    onIconSizeChange: (Float) -> Unit,
    onBlurChange: (Float) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onGlassDockChange: (Boolean) -> Unit,
    onDarkStrategyChange: (DarkModeStrategy) -> Unit,
    onLaunchAppPair: (AppPair) -> Unit,
    onOpenPairCreator: () -> Unit,
    onOpenHiddenVault: () -> Unit,
    onCloseSlider: () -> Unit
) {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var mediaVol by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol)
    }

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(320.dp)
            .background(Color(0xE60E1320))
            .padding(horizontal = 18.dp, vertical = 44.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Orbix Studio", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text("Control Center & Theme Engine", fontSize = 12.sp, color = OrbixCyan)

        Spacer(modifier = Modifier.height(18.dp))

        // Control Center Quick Toggles
        SliderSectionCard("Control Center") {
            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
                    Icon(Icons.Rounded.Wifi, contentDescription = "Wi-Fi", tint = OrbixCyan)
                }
                IconButton(onClick = { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
                    Icon(Icons.Rounded.Bluetooth, contentDescription = "Bluetooth", tint = OrbixCyan)
                }
                IconButton(onClick = { OrbixAccessibilityService.instance?.lockScreen() }) {
                    Icon(Icons.Rounded.Lock, contentDescription = "Lock Screen", tint = Color.White)
                }
                IconButton(onClick = { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Default Home", tint = Color.White)
                }
            }
            Text("Media Volume", fontSize = 12.sp, color = Color.White.copy(alpha = 0.75f))
            Slider(
                value = mediaVol,
                onValueChange = {
                    mediaVol = it
                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (it * maxVol).toInt(), 0)
                }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Layout Mode Switcher
        SliderSectionCard("Home Screen Layout") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                HomeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.homeMode == mode,
                        onClick = {
                            onModeSelect(mode)
                            onCloseSlider()
                        },
                        label = { Text(mode.title, fontSize = 12.sp) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Theme Studio
        SliderSectionCard("Theme & Icon Studio") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconShape.entries.forEach { shape ->
                    FilterChip(
                        selected = settings.iconShape == shape,
                        onClick = { onShapeSelect(shape) },
                        label = { Text(shape.label, fontSize = 11.sp) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Icon Size (${(settings.iconSizeScale * 100).toInt()}%)", fontSize = 12.sp, color = Color.White)
            Slider(value = settings.iconSizeScale, onValueChange = onIconSizeChange, valueRange = 0.75f..1.25f)

            Text("Glass Blur (${settings.blurRadiusDp.toInt()} dp)", fontSize = 12.sp, color = Color.White)
            Slider(value = settings.blurRadiusDp, onValueChange = onBlurChange, valueRange = 0f..30f)

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Show App Labels", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(checked = settings.showLabels, onCheckedChange = onShowLabelsChange)
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Glass Blur Dock", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(checked = settings.glassDockEnabled, onCheckedChange = onGlassDockChange)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Multi-Window App Pairs
        SliderSectionCard("Multi-Window App Pairs") {
            settings.appPairs.forEach { pair ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onLaunchAppPair(pair)
                            onCloseSlider()
                        }
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                ) {
                    Icon(Icons.Rounded.Splitscreen, contentDescription = null, tint = OrbixCyan)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(pair.title, color = Color.White, fontSize = 13.sp)
                }
            }
            Button(
                onClick = onOpenPairCreator,
                colors = ButtonDefaults.buttonColors(containerColor = OrbixViolet),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ Create Split-Screen Pair")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dark Mode Strategy & Vault
        SliderSectionCard("Day / Night & Privacy") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DarkModeStrategy.entries.forEach { strategy ->
                    FilterChip(
                        selected = settings.darkModeStrategy == strategy,
                        onClick = { onDarkStrategyChange(strategy) },
                        label = { Text(strategy.label, fontSize = 11.sp) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onCloseSlider()
                    onOpenHiddenVault()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = OrbixCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Hidden Vault (${settings.hiddenPackages.size})", color = Color.White)
            }
        }
    }
}

@Composable
private fun SliderSectionCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.07f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = OrbixCyan)
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}
