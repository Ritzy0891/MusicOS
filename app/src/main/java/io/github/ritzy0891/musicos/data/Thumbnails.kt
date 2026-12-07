package io.github.ritzy0891.musicos.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.util.Size

/**
 * Miniaturas de carátula, decodificadas ya al tamaño final (como en la versión de
 * PC) y guardadas en una caché pequeña para no gastar RAM.
 */
object Thumbnails {
    private object None

    private val cache = object : LruCache<Long, Any>(12 * 1024 * 1024) {
        override fun sizeOf(key: Long, value: Any) =
            if (value is Bitmap) value.allocationByteCount else 64
    }

    fun cached(songId: Long): Bitmap? = cache.get(songId) as? Bitmap

    fun isKnown(songId: Long) = cache.get(songId) != null

    /** Llamar fuera del hilo principal. */
    fun load(context: Context, song: Song, px: Int): Bitmap? {
        cache.get(song.id)?.let { return it as? Bitmap }
        val bmp = runCatching {
            if (Build.VERSION.SDK_INT >= 29) {
                context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
            } else {
                legacy(context, song.albumId, px)
            }
        }.getOrNull()
        cache.put(song.id, bmp ?: None)
        return bmp
    }

    /** Carátula grande para «Reproduciendo»: sin caché, solo se guarda la actual. */
    fun loadLarge(context: Context, song: Song, px: Int): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= 29) {
            context.contentResolver.loadThumbnail(song.uri, Size(px, px), null)
        } else {
            legacy(context, song.albumId, px)
        }
    }.getOrNull()

    private fun legacy(context: Context, albumId: Long, px: Int): Bitmap? {
        val uri = ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId)
        val r = context.contentResolver
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        r.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        var sample = 1
        while (opts.outWidth / (sample * 2) >= px && opts.outHeight / (sample * 2) >= px) sample *= 2
        val real = BitmapFactory.Options().apply { inSampleSize = sample }
        return r.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, real) }
    }
}
