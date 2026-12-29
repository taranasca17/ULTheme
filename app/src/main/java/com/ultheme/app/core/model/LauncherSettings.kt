package com.ultheme.app.core.model

/**
 * Profil performa yang benar-benar mengubah penggunaan RAM, resolusi cache ikon, dan animasi.
 */
enum class PerformanceProfile(
    val label: String,
    val description: String,
    val iconCacheSizePx: Int,
    val maxCacheKb: Int,
    val enableAnimations: Boolean
) {
    LITE(
        label = "Lite",
        description = "Ultra-ringan: tanpa animasi berat, cache ikon 72px (maks 3 MB), hemat RAM & baterai.",
        iconCacheSizePx = 72,
        maxCacheKb = 3 * 1024,
        enableAnimations = false
    ),
    BALANCED(
        label = "Balanced",
        description = "Seimbang: transisi halus, cache ikon 96px (maks 6 MB).",
        iconCacheSizePx = 96,
        maxCacheKb = 6 * 1024,
        enableAnimations = true
    ),
    ADVANCED(
        label = "Advanced",
        description = "Visual penuh: animasi lengkap, cache ikon 128px (maks 10 MB).",
        iconCacheSizePx = 128,
        maxCacheKb = 10 * 1024,
        enableAnimations = true
    )
}

enum class SortOrder(val label: String) {
    AZ("A–Z"),
    ZA("Z–A")
}

data class LauncherSettings(
    val gridColumns: Int = 4,
    val showAppLabels: Boolean = true,
    val iconSizeDp: Int = 50,
    val performanceProfile: PerformanceProfile = PerformanceProfile.LITE,
    val showDock: Boolean = true,
    val activeThemeId: String = "obsidian",
    val sortOrder: SortOrder = SortOrder.AZ,
    val hiddenPackages: Set<String> = emptySet(),
    val dockPackages: List<String> = emptyList(),
    val doubleTapOpensStudio: Boolean = true,
    val geminiApiKey: String = ""
)
