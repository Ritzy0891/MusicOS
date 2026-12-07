package io.github.ritzy0891.musicos.data

import android.net.Uri

/** Una canción de la biblioteca local (viene de MediaStore). */
data class Song(
    val id: Long,
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    /** Archivo .lrc con el mismo nombre junto a la canción, si lo encontramos. */
    val lrc: Uri?,
)
