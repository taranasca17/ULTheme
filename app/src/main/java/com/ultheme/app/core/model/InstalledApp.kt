package com.ultheme.app.core.model

/**
 * Metadata aplikasi terpasang TANPA menyimpan Drawable berat di memori.
 * Ikon dirender on-demand lewat IconCache (LruCache bitmap hemat RAM).
 */
data class InstalledApp(
    val label: String,
    val packageName: String,
    val className: String
) {
    val componentKey: String get() = "$packageName/$className"
}
