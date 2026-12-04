package dev.orbix.launcher.data.repository

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import dev.orbix.launcher.data.model.AppCategory
import dev.orbix.launcher.data.model.AppInfo
import dev.orbix.launcher.data.model.AppShortcutItem
import dev.orbix.launcher.data.model.SystemTelemetry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val packageManager = context.packageManager

    private val iconCache = object : LruCache<String, ImageBitmap>(180) {}

    suspend fun loadInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val selfPkg = context.packageName
        val myHandle = Process.myUserHandle()
        val profiles = userManager.userProfiles
        val result = mutableListOf<AppInfo>()

        for (profile in profiles) {
            val activities = launcherApps.getActivityList(null, profile)
            for (activity in activities) {
                val pkg = activity.applicationInfo.packageName
                if (pkg == selfPkg) continue
                val installTime = runCatching {
                    packageManager.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)

                result.add(
                    AppInfo(
                        packageName = pkg,
                        activityName = activity.componentName.className,
                        label = activity.label.toString(),
                        userHandle = profile,
                        category = mapCategory(activity.applicationInfo),
                        firstInstallTime = installTime,
                        isWorkProfile = profile != myHandle
                    )
                )
            }
        }
        result.sortedBy { it.label.lowercase() }
    }

    fun getAppIcon(app: AppInfo): ImageBitmap? {
        val key = "${app.packageName}:${app.userHandle.hashCode()}"
        iconCache.get(key)?.let { return it }

        val activities = launcherApps.getActivityList(app.packageName, app.userHandle)
        val drawable = activities.firstOrNull { it.componentName.className == app.activityName }
            ?.getBadgedIcon(0)
            ?: activities.firstOrNull()?.getBadgedIcon(0)
            ?: return null

        val bmp = drawableToBitmap(drawable, 144)
        val imageBitmap = bmp.asImageBitmap()
        iconCache.put(key, imageBitmap)
        return imageBitmap
    }

    fun clearIconCacheForPackage(packageName: String) {
        val keys = iconCache.snapshot().keys.filter { it.startsWith("$packageName:") }
        keys.forEach { iconCache.remove(it) }
    }

    fun launchApp(app: AppInfo) {
        val component = ComponentName(app.packageName, app.activityName)
        runCatching {
            launcherApps.startMainActivity(component, app.userHandle, null, null)
        }
    }

    fun launchInPopUpWindow(app: AppInfo) {
        val intent = packageManager.getLaunchIntentForPackage(app.packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        val options = ActivityOptions.makeBasic()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching {
                val method = ActivityOptions::class.java.getMethod("setLaunchWindowingMode", Int::class.javaPrimitiveType)
                method.invoke(options, 5) // WINDOWING_MODE_FREEFORM
            }
        }
        val dm = context.resources.displayMetrics
        val bounds = Rect(
            (dm.widthPixels * 0.1f).toInt(),
            (dm.heightPixels * 0.18f).toInt(),
            (dm.widthPixels * 0.9f).toInt(),
            (dm.heightPixels * 0.72f).toInt()
        )
        options.setLaunchBounds(bounds)
        runCatching {
            context.startActivity(intent, options.toBundle())
        }.onFailure {
            launchApp(app)
        }
    }

    fun launchAppPair(primaryPackage: String, secondaryPackage: String) {
        val primaryIntent = packageManager.getLaunchIntentForPackage(primaryPackage) ?: return
        val secondaryIntent = packageManager.getLaunchIntentForPackage(secondaryPackage) ?: return
        primaryIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
        secondaryIntent.addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or
                Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        )
        runCatching {
            context.startActivity(primaryIntent)
            context.startActivity(secondaryIntent)
        }
    }

    fun getDynamicShortcuts(app: AppInfo): List<AppShortcutItem> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
            }
            launcherApps.getShortcuts(query, app.userHandle)
                ?.take(4)
                ?.map {
                    AppShortcutItem(
                        id = it.id,
                        label = (it.shortLabel ?: it.longLabel ?: it.id).toString(),
                        packageName = app.packageName,
                        userHandle = app.userHandle
                    )
                } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            runCatching {
                launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, shortcut.userHandle)
            }
        }
    }

    fun openAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun uninstallApp(packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun registerCallback(callback: LauncherApps.Callback) {
        launcherApps.registerCallback(callback)
    }

    fun unregisterCallback(callback: LauncherApps.Callback) {
        launcherApps.unregisterCallback(callback)
    }

    fun getTelemetry(): SystemTelemetry {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val battery = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        val stat = StatFs(Environment.getDataDirectory().path)
        val freeGb = stat.availableBytes / (1024f * 1024f * 1024f)
        val totalGb = stat.totalBytes / (1024f * 1024f * 1024f)
        return SystemTelemetry(battery, freeGb, totalGb)
    }

    private fun mapCategory(info: ApplicationInfo): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return when (info.category) {
                ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
                ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
                else -> AppCategory.UTILITIES
            }
        }
        return AppCategory.UTILITIES
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }
}
