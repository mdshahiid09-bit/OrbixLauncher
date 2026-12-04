package dev.orbix.launcher.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.repository.AppRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private data class SphereNode(
    val app: AppInfo,
    val x: Float,
    val y: Float,
    val z: Float
)

@Composable
fun HoloSphereView(
    apps: List<AppInfo>,
    repository: AppRepository,
    iconShape: IconShape,
    iconScale: Float,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var yaw by remember { mutableFloatStateOf(0.2f) }
    var pitch by remember { mutableFloatStateOf(0.15f) }

    val displayApps = remember(apps) { apps.take(42) }
    val basePoints = remember(displayApps) {
        val n = displayApps.size.coerceAtLeast(1)
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        displayApps.mapIndexed { i, app ->
            val y = 1f - (i / (n - 1f).coerceAtLeast(1f)) * 2f
            val radius = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            val x = (cos(theta) * radius).toFloat()
            val z = (sin(theta) * radius).toFloat()
            SphereNode(app, x, y, z)
        }
    }

    val timeText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }
    val dateText = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(Date()) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 48.dp)
        ) {
            Text(
                text = timeText,
                fontSize = 46.sp,
                fontWeight = FontWeight.Light,
                color = Color.White
            )
            Text(
                text = dateText,
                fontSize = 14.sp,
                color = Color.White.copy(alpha = 0.78f)
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        yaw += dragAmount.x * 0.006f
                        pitch = (pitch - dragAmount.y * 0.006f).coerceIn(-1.4f, 1.4f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val density = LocalDensity.current
            val radiusPx = with(density) { (minOf(maxWidth, maxHeight) * 0.36f).toPx() }
            val iconDp = (52f * iconScale).dp
            val halfIconPx = with(density) { (iconDp / 2).toPx() }

            val cosY = cos(yaw)
            val sinY = sin(yaw)
            val cosP = cos(pitch)
            val sinP = sin(pitch)

            val projected = basePoints.map { node ->
                val x1 = node.x * cosY - node.z * sinY
                val z1 = node.x * sinY + node.z * cosY
                val y2 = node.y * cosP - z1 * sinP
                val z2 = node.y * sinP + z1 * cosP
                SphereNode(node.app, x1, y2, z2)
            }.sortedBy { it.z }

            projected.forEach { node ->
                val depthFactor = ((node.z + 1f) / 2f).coerceIn(0f, 1f)
                val scale = 0.48f + depthFactor * 0.68f
                val alpha = 0.22f + depthFactor * 0.78f
                val px = (node.x * radiusPx - halfIconPx).roundToInt()
                val py = (node.y * radiusPx - halfIconPx).roundToInt()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(px, py) }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            this.alpha = alpha
                        }
                ) {
                    AppIconItem(
                        app = node.app,
                        repository = repository,
                        iconShape = iconShape,
                        iconSize = iconDp,
                        showLabel = false,
                        onClick = { onAppClick(node.app) },
                        onLongClick = { onAppLongClick(node.app) }
                    )
                }
            }
        }
    }
}
