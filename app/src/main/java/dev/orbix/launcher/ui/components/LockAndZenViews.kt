package dev.orbix.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.model.SystemTelemetry
import dev.orbix.launcher.data.repository.AppRepository
import dev.orbix.launcher.ui.theme.OrbixCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LockStyleHomeView(
    apps: List<AppInfo>,
    icons: Map<String, ImageBitmap>,
    telemetry: SystemTelemetry,
    repository: AppRepository,
    iconShape: IconShape,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()) }
    val quickApps = remember(apps) { apps.take(8) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().padding(top = 96.dp, bottom = 110.dp, start = 20.dp, end = 20.dp)
    ) {
        Text(text = dateStr, fontSize = 16.sp, color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Medium)
        Text(text = timeStr, fontSize = 76.sp, fontWeight = FontWeight.Bold, color = Color.White)

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black.copy(alpha = 0.42f))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text("Battery ${telemetry.batteryPercent}%", fontSize = 12.sp, color = OrbixCyan, fontWeight = FontWeight.SemiBold)
            Text("•", color = Color.White.copy(alpha = 0.5f))
            Text(String.format(Locale.US, "%.1f GB Free", telemetry.freeStorageGb), fontSize = 12.sp, color = Color.White)
        }

        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.verticalGradient(listOf(Color(0x88141A29), Color(0xAA0C101B))))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp))
                .padding(14.dp)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(quickApps, key = { it.cacheKey }) { app ->
                    AppIconItem(
                        app = app,
                        repository = repository,
                        iconShape = iconShape,
                        iconSize = 50.dp,
                        showLabel = true,
                        preloadedBitmap = icons[app.cacheKey],
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ZenMinimalHomeView(
    apps: List<AppInfo>,
    telemetry: SystemTelemetry,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val focusApps = remember(apps) { apps.take(6) }

    Column(
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(horizontal = 32.dp, vertical = 96.dp)
    ) {
        Text(text = timeStr, fontSize = 52.sp, fontWeight = FontWeight.Thin, color = Color.White)
        Text(text = "Focus Mode • ${telemetry.batteryPercent}%", fontSize = 13.sp, color = OrbixCyan)
        Spacer(modifier = Modifier.height(28.dp))

        LazyColumn(
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(focusApps, key = { it.cacheKey }) { app ->
                Text(
                    text = app.label,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                        .padding(vertical = 6.dp)
                )
            }
        }
    }
}
