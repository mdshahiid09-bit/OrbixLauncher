package dev.orbix.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.AppShortcutItem
import dev.orbix.launcher.ui.theme.OrbixCyan

@Composable
fun AppContextPopupDialog(
    app: AppInfo,
    shortcuts: List<AppShortcutItem>,
    isPinnedToDock: Boolean,
    isLocked: Boolean,
    onDismiss: () -> Unit,
    onShortcutClick: (AppShortcutItem) -> Unit,
    onOpenPopUpWindow: () -> Unit,
    onToggleDockPin: () -> Unit,
    onToggleHide: () -> Unit,
    onToggleLock: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xEB151B2B))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                .padding(14.dp)
        ) {
            Text(
                text = app.label,
                color = OrbixCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
            if (shortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                shortcuts.forEach { sc ->
                    PopupRow(sc.label, Icons.Rounded.OpenInNew) {
                        onShortcutClick(sc)
                        onDismiss()
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 6.dp))
            }
            PopupRow("Open in Pop-up Window", Icons.Rounded.OpenInNew) { onOpenPopUpWindow(); onDismiss() }
            PopupRow(if (isPinnedToDock) "Unpin from Dock" else "Pin to Dock", Icons.Rounded.PushPin) { onToggleDockPin(); onDismiss() }
            PopupRow("Hide App", Icons.Rounded.VisibilityOff) { onToggleHide(); onDismiss() }
            PopupRow(if (isLocked) "Unlock App" else "Biometric Lock", Icons.Rounded.Lock) { onToggleLock(); onDismiss() }
            PopupRow("App Info", Icons.Rounded.Info) { onAppInfo(); onDismiss() }
            PopupRow("Uninstall", Icons.Rounded.Delete, tint = Color(0xFFFF6B6B)) { onUninstall(); onDismiss() }
        }
    }
}

@Composable
private fun PopupRow(
    label: String,
    icon: ImageVector,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Text(text = label, color = tint, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Icon(imageVector = icon, contentDescription = null, tint = tint.copy(alpha = 0.85f))
    }
}

@Composable
fun AppPairCreatorDialog(
    apps: List<AppInfo>,
    onDismiss: () -> Unit,
    onCreate: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var first by remember { mutableStateOf<AppInfo?>(null) }
    var second by remember { mutableStateOf<AppInfo?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Split-Screen App Pair") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Pair Name (e.g. Study + Notes)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("1st: ${first?.label ?: "Tap below"} | 2nd: ${second?.label ?: "Tap below"}", fontSize = 12.sp)
                Spacer(modifier = Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                    items(apps) { app ->
                        Text(
                            text = app.label,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (first == null) first = app
                                    else if (second == null && app.packageName != first?.packageName) second = app
                                }
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = first != null && second != null,
                onClick = {
                    val f = first ?: return@Button
                    val s = second ?: return@Button
                    val name = title.ifBlank { "${f.label} + ${s.label}" }
                    onCreate(name, f.packageName, s.packageName)
                    onDismiss()
                }
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun HiddenVaultDialog(
    hiddenApps: List<AppInfo>,
    onDismiss: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onUnhideApp: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hidden Privacy Vault") },
        text = {
            if (hiddenApps.isEmpty()) {
                Text("No hidden apps yet. Long-press any app icon and choose 'Hide App'.")
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(hiddenApps) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchApp(app); onDismiss() }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(app.label, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            TextButton(onClick = { onUnhideApp(app.packageName) }) {
                                Text("Unhide")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
