package com.ultheme.app.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.ultheme.app.MainActivity
import com.ultheme.app.ULThemeApp
import com.ultheme.app.core.model.InstalledApp
import com.ultheme.app.core.model.LauncherSettings
import com.ultheme.app.core.model.ThemePreset
import com.ultheme.app.ui.theme.ULThemeTheme
import kotlinx.coroutines.launch

/**
 * Home Launcher ultra-ringan:
 * - Jam diperbarui oleh BroadcastReceiver ACTION_TIME_TICK (nol polling coroutine!).
 * - Ikon dimuat asinkron ke IconCache sesuai profil performa.
 */
class LauncherActivity : ComponentActivity() {

    private val app get() = application as ULThemeApp
    private val installedApps = mutableStateListOf<InstalledApp>()
    private val themes = mutableStateListOf<ThemePreset>().apply {
        addAll(ThemePreset.BUILT_IN_THEMES)
    }
    private var isLoading by mutableStateOf(true)
    private var isDrawerOpen by mutableStateOf(false)
    private var currentTimeMillis by mutableLongStateOf(System.currentTimeMillis())

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps(forceRefresh = true)
        }
    }

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            currentTimeMillis = System.currentTimeMillis()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ContextCompat.registerReceiver(
            this,
            packageReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        ContextCompat.registerReceiver(
            this,
            timeReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        refreshApps(forceRefresh = false)
        refreshThemes()

        setContent {
            ULThemeTheme {
                val settings by app.settingsDataStore.settingsFlow
                    .collectAsState(initial = LauncherSettings())

                LaunchedEffect(settings.performanceProfile) {
                    app.iconCache.resizeLimit(settings.performanceProfile.maxCacheKb)
                }

                val activeTheme = themes.firstOrNull { it.id == settings.activeThemeId }
                    ?: ThemePreset.BUILT_IN_THEMES.first()

                LauncherHomeScreen(
                    apps = installedApps,
                    settings = settings,
                    theme = activeTheme,
                    currentTimeMillis = currentTimeMillis,
                    isLoading = isLoading,
                    isDrawerOpen = isDrawerOpen,
                    loadIcon = { target, sizePx ->
                        app.appRepository.loadIconBitmap(target, sizePx)
                    },
                    onToggleDrawer = { isDrawerOpen = it },
                    onAppClick = { app.appRepository.launchApp(it) },
                    onAppInfo = { app.appRepository.openAppInfo(it.packageName) },
                    onHideApp = { selected ->
                        lifecycleScope.launch {
                            app.settingsDataStore.toggleHiddenPackage(selected.packageName)
                        }
                    },
                    onOpenStudio = {
                        startActivity(Intent(this, MainActivity::class.java))
                    },
                    onRefreshApps = { refreshApps(forceRefresh = true) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        currentTimeMillis = System.currentTimeMillis()
        refreshThemes()
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(packageReceiver) }
        runCatching { unregisterReceiver(timeReceiver) }
        super.onDestroy()
    }

    private fun refreshApps(forceRefresh: Boolean) {
        lifecycleScope.launch {
            isLoading = true
            val list = app.appRepository.loadInstalledApps(forceRefresh = forceRefresh)
            installedApps.clear()
            installedApps.addAll(list)
            isLoading = false
        }
    }

    private fun refreshThemes() {
        lifecycleScope.launch {
            val loaded = app.themeRepository.loadAllThemes()
            themes.clear()
            themes.addAll(loaded)
        }
    }
}
