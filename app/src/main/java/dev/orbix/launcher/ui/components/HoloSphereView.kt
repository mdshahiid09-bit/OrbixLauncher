package dev.orbix.launcher.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.repository.AppRepository
import kotlin.math.PI
import kotlin.math.cos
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
    icons: Map<String, ImageBitmap>,
    repository: AppRepository,
    iconShape: IconShape,
    iconScale: Float,
    onAppClick: (AppInfo) -> Unit,
    onAppLongClick: (AppInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    var yaw by remember { mutableFloatStateOf(0.25f) }
    var pitch by remember { mutableFloatStateOf(0.15f) }

    val displayApps = remember(apps) { apps.take(28) }
    val basePoints = remember(displayApps) {
        val n = displayApps.size.coerceAtLeast(1)
        val goldenAngle = PI * (3.0 - sqrt(5.0))
        displayApps.mapIndexed { i, app ->
            val y = 1f - (i / (n - 1f).coerceAtLeast(1f)) * 2f
            val radius = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            SphereNode(app, (cos(theta) * radius).toFloat(), y, (sin(theta) * radius).toFloat())
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    yaw += dragAmount.x * 0.0055f
                    pitch = (pitch - dragAmount.y * 0.0055f).coerceIn(-1.35f, 1.35f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val radiusPx = with(density) { (minOf(maxWidth, maxHeight) * 0.36f).toPx() }
        val iconDp = (54f * iconScale).dp

        val cosY = cos(yaw)
        val sinY = sin(yaw)
        val cosP = cos(pitch)
        val sinP = sin(pitch)

        basePoints.forEach { node ->
            val x1 = node.x * cosY - node.z * sinY
            val z1 = node.x * sinY + node.z * cosY
            val y2 = node.y * cosP - z1 * sinP
            val z2 = node.y * sinP + z1 * cosP

            val depthFactor = ((z2 + 1f) / 2f).coerceIn(0f, 1f)
            val scale = 0.48f + depthFactor * 0.66f
            val alpha = 0.20f + depthFactor * 0.80f

            Box(
                modifier = Modifier
                    .zIndex(depthFactor * 10f)
                    .graphicsLayer {
                        translationX = x1 * radiusPx
                        translationY = y2 * radiusPx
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
                    preloadedBitmap = icons[node.app.cacheKey],
                    onClick = { onAppClick(node.app) },
                    onLongClick = { onAppLongClick(node.app) }
                )
            }
        }
    }
}
