package io.github.ritzy0891.musicos.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.File
import java.text.Collator

/**
 * Lee solo la carpeta de música que eligió el usuario: las canciones salen del
 * índice de MediaStore (rápido, ya tiene título/artista) filtrado por esa carpeta,
 * y los .lrc de la misma carpeta (mismo nombre que la canción).
 */
object MusicScanner {

    const val UNKNOWN_ARTIST = "Artista desconocido"

    /** Nombre legible de la carpeta elegida, p. ej. «Music/Playlist pc». */
    fun folderLabel(tree: Uri): String {
        val id = runCatching { DocumentsContract.getTreeDocumentId(tree) }.getOrNull() ?: return "Carpeta"
        val rel = id.substringAfter(':', "").trim('/')
        return rel.ifEmpty { "Almacenamiento interno" }
    }

    fun scan(context: Context, tree: Uri?): List<Song> {
        if (tree == null) return emptyList()
        val lrcIndex = LrcIndex.build(context, tree)
        val (selection, args) = folderSelection(tree)
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DISPLAY_NAME,
            @Suppress("DEPRECATION") MediaStore.Audio.Media.DATA,
        )
        val songs = ArrayList<Song>()
        context.contentResolver.query(
            collection, projection, selection, args, null,
        )?.use { c ->
            val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val iName = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
            @Suppress("DEPRECATION")
            val iData = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            while (c.moveToNext()) {
                val id = c.getLong(iId)
                val name = c.getString(iName).orEmpty()
                val base = name.substringBeforeLast('.')
                val artist = c.getString(iArtist)
                    ?.takeUnless { it.isBlank() || it == MediaStore.UNKNOWN_STRING }
                    ?: UNKNOWN_ARTIST
                songs += Song(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    title = c.getString(iTitle)?.takeUnless { it.isBlank() } ?: base,
                    artist = artist,
                    album = c.getString(iAlbum).orEmpty(),
                    albumId = c.getLong(iAlbumId),
                    durationMs = c.getLong(iDur),
                    lrc = lrcIndex[base.lowercase()] ?: siblingLrc(c.getString(iData)),
                )
            }
        }
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
        songs.sortWith { a, b -> collator.compare(a.title, b.title) }
        return songs
    }

    /** Filtro de MediaStore para quedarnos solo con los archivos de la carpeta elegida. */
    private fun folderSelection(tree: Uri): Pair<String, Array<String>> {
        val id = DocumentsContract.getTreeDocumentId(tree)
        val volume = id.substringBefore(':')
        val rel = id.substringAfter(':', "").trim('/')
        val like = if (rel.isEmpty()) "%" else rel.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "/%"
        return if (Build.VERSION.SDK_INT >= 29) {
            val vol = if (volume == "primary") MediaStore.VOLUME_EXTERNAL_PRIMARY else volume.lowercase()
            "${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ? ESCAPE '\\' AND ${MediaStore.Audio.Media.VOLUME_NAME} = ?" to
                arrayOf(if (rel.isEmpty()) "%" else like, vol)
        } else {
            @Suppress("DEPRECATION")
            "${MediaStore.Audio.Media.DATA} LIKE ? ESCAPE '\\'" to arrayOf(if (rel.isEmpty()) "%" else "%/$like")
        }
    }

    /** En Android ≤ 10 (o si el sistema lo permite) se puede leer el .lrc directamente. */
    private fun siblingLrc(path: String?): Uri? {
        if (path.isNullOrEmpty()) return null
        val f = File(path.substringBeforeLast('.') + ".lrc")
        return if (f.canRead()) Uri.fromFile(f) else null
    }
}

/**
 * Android 11+ no deja leer archivos .lrc con el permiso de audio; con la carpeta
 * elegida (permiso de acceso a carpeta) sí, así que aquí indexamos sus .lrc.
 */
object LrcIndex {
    fun build(context: Context, tree: Uri): Map<String, Uri> {
        val out = HashMap<String, Uri>()
        val root = DocumentsContract.getTreeDocumentId(tree)
        val pending = ArrayDeque<String>().apply { add(root) }
        val cols = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
        )
        runCatching {
            while (pending.isNotEmpty()) {
                val parent = pending.removeFirst()
                val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
                context.contentResolver.query(children, cols, null, null, null)?.use { c ->
                    while (c.moveToNext()) {
                        val docId = c.getString(0)
                        val name = c.getString(1).orEmpty()
                        if (c.getString(2) == DocumentsContract.Document.MIME_TYPE_DIR) {
                            pending.add(docId)
                        } else if (name.endsWith(".lrc", ignoreCase = true)) {
                            out[name.dropLast(4).lowercase()] =
                                DocumentsContract.buildDocumentUriUsingTree(tree, docId)
                        }
                    }
                }
            }
        }
        return out
    }
}
