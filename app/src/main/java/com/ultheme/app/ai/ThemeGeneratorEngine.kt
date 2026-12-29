package com.ultheme.app.ai

import com.ultheme.app.core.model.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class GenerationResult(
    val preset: ThemePreset,
    val source: String,
    val note: String
)

/**
 * Mesin pembuat tema:
 * 1. Jika API key Gemini diisi oleh pengguna -> memanggil REST API resmi secara ringan (tanpa SDK berat).
 * 2. Jika kosong atau offline -> menggunakan sintesis lokal Rp0 berdasarkan kata kunci prompt.
 */
object ThemeGeneratorEngine {

    suspend fun generate(prompt: String, apiKey: String): GenerationResult =
        withContext(Dispatchers.IO) {
            val cleanPrompt = prompt.trim().ifBlank { "minimalist dark ungu" }
            if (apiKey.isNotBlank()) {
                val remote = runCatching { callGeminiApi(cleanPrompt, apiKey.trim()) }.getOrNull()
                if (remote != null) {
                    return@withContext GenerationResult(
                        preset = remote,
                        source = "Gemini API",
                        note = "Tema dibuat menggunakan Gemini API dan lulus validasi JSON."
                    )
                }
            }
            GenerationResult(
                preset = generateOffline(cleanPrompt),
                source = "Mesin Lokal (Offline Rp0)",
                note = if (apiKey.isBlank()) {
                    "Dibuat secara instan & ringan tanpa kuota internet. Isi API key opsional di Settings untuk generasi Gemini AI."
                } else {
                    "Panggilan Gemini gagal/offline; otomatis memakai sintesis lokal agar tetap berfungsi."
                }
            )
        }

