package com.luyan.dontstarve.ui.components

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.IOException
import java.io.InputStream

/**
 * assets/img/{id}.png 的位图加载器：内存 LruCache，缺图返回 null 由 UI 用首字占位兜底。
 * 不引 Coil（无网络需求）；解码在调用方的 IO 线程完成。
 */
class BitmapLoader(private val readStream: (String) -> InputStream?) {

    constructor(assets: AssetManager) : this({ name ->
        try {
            assets.open(name)
        } catch (e: IOException) {
            null
        }
    })

    /** 小图（≤96dp）为主，取可用内存的 1/8 做缓存上限足够覆盖全部物品 */
    private val cache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(maxCacheBytes) {

        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** 加载物品图标；文件缺失 / 解码失败都返回 null */
    fun load(id: String): Bitmap? {
        cache.get(id)?.let { return it }
        val bmp = readStream("$IMG_DIR/$id.png")?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null
        cache.put(id, bmp)
        return bmp
    }

    companion object {
        const val IMG_DIR = "img"

        private val maxCacheBytes: Int =
            (Runtime.getRuntime().maxMemory() / 8).coerceIn(2L * 1024 * 1024, 32L * 1024 * 1024).toInt()
    }
}
