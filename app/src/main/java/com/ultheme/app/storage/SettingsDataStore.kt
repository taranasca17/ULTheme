package com.ultheme.app.storage

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ultheme.app.core.model.LauncherSettings
import com.ultheme.app.core.model.PerformanceProfile
import com.ultheme.app.core.model.SortOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ultheme_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val SHOW_APP_LABELS = booleanPreferencesKey("show_app_labels")
        val ICON_SIZE_DP = intPreferencesKey("icon_size_dp")
        val PERFORMANCE_PROFILE = stringPreferencesKey("performance_profile")
        val SHOW_DOCK = booleanPreferencesKey("show_dock")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val HIDDEN_PACKAGES = stringSetPreferencesKey("hidden_packages")
        val DOCK_PACKAGES = stringPreferencesKey("dock_packages")
        val DOUBLE_TAP_STUDIO = booleanPreferencesKey("double_tap_studio")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
    }

    val settingsFlow: Flow<LauncherSettings> = context.dataStore.data.map { prefs ->
        val profile = runCatching {
            PerformanceProfile.valueOf(prefs[Keys.PERFORMANCE_PROFILE] ?: PerformanceProfile.LITE.name)
        }.getOrDefault(PerformanceProfile.LITE)

        val sortOrder = runCatching {
            SortOrder.valueOf(prefs[Keys.SORT_ORDER] ?: SortOrder.AZ.name)
        }.getOrDefault(SortOrder.AZ)

        val dockList = prefs[Keys.DOCK_PACKAGES]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            ?: emptyList()

        LauncherSettings(
            gridColumns = (prefs[Keys.GRID_COLUMNS] ?: 4).coerceIn(3, 6),
            showAppLabels = prefs[Keys.SHOW_APP_LABELS] ?: true,
            iconSizeDp = (prefs[Keys.ICON_SIZE_DP] ?: 50).coerceIn(40, 68),
            performanceProfile = profile,
            showDock = prefs[Keys.SHOW_DOCK] ?: true,
            activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: "obsidian",
            sortOrder = sortOrder,
            hiddenPackages = prefs[Keys.HIDDEN_PACKAGES] ?: emptySet(),
            dockPackages = dockList,
            doubleTapOpensStudio = prefs[Keys.DOUBLE_TAP_STUDIO] ?: true,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: ""
        )
    }

    suspend fun updateGridColumns(columns: Int) {
        context.dataStore.edit { it[Keys.GRID_COLUMNS] = columns.coerceIn(3, 6) }
    }

    suspend fun updateShowAppLabels(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_APP_LABELS] = show }
    }

    suspend fun updateIconSizeDp(sizeDp: Int) {
        context.dataStore.edit { it[Keys.ICON_SIZE_DP] = sizeDp.coerceIn(40, 68) }
    }

    suspend fun updatePerformanceProfile(profile: PerformanceProfile) {
        context.dataStore.edit { it[Keys.PERFORMANCE_PROFILE] = profile.name }
    }

    suspend fun updateShowDock(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DOCK] = show }
    }

    suspend fun updateActiveThemeId(id: String) {
        context.dataStore.edit { it[Keys.ACTIVE_THEME_ID] = id }
    }

    suspend fun updateSortOrder(order: SortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun toggleHiddenPackage(pkg: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(pkg)) current.remove(pkg)
            prefs[Keys.HIDDEN_PACKAGES] = current
        }
    }

    suspend fun updateDoubleTapOpensStudio(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DOUBLE_TAP_STUDIO] = enabled }
    }

    suspend fun updateGeminiApiKey(apiKey: String) {
        context.dataStore.edit { it[Keys.GEMINI_API_KEY] = apiKey.trim() }
    }
}
