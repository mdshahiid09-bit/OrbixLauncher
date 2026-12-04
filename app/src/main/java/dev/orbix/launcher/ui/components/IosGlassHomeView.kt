package dev.orbix.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import dev.orbix.launcher.ui.theme.OrbixViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IosGlassHomeView(
    apps: List<AppInfo>,
    icons: Map<String, ImageBitmap>,
    telemetry: SystemTelemetry,
    repository: AppRepository,
    iconShape: IconShape,
    iconScale: Float,
    showLabels: Boolean,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstPageApps = remember(apps) { apps.take(12) }
    val remainingPages = remember(apps) { apps.drop(12).chunked(20) }
    val totalPages = 1 + remainingPages.size
    val pagerState = rememberPagerState(pageCount = { totalPages })

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 92.dp, bottom = 104.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { pageIndex ->
            if (pageIndex == 0) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(4) }) {
                        LiquidGlassBentoRow(telemetry = telemetry)
                    }
                    items(firstPageApps, key = { it.cacheKey }) { app ->
                        AppIconItem(
                            app = app,
                            repository = repository,
                            iconShape = iconShape,
                            iconSize = (56f * iconScale).dp,
                            showLabel = showLabels,
                            preloadedBitmap = icons[app.cacheKey],
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                }
            } else {
                val pageApps = remainingPages.getOrElse(pageIndex - 1) { emptyList() }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(pageApps, key = { it.cacheKey }) { app ->
                        AppIconItem(
                            app = app,
                            repository = repository,
                            iconShape = iconShape,
                            iconSize = (56f * iconScale).dp,
                            showLabel = showLabels,
                            preloadedBitmap = icons[app.cacheKey],
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                }
            }
        }

        if (totalPages > 1) {
            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            ) {
                repeat(totalPages) { idx ->
                    val active = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(if (active) 16.dp else 6.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (active) 0.92f else 0.32f))
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassBentoRow(telemetry: SystemTelemetry) {
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dayStr = remember { SimpleDateFormat("EEEE", Locale.getDefault()).format(Date()) }
    val dateStr = remember { SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date()) }

    val glassShape = RoundedCornerShape(26.dp)
    val glassBg = Brush.linearGradient(
        listOf(Color(0x99121826), Color(0x661A2236))
    )
    val glassBorder = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f))
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
    ) {
        // Left 2x2 Glass Clock Card
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(1f)
                .height(132.dp)
                .clip(glassShape)
                .background(glassBg)
                .border(1.dp, glassBorder, glassShape)
                .padding(16.dp)
        ) {
            Text(dayStr.uppercase(), fontSize = 11.sp, letterSpacing = 1.6.sp, color = OrbixCyan, fontWeight = FontWeight.SemiBold)
            Text(timeStr, fontSize = 36.sp, fontWeight = FontWeight.Light, color = Color.White)
            Text(dateStr, fontSize = 13.sp, color = Color.White.copy(alpha = 0.78f))
        }

        // Right 2x2 Glass Telemetry Card
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .weight(1f)
                .height(132.dp)
                .clip(glassShape)
                .background(glassBg)
                .border(1.dp, glassBorder, glassShape)
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = OrbixCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Battery ${telemetry.batteryPercent}%", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Medium)
            }
            LinearProgressIndicator(
                progress = { telemetry.batteryPercent / 100f },
                color = OrbixCyan,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Storage, contentDescription = null, tint = OrbixViolet, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    String.format(Locale.US, "%.1f GB free", telemetry.freeStorageGb),
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }
    }
}
