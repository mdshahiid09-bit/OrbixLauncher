package dev.orbix.launcher.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValueCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.orbix.launcher.data.model.AppCategory
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.model.SystemTelemetry
import dev.orbix.launcher.data.repository.AppRepository
import dev.orbix.launcher.ui.theme.OrbixCyan
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinimalAZView(
    apps: List<AppInfo>,
    repository: AppRepository,
    iconShape: IconShape,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val alphabet = remember { ('A'..'Z').map { it.toString() } }
    val dateStr = remember { SimpleDateFormat("EEE d MMMM", Locale.getDefault()).format(Date()) }
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }

    Box(modifier = modifier.fillMaxSize().padding(top = 48.dp, bottom = 92.dp)) {
        Column(modifier = Modifier.fillMaxSize().padding(end = 34.dp)) {
            Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp)) {
                Text(text = timeStr, fontSize = 44.sp, fontWeight = FontWeight.Thin, color = Color.White)
                Text(text = dateStr, fontSize = 15.sp, color = Color.White.copy(alpha = 0.8f))
            }
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(apps, key = { "${it.packageName}_${it.userHandle}" }) { app ->
                    val bmp = remember(app.packageName) { repository.getAppIcon(app) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .combinedClickable(
                                onClick = { onAppClick(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(percent = iconShape.cornerPercent))
                        ) {
                            if (bmp != null) {
                                Image(bmp, app.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(text = app.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Right-edge A-Z Scrubber
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight(0.85f)
                .width(28.dp)
                .pointerInput(apps) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val fraction = (change.position.y / size.height).coerceIn(0f, 1f)
                        val letterIdx = (fraction * (alphabet.size - 1)).roundToInt()
                        val targetLetter = alphabet[letterIdx]
                        val targetIndex = apps.indexOfFirst { it.label.uppercase().startsWith(targetLetter) }
                        if (targetIndex >= 0) {
                            scope.launch { listState.scrollToItem(targetIndex) }
                        }
                    }
                }
        ) {
            alphabet.forEach { letter ->
                Text(text = letter, fontSize = 10.sp, color = Color.White.copy(alpha = 0.72f))
            }
        }
    }
}

@Composable
fun CyberArcView(
    apps: List<AppInfo>,
    telemetry: SystemTelemetry,
    repository: AppRepository,
    iconShape: IconShape,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    onOpenStudio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var scrollOffset by remember { mutableFloatStateOf(0f) }
    val timeStr = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dayStr = remember { SimpleDateFormat("EEE", Locale.getDefault()).format(Date()).uppercase() }
    val monthStr = remember { SimpleDateFormat("MMM", Locale.getDefault()).format(Date()).uppercase() }
    val dateNum = remember { SimpleDateFormat("dd", Locale.getDefault()).format(Date()) }
    val startIdx = ((scrollOffset / 45f).toInt()).let { if (apps.isEmpty()) 0 else ((it % apps.size) + apps.size) % apps.size }
    val arcApps = remember(apps, startIdx) { if (apps.isEmpty()) emptyList() else List(minOf(7, apps.size)) { i -> apps[(startIdx + i) % apps.size] } }

    Box(modifier = modifier.fillMaxSize().padding(top = 52.dp, bottom = 24.dp)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
        ) {
            Text(text = timeStr, fontSize = 56.sp, fontWeight = FontWeight.Thin, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            // Telemetry Bars
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TelemetryCard(
                    title = "POWER RESERVE",
                    value = "${telemetry.batteryPercent}%",
                    progress = telemetry.batteryPercent / 100f,
                    modifier = Modifier.weight(1f)
                )
                val usedFraction = ((telemetry.totalStorageGb - telemetry.freeStorageGb) / telemetry.totalStorageGb.coerceAtLeast(1f)).coerceIn(0f, 1f)
                TelemetryCard(
                    title = "INT. STORAGE FREE",
                    value = String.format(Locale.US, "%.1f GB", telemetry.freeStorageGb),
                    progress = usedFraction,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Semi-Circular Radial Arc Dock
        BoxWithConstraints(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(250.dp)
                .padding(bottom = 24.dp)
                .pointerInput(apps) { detectHorizontalDragGestures { change, dragAmount -> change.consume(); scrollOffset -= dragAmount } }
        ) {
            val density = LocalDensity.current
            val radiusPx = with(density) { 128.dp.toPx() }
            val halfIconPx = with(density) { 26.dp.toPx() }

            Box(
                modifier = Modifier
                    .size(290.dp, 150.dp)
                    .clip(RoundedCornerShape(topStart = 150.dp, topEnd = 150.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(topStart = 150.dp, topEnd = 150.dp))
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clip(CircleShape).clickable(onClick = onOpenStudio).padding(horizontal = 24.dp, vertical = 14.dp)
            ) {
                Text(dayStr, fontSize = 11.sp, letterSpacing = 3.sp, color = Color.White.copy(alpha = 0.8f))
                Text(monthStr, fontSize = 11.sp, letterSpacing = 3.sp, color = OrbixCyan)
                Text(dateNum, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            arcApps.forEachIndexed { idx, app ->
                val fraction = if (arcApps.size <= 1) 0.5f else idx.toFloat() / (arcApps.size - 1)
                val angle = PI + fraction * PI
                val x = (cos(angle) * radiusPx).roundToInt()
                val y = (sin(angle) * radiusPx).roundToInt()
                Box(
                    modifier = Modifier.offset {
                        IntOffset(x, y - halfIconPx.roundToInt())
                    }
                ) {
                    AppIconItem(
                        app = app,
                        repository = repository,
                        iconShape = iconShape,
                        iconSize = 46.dp,
                        showLabel = false,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryCard(title: String, value: String, progress: Float, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(text = title, fontSize = 10.sp, letterSpacing = 1.5.sp, color = Color.White.copy(alpha = 0.7f))
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { progress },
            color = OrbixCyan,
            trackColor = Color.White.copy(alpha = 0.15f),
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
    }
}

@Composable
fun AppLibraryView(
    apps: List<AppInfo>,
    repository: AppRepository,
    iconShape: IconShape,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val grouped = remember(apps) {
        val recent = apps.sortedByDescending { it.firstInstallTime }.take(8)
        val map = mutableMapOf<AppCategory, List<AppInfo>>()
        if (apps.isNotEmpty()) map[AppCategory.SUGGESTIONS] = apps.take(8)
        if (recent.isNotEmpty()) map[AppCategory.RECENTLY_ADDED] = recent
        AppCategory.entries.filter { it != AppCategory.SUGGESTIONS && it != AppCategory.RECENTLY_ADDED }.forEach { cat ->
            val list = apps.filter { it.category == cat }
            if (list.isNotEmpty()) map[cat] = list
        }
        map.toList()
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 52.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(grouped, key = { it.first.name }) { (category, catApps) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            catApps.getOrNull(0)?.let { app ->
                                AppIconItem(app, repository, iconShape, 52.dp, false, onClick = { onAppClick(app) }, onLongClick = { onAppLongClick(app) }, modifier = Modifier.weight(1f))
                            }
                            catApps.getOrNull(1)?.let { app ->
                                AppIconItem(app, repository, iconShape, 52.dp, false, onClick = { onAppClick(app) }, onLongClick = { onAppLongClick(app) }, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            catApps.getOrNull(2)?.let { app ->
                                AppIconItem(app, repository, iconShape, 52.dp, false, onClick = { onAppClick(app) }, onLongClick = { onAppLongClick(app) }, modifier = Modifier.weight(1f))
                            }
                            catApps.getOrNull(3)?.let { app ->
                                AppIconItem(app, repository, iconShape, 52.dp, false, onClick = { onAppClick(app) }, onLongClick = { onAppLongClick(app) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = category.title, fontSize = 12.sp, color = Color.White.copy(alpha = 0.9f), fontWeight = FontWeight.Medium)
            }
        }
    }
}
