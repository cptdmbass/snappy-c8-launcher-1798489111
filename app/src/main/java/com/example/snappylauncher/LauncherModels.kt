package com.example.snappylauncher
import android.content.ComponentName
import android.graphics.*
import android.graphics.drawable.Drawable
import android.util.LruCache

data class AppEntry(val label: String, val packageName: String, val className: String, val componentName: ComponentName)
data class AppUiModel(val entry: AppEntry, val icon: Bitmap?)

object IconCache {
    private val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024).toInt()
    private val cacheSizeKb = (maxMemoryKb / 12).coerceIn(2048, 12288)
    private val cache = object : LruCache<String, Bitmap>(cacheSizeKb) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
    fun get(key: String): Bitmap? = cache.get(key)
    fun put(key: String, bitmap: Bitmap) { if (cache.get(key) == null) cache.put(key, bitmap) }
    fun removePackage(packageName: String) {
        for (key in cache.snapshot().keys) if (key.startsWith("$packageName/")) cache.remove(key)
    }
    fun clear() = cache.evictAll()
    fun drawableToScaledBitmap(drawable: Drawable, targetPx: Int): Bitmap {
        val safeSize = targetPx.coerceAtLeast(24)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
