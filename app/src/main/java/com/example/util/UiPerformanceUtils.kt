package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight UI performance helpers to keep Compose LazyColumns smooth even on 2GB-4GB RAM phones:
 * - ThreadLocal date formatters (avoids expensive SimpleDateFormat allocations on scroll)
 * - In-memory file-existence cache that short-circuits without launching IO coroutines on cache hit
 * - Bounded in-memory waveform bar cache so MediaExtractor runs at most once per voice file
 */
object UiPerformanceUtils {

    private val shortDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat {
            return SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
        }
    }

    private val dateTimeFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat {
            return SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault())
        }
    }

    private val fileExistsCache = ConcurrentHashMap<String, Boolean>()
    private val waveformCache = ConcurrentHashMap<String, List<Float>>()

    var fileCacheVersion by mutableIntStateOf(0)
        private set

    fun formatShortDate(timestamp: Long): String {
        return try {
            shortDateFormatter.get()?.format(Date(timestamp)) ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun formatDateTime(timestamp: Long): String {
        return try {
            dateTimeFormatter.get()?.format(Date(timestamp)) ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun invalidateFileCache(path: String?) {
        if (!path.isNullOrBlank()) {
            fileExistsCache.remove(path)
            waveformCache.remove(path)
        }
    }

    fun clearFileExistsCache() {
        fileExistsCache.clear()
        fileCacheVersion += 1
    }

    fun markFileExists(path: String?, exists: Boolean) {
        if (!path.isNullOrBlank()) {
            fileExistsCache[path] = exists
            if (!exists) {
                waveformCache.remove(path)
            }
        }
    }

    fun getCachedFileExists(path: String?): Boolean? {
        if (path.isNullOrBlank()) return false
        return fileExistsCache[path]
    }

    fun getCachedWaveform(path: String?): List<Float>? {
        if (path.isNullOrBlank()) return null
        return waveformCache[path]
    }

    fun cacheWaveform(path: String?, bars: List<Float>) {
        if (!path.isNullOrBlank() && bars.isNotEmpty()) {
            if (waveformCache.size > 64) {
                waveformCache.clear()
            }
            waveformCache[path] = bars
        }
    }
}

/**
 * Checks whether a local media/PDF file exists and is non-empty without blocking the Main UI thread.
 * Fast-paths cache hits with zero coroutine/disk overhead while keeping Compose state slots stable.
 */
@Composable
fun rememberFileExists(path: String?, minBytes: Long = 50L): Boolean {
    if (path.isNullOrBlank()) return false
    val cacheVersion = UiPerformanceUtils.fileCacheVersion
    val cachedNow = UiPerformanceUtils.getCachedFileExists(path)
    val existsState by produceState(
        initialValue = cachedNow ?: false,
        key1 = path,
        key2 = minBytes,
        key3 = cacheVersion
    ) {
        val cached = UiPerformanceUtils.getCachedFileExists(path)
        if (cached != null) {
            value = cached
            return@produceState
        }
        val verified = withContext(Dispatchers.IO) {
            try {
                val f = File(path)
                f.exists() && f.length() > minBytes
            } catch (_: Exception) {
                false
            }
        }
        UiPerformanceUtils.markFileExists(path, verified)
        value = verified
    }
    return cachedNow ?: existsState
}
