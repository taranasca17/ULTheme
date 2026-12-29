package com.ultheme.app.core.perf

import android.graphics.Bitmap
import android.util.LruCache

/**
 * Cache bitmap ikon berbasis LruCache dengan batas memori ketat (default 3 MB pada mode Lite).
 * Mencegah alokasi bitmap berulang saat scroll App Drawer.
 */
class IconCache(initialMaxKb: Int = 3 * 1024) {

    @Volatile
    private var maxKb: Int = initialMaxKb

    private val cache = object : LruCache<String, Bitmap>(initialMaxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        cache.put(key, bitmap)
    }

    fun resizeLimit(newMaxKb: Int) {
        val safe = newMaxKb.coerceIn(1024, 16 * 1024)
        if (safe != maxKb) {
            maxKb = safe
            cache.resize(safe)
        }
    }

    fun trimToHalf() {
        cache.trimToSize(maxKb / 2)
    }

    fun clear() {
        cache.evictAll()
    }

    fun usedKb(): Int = cache.size()
    fun itemCount(): Int = cache.snapshot().size
    fun limitKb(): Int = maxKb
}