    private fun callGeminiApi(prompt: String, apiKey: String): ThemePreset? {
        val endpoint =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=$apiKey"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }

        val instruction = """
            Balas HANYA satu objek JSON valid tanpa markdown dengan key persis:
            name (string), description (string), style (string),
            backgroundHex (#RRGGBB), surfaceHex (#RRGGBB), accentHex (#RRGGBB),
            secondaryAccentHex (#RRGGBB), textPrimaryHex (#RRGGBB), textSecondaryHex (#RRGGBB),
            dockAlpha (float 0.3-0.95), clockSizeSp (int 38-68),
            showDate (boolean), showSearchHint (boolean).
            Prompt tema pengguna: $prompt
        """.trimIndent()

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", instruction))
                    )
                )
            )
        }

        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(payload.toString())
        }

        if (conn.responseCode !in 200..299) {
            conn.disconnect()
            return null
        }

        val rawBody = BufferedReader(conn.inputStream.reader(Charsets.UTF_8)).use { it.readText() }
        conn.disconnect()

        val text = JSONObject(rawBody)
            .getJSONArray("candidates")
            .getJSONObject(0)
            .getJSONObject("content")
            .getJSONArray("parts")
            .getJSONObject(0)
            .getString("text")
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val parsed = JSONObject(text)
        parsed.put("id", "ai_${System.currentTimeMillis()}")
        parsed.put("isBuiltIn", false)
        return ThemePreset.fromJson(parsed)
    }

    private fun generateOffline(prompt: String): ThemePreset {
        val p = prompt.lowercase()
        val id = "local_${System.currentTimeMillis()}"

        return when {
            p.contains("merah") || p.contains("red") || p.contains("fantasy") || p.contains("emas") || p.contains("gold") ->
                ThemePreset(
                    id = id,
                    name = "Crimson Gold",
                    description = "Hasil sintesis lokal dari prompt: $prompt",
                    style = "Dark Fantasy",
                    backgroundHex = "#0D0709",
                    surfaceHex = "#1C1013",
                    accentHex = "#C62828",
                    secondaryAccentHex = "#E0B64A",
                    textPrimaryHex = "#F8EFEA",
                    textSecondaryHex = "#B59C99",
                    dockAlpha = 0.78f,
                    clockSizeSp = 56,
                    showDate = true,
                    showSearchHint = !p.contains("minimal")
                )

            p.contains("cyber") || p.contains("neon") || p.contains("futuris") || p.contains("ungu") || p.contains("purple") ->
                ThemePreset(
                    id = id,
                    name = "Cyber Violet",
                    description = "Hasil sintesis lokal dari prompt: $prompt",
                    style = "Cyberpunk",
                    backgroundHex = "#090814",
                    surfaceHex = "#141229",
                    accentHex = "#9D4EDD",
                    secondaryAccentHex = "#00E5FF",
                    textPrimaryHex = "#F2EEFF",
                    textSecondaryHex = "#9A92BA",
                    dockAlpha = 0.70f,
                    clockSizeSp = 54,
                    showDate = true,
                    showSearchHint = true
                )

            p.contains("hijau") || p.contains("green") || p.contains("hutan") || p.contains("alam") || p.contains("emerald") ->
                ThemePreset(
                    id = id,
                    name = "Forest Minimal",
                    description = "Hasil sintesis lokal dari prompt: $prompt",
                    style = "Natural Dark",
                    backgroundHex = "#060D09",
                    surfaceHex = "#0F1D16",
                    accentHex = "#2ECC71",
                    secondaryAccentHex = "#A3E635",
                    textPrimaryHex = "#EFFDF5",
                    textSecondaryHex = "#8CA89A",
                    dockAlpha = 0.65f,
                    clockSizeSp = 50,
                    showDate = true,
                    showSearchHint = false
                )

            p.contains("oranye") || p.contains("orange") || p.contains("sunset") || p.contains("senja") ->
                ThemePreset(
                    id = id,
                    name = "Sunset Ember",
                    description = "Hasil sintesis lokal dari prompt: $prompt",
                    style = "Warm Dark",
                    backgroundHex = "#0E0A08",
                    surfaceHex = "#1D1511",
                    accentHex = "#FF7A2F",
                    secondaryAccentHex = "#FFB74D",
                    textPrimaryHex = "#FFF3E8",
                    textSecondaryHex = "#B59C8C",
                    dockAlpha = 0.74f,
                    clockSizeSp = 52,
                    showDate = true,
                    showSearchHint = true
                )

            p.contains("biru") || p.contains("blue") || p.contains("ocean") || p.contains("laut") ->
                ThemePreset(
                    id = id,
                    name = "Deep Ocean",
                    description = "Hasil sintesis lokal dari prompt: $prompt",
                    style = "Cool Slate",
                    backgroundHex = "#080D14",
                    surfaceHex = "#111B27",
                    accentHex = "#38BDF8",
                    secondaryAccentHex = "#818CF8",
                    textPrimaryHex = "#F0F7FF",
                    textSecondaryHex = "#8DA3BA",
                    dockAlpha = 0.68f,
                    clockSizeSp = 50,
                    showDate = true,
                    showSearchHint = true
                )

            p.contains("terang") || p.contains("light") || p.contains("putih") || p.contains("white") ->
                ThemePreset(
                    id = id,
                    name = "Soft Minimal",
                    description = "Hasil sintesis lokal dari prompt: $prompt",
                    style = "Clean Soft",
                    backgroundHex = "#121318",
                    surfaceHex = "#1E2028",
                    accentHex = "#E2E8F0",
                    secondaryAccentHex = "#94A3B8",
                    textPrimaryHex = "#FFFFFF",
                    textSecondaryHex = "#AEB8C6",
                    dockAlpha = 0.55f,
                    clockSizeSp = 46,
                    showDate = true,
                    showSearchHint = false
                )

            else ->
                ThemePreset(
                    id = id,
                    name = "Custom Studio",
                    description = "Hasil sintesis lokal dari prompt: $prompt",
                    style = "Modern Minimal",
                    backgroundHex = "#0B0B11",
                    surfaceHex = "#161621",
                    accentHex = "#7C4DFF",
                    secondaryAccentHex = "#FF7A2F",
                    textPrimaryHex = "#F4F4F9",
                    textSecondaryHex = "#9E9EB5",
                    dockAlpha = 0.70f,
                    clockSizeSp = 50,
                    showDate = true,
                    showSearchHint = true
                )
        }
    }
}
