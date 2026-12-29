package com.ultheme.app

import android.app.Application
import android.content.ComponentCallbacks2
import com.ultheme.app.core.perf.IconCache
import com.ultheme.app.launcher.AppRepository
import com.ultheme.app.storage.SettingsDataStore
import com.ultheme.app.storage.ThemeRepository

/**
 * Application singleton ringan tanpa DI berat.
 * Melepas cache bitmap otomatis ketika sistem Android meminta penghematan RAM (onTrimMemory).
 */
class ULThemeApp : Application() {

    lateinit var settingsDataStore: SettingsDataStore
        private set

    lateinit var iconCache: IconCache
        private set

    lateinit var appRepository: AppRepository
        private set

    lateinit var themeRepository: ThemeRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settingsDataStore = SettingsDataStore(applicationContext)
        iconCache = IconCache()
        appRepository = AppRepository(applicationContext, iconCache)
        themeRepository = ThemeRepository(applicationContext)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) {
            iconCache.clear()
        } else if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) {
            iconCache.trimToHalf()
        }
    }
}
