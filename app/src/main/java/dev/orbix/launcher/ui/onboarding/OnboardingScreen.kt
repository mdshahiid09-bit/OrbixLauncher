package dev.orbix.launcher.ui.onboarding

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.orbix.launcher.data.model.HomeMode
import dev.orbix.launcher.data.model.IconShape
import dev.orbix.launcher.ui.theme.OrbixCyan
import dev.orbix.launcher.ui.theme.OrbixObsidian
import dev.orbix.launcher.ui.theme.OrbixViolet
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    selectedMode: HomeMode,
    selectedShape: IconShape,
    onSelectMode: (HomeMode) -> Unit,
    onSelectShape: (IconShape) -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        onFinish()
    }

    fun openHomeSettingsFallback() {
        onFinish()
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(OrbixObsidian, Color(0xFF141B33))))
            .padding(24.dp)
    ) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                when (page) {
                    0 -> {
                        Text("Welcome to Orbix", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Apna favorite home screen layout chunein (baad mein kabhi bhi badal sakte hain):", color = Color.White.copy(alpha = 0.75f))
                        Spacer(modifier = Modifier.height(20.dp))
                        HomeMode.entries.take(4).forEach { mode ->
                            val active = mode == selectedMode
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (active) OrbixCyan.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, if (active) OrbixCyan else Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                                    .clickable { onSelectMode(mode) }
                                    .padding(16.dp)
                            ) {
                                Text(mode.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                Text(mode.subtitle, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                            }
                        }
                    }
                    1 -> {
                        Text("Icon & Glass Style", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Apps ke icons ka shape select karein:", color = Color.White.copy(alpha = 0.75f))
                        Spacer(modifier = Modifier.height(20.dp))
                        IconShape.entries.forEach { shape ->
                            val active = shape == selectedShape
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (active) OrbixViolet.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
                                    .border(1.dp, if (active) OrbixViolet else Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                                    .clickable { onSelectShape(shape) }
                                    .padding(16.dp)
                            ) {
                                Text(shape.label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    2 -> {
                        Text("Set as Default Home", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Home button dabane par Orbix Launcher khule, iske liye default Home app set karein.", color = Color.White.copy(alpha = 0.75f))
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    val launchedRole = runCatching {
                                        val rm = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                                        if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                                            roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                                            true
                                        } else {
                                            false
                                        }
                                    }.getOrDefault(false)
                                    if (!launchedRole) {
                                        openHomeSettingsFallback()
                                    }
                                } else {
                                    openHomeSettingsFallback()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = OrbixCyan, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            Text("Set Default & Enter Orbix", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(onClick = onFinish, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text("Skip for Now", color = Color.White.copy(alpha = 0.7f))
                        }
                    }
                }
            }
        }

        if (pagerState.currentPage < 2) {
            Button(
                onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                colors = ButtonDefaults.buttonColors(containerColor = OrbixCyan, contentColor = Color.Black),
                modifier = Modifier.align(Alignment.BottomEnd)
            ) {
                Text("Next", fontWeight = FontWeight.Bold)
            }
        }
    }
}
