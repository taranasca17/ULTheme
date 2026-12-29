package com.ultheme.app.core.perf

import android.os.Debug

data class MemorySnapshot(
    val javaHeapUsedMb: Float,
    val javaHeapMaxMb: Float,
    val nativeHeapMb: Float,
    val iconCacheCount: Int,
    val iconCacheUsedKb: Int,
    val iconCacheLimitKb: Int
)

object MemoryMonitor {
    fun capture(iconCache: IconCache): MemorySnapshot {
        val runtime = Runtime.getRuntime()
        val usedBytes = runtime.totalMemory() - runtime.freeMemory()
        val maxBytes = runtime.maxMemory()
        val nativeBytes = Debug.getNativeHeapAllocatedSize()
        return MemorySnapshot(
            javaHeapUsedMb = usedBytes / (1024f * 1024f),
            javaHeapMaxMb = maxBytes / (1024f * 1024f),
            nativeHeapMb = nativeBytes / (1024f * 1024f),
            iconCacheCount = iconCache.itemCount(),
            iconCacheUsedKb = iconCache.usedKb(),
            iconCacheLimitKb = iconCache.limitKb()
        )
    }
}
