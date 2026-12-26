package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.util.LruCache
import com.example.data.storage.MonkExternalStorageManager
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File

object MonkBitmapCache {
    private val maxCacheKb: Int = minOf(
        (Runtime.getRuntime().maxMemory() / 1024L / 8L).toInt().coerceAtLeast(4096),
        24 * 1024
    )

    private val cache = object : LruCache<String, Bitmap>(maxCacheKb) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return (value.byteCount / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): Bitmap? {
        val bmp = cache.get(key) ?: return null
        return if (bmp.isRecycled) {
            cache.remove(key)
            null
        } else {
            bmp
        }
    }

    fun put(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled) {
            cache.put(key, bitmap)
        }
    }

    fun invalidateByPrefix(prefix: String) {
        cache.snapshot().keys
            .filter { it.startsWith(prefix) }
            .forEach { cache.remove(it) }
    }

    fun trimToRatio(fraction: Float) {
        if (fraction <= 0f) {
            cache.evictAll()
        } else {
            val target = (maxCacheKb * fraction).toInt().coerceAtLeast(0)
            cache.trimToSize(target)
        }
    }

    fun clearAll() {
        cache.evictAll()
    }
}

class PdfMonkApplication : Application() {
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val appCtx = applicationContext
        val localFiles = filesDir
        val localCache = cacheDir
        // Defer PdfBox resource loading and directory creation off the main thread for faster cold start.
        initScope.launch {
            runCatching {
                PDFBoxResourceLoader.init(appCtx)
            }
            File(localFiles, "vault").mkdirs()
            File(localFiles, "support_packs").mkdirs()
            File(localFiles, "support_packs/tessdata").mkdirs()
            File(localCache, "exports").mkdirs()
            runCatching { MonkExternalStorageManager.ensureFolders(appCtx) }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND ||
                level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> MonkBitmapCache.clearAll()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        MonkBitmapCache.clearAll()
    }
}
