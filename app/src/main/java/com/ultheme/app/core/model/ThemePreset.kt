package com.ultheme.app.core.model

import org.json.JSONObject

/**
 * Skema tema terstruktur (dipakai bersama oleh Editor, Theme Library, dan AI Generator).
 * Validasi dilakukan sebelum tema diterapkan — tidak pernah mengeksekusi kode arbitrer.
 */
data class ThemePreset(
    val id: String,
    val name: String,
    val description: String,
    val style: String,
    val backgroundHex: String,
    val surfaceHex: String,
    val accentHex: String,
    val secondaryAccentHex: String,
    val textPrimaryHex: String,
    val textSecondaryHex: String,
    val dockAlpha: Float,
    val clockSizeSp: Int,
    val showDate: Boolean,
    val showSearchHint: Boolean,
    val isBuiltIn: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("description", description)
        put("style", style)
        put("backgroundHex", backgroundHex)
        put("surfaceHex", surfaceHex)
        put("accentHex", accentHex)
        put("secondaryAccentHex", secondaryAccentHex)
        put("textPrimaryHex", textPrimaryHex)
        put("textSecondaryHex", textSecondaryHex)
        put("dockAlpha", dockAlpha.toDouble().coerceIn(0.1, 1.0))
        put("clockSizeSp", clockSizeSp.coerceIn(32, 76))
        put("showDate", showDate)
        put("showSearchHint", showSearchHint)
        put("isBuiltIn", isBuiltIn)
    }

    companion object {
        private val HEX_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        fun sanitizeHex(value: String?, fallback: String): String {
            val trimmed = value?.trim().orEmpty()
            return if (HEX_REGEX.matches(trimmed)) trimmed.uppercase() else fallback
        }

        fun fromJson(obj: JSONObject): ThemePreset {
            val id = obj.optString("id").ifBlank { "theme_${System.currentTimeMillis()}" }
            val name = obj.optString("name").trim().ifBlank { "Tema Kustom" }.take(40)
            return ThemePreset(
                id = id,
                name = name,
                description = obj.optString("description").trim().take(180),
                style = obj.optString("style").ifBlank { "Minimalist" }.take(30),
                backgroundHex = sanitizeHex(obj.optString("backgroundHex"), "#0A0A0F"),
                surfaceHex = sanitizeHex(obj.optString("surfaceHex"), "#15151E"),
                accentHex = sanitizeHex(obj.optString("accentHex"), "#7C4DFF"),
                secondaryAccentHex = sanitizeHex(obj.optString("secondaryAccentHex"), "#FF7A2F"),
                textPrimaryHex = sanitizeHex(obj.optString("textPrimaryHex"), "#F5F5FA"),
                textSecondaryHex = sanitizeHex(obj.optString("textSecondaryHex"), "#9E9EB5"),
                dockAlpha = obj.optDouble("dockAlpha", 0.72).toFloat().coerceIn(0.15f, 1.0f),
                clockSizeSp = obj.optInt("clockSizeSp", 52).coerceIn(32, 76),
                showDate = obj.optBoolean("showDate", true),
                showSearchHint = obj.optBoolean("showSearchHint", true),
                isBuiltIn = obj.optBoolean("isBuiltIn", false)
            )
        }

        val BUILT_IN_THEMES: List<ThemePreset> = listOf(
            ThemePreset(
                id = "obsidian",
                name = "ULTheme Obsidian",
                description = "Hitam minimalis dengan aksen ungu elektrik & oranye hangat.",
                style = "Minimal Dark",
                backgroundHex = "#0A0A0F",
                surfaceHex = "#14141C",
                accentHex = "#7C4DFF",
                secondaryAccentHex = "#FF7A2F",
                textPrimaryHex = "#F3F3F8",
                textSecondaryHex = "#9C9CB2",
                dockAlpha = 0.72f,
                clockSizeSp = 52,
                showDate = true,
                showSearchHint = true,
                isBuiltIn = true
            ),
            ThemePreset(
                id = "crimson_fantasy",
                name = "Crimson Fantasy",
                description = "Nuansa gelap fantasi dengan aksen merah tua dan emas.",
                style = "Dark Fantasy",
                backgroundHex = "#0D080A",
                surfaceHex = "#1B1114",
                accentHex = "#B71C1C",
                secondaryAccentHex = "#D4AF37",
                textPrimaryHex = "#F7EFEA",
                textSecondaryHex = "#B39B9B",
                dockAlpha = 0.80f,
                clockSizeSp = 56,
                showDate = true,
                showSearchHint = false,
                isBuiltIn = true
            ),
            ThemePreset(
                id = "nordic_slate",
                name = "Nordic Slate",
                description = "Abu-abu kebiruan tenang dengan jam ringkas dan kontras nyaman.",
                style = "Clean Slate",
                backgroundHex = "#0F141A",
                surfaceHex = "#19212B",
                accentHex = "#4FC3F7",
                secondaryAccentHex = "#80CBC4",
                textPrimaryHex = "#ECEFF4",
                textSecondaryHex = "#93A1B2",
                dockAlpha = 0.65f,
                clockSizeSp = 48,
                showDate = true,
                showSearchHint = true,
                isBuiltIn = true
            ),
            ThemePreset(
                id = "emerald_minimal",
                name = "Emerald Minimal",
                description = "Sangat hemat mata untuk layar OLED dengan aksen hijau zamrud.",
                style = "OLED Minimal",
                backgroundHex = "#050A08",
                surfaceHex = "#0E1814",
                accentHex = "#10B981",
                secondaryAccentHex = "#34D399",
                textPrimaryHex = "#ECFDF5",
                textSecondaryHex = "#8BA89B",
                dockAlpha = 0.60f,
                clockSizeSp = 46,
                showDate = true,
                showSearchHint = false,
                isBuiltIn = true
            )
        )
    }
}
