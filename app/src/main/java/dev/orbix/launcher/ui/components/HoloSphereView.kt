package dev.orbix.launcher.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.data.repository.AppRepository
import kotlinx.coroutines.launch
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
    val scope = rememberCoroutineScope()
    val yaw = remember { Animatable(0.25f) }
    val pitch = remember { Animatable(0.15f) }
    val velocityTracker = remember { VelocityTracker() }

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
                detectDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        scope.launch {
                            yaw.stop()
                            pitch.stop()
                        }
                    },
                    onDragEnd = {
                        val v = velocityTracker.calculateVelocity()
                        scope.launch {
                            yaw.animateDecay(v.x * 0.0028f, exponentialDecay(frictionMultiplier = 1.4f))
                        }
                        scope.launch {
                            pitch.animateDecay(-v.y * 0.0022f, exponentialDecay(frictionMultiplier = 1.8f))
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        scope.launch {
                            yaw.snapTo(yaw.value + dragAmount.x * 0.0065f)
                            pitch.snapTo((pitch.value - dragAmount.y * 0.0065f).coerceIn(-1.4f, 1.4f))
                        }
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        val radiusPx = with(density) { (minOf(maxWidth, maxHeight) * 0.37f).toPx() }
        val iconDp = (54f * iconScale).dp

        val cosY = cos(yaw.value)
        val sinY = sin(yaw.value)
        val clampedPitch = pitch.value.coerceIn(-1.4f, 1.4f)
        val cosP = cos(clampedPitch)
        val sinP = sin(clampedPitch)

        basePoints.forEach { node ->
            val x1 = node.x * cosY - node.z * sinY
            val z1 = node.x * sinY + node.z * cosY
            val y2 = node.y * cosP - z1 * sinP
            val z2 = node.y * sinP + z1 * cosP

            val depthFactor = ((z2 + 1f) / 2f).coerceIn(0f, 1f)
            val scale = 0.45f + depthFactor * 0.72f
            val alpha = 0.18f + depthFactor * 0.82f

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
