package com.ultheme.app.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.ultheme.app.core.model.InstalledApp
import com.ultheme.app.core.perf.IconCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Mengambil metadata aplikasi tanpa menahan objek Drawable di memori.
 * Ikon dirender asinkron sesuai resolusi profil performa ke dalam IconCache (LruCache).
 */
class AppRepository(
    private val context: Context,
    private val iconCache: IconCache
) {

    @Volatile
    private var cachedApps: List<InstalledApp> = emptyList()

    suspend fun loadInstalledApps(forceRefresh: Boolean = false): List<InstalledApp> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh && cachedApps.isNotEmpty()) {
                return@withContext cachedApps
            }

            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }

            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }

            val ownPackage = context.packageName
            val apps = resolveInfos
                .asSequence()
                .filter { it.activityInfo.packageName != ownPackage }
                .map { info ->
                    InstalledApp(
                        label = info.loadLabel(pm).toString(),
                        packageName = info.activityInfo.packageName,
                        className = info.activityInfo.name
                    )
                }
                .distinctBy { it.componentKey }
                .sortedBy { it.label.lowercase() }
                .toList()

            cachedApps = apps
            apps
        }

    suspend fun loadIconBitmap(app: InstalledApp, sizePx: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val cacheKey = "${app.componentKey}@$sizePx"
            iconCache.get(cacheKey)?.let { return@withContext it }

            val bitmap = runCatching {
                val drawable = context.packageManager.getActivityIcon(
                    ComponentName(app.packageName, app.className)
                )
                val target = sizePx.coerceIn(48, 144)
                val bmp = Bitmap.createBitmap(target, target, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                drawable.setBounds(0, 0, target, target)
                drawable.draw(canvas)
                bmp
            }.getOrNull()

            if (bitmap != null) {
                iconCache.put(cacheKey, bitmap)
            }
            bitmap
        }

    fun launchApp(app: InstalledApp): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = ComponentName(app.packageName, app.className)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun invalidateCache() {
        cachedApps = emptyList()
        iconCache.clear()
    }
}
