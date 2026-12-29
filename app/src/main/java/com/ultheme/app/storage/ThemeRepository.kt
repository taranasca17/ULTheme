package com.ultheme.app.storage

import android.content.Context
import com.ultheme.app.core.model.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Menyimpan preset tema kustom ke file JSON lokal (tanpa Room KSP yang berat di build & RAM).
 */
class ThemeRepository(private val context: Context) {

    private val storageFile: File
        get() = File(context.filesDir, "custom_themes.json")

    suspend fun loadAllThemes(): List<ThemePreset> = withContext(Dispatchers.IO) {
        val custom = loadCustomThemes()
        ThemePreset.BUILT_IN_THEMES + custom
    }

    suspend fun saveCustomTheme(preset: ThemePreset): List<ThemePreset> = withContext(Dispatchers.IO) {
        val current = loadCustomThemes().toMutableList()
        val existingIndex = current.indexOfFirst { it.id == preset.id }
        val clean = preset.copy(isBuiltIn = false)
        if (existingIndex >= 0) {
            current[existingIndex] = clean
        } else {
            current.add(0, clean)
        }
        persistCustomThemes(current)
        ThemePreset.BUILT_IN_THEMES + current
    }

    suspend fun duplicateTheme(source: ThemePreset): ThemePreset = withContext(Dispatchers.IO) {
        val copy = source.copy(
            id = "copy_${System.currentTimeMillis()}",
            name = "${source.name} Copy".take(40),
            isBuiltIn = false
        )
        saveCustomTheme(copy)
        copy
    }

    suspend fun deleteCustomTheme(id: String): List<ThemePreset> = withContext(Dispatchers.IO) {
        val filtered = loadCustomThemes().filterNot { it.id == id }
        persistCustomThemes(filtered)
        ThemePreset.BUILT_IN_THEMES + filtered
    }

    suspend fun importThemeJson(rawJson: String): Result<ThemePreset> = withContext(Dispatchers.IO) {
        runCatching {
            val obj = JSONObject(rawJson.trim())
            val preset = ThemePreset.fromJson(obj).copy(
                id = "imp_${System.currentTimeMillis()}",
                isBuiltIn = false
            )
            saveCustomTheme(preset)
            preset
        }
    }

    private fun loadCustomThemes(): List<ThemePreset> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(storageFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until arr.length()) {
                    add(ThemePreset.fromJson(arr.getJSONObject(i)).copy(isBuiltIn = false))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistCustomThemes(list: List<ThemePreset>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        storageFile.writeText(arr.toString(), Charsets.UTF_8)
    }
}
