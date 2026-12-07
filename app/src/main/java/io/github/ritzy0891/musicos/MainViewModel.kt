package io.github.ritzy0891.musicos

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.ritzy0891.musicos.data.MusicScanner
import io.github.ritzy0891.musicos.data.Song
import io.github.ritzy0891.musicos.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NowPlaying(val songId: Long?, val isPlaying: Boolean)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("musicos", Context.MODE_PRIVATE)

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _now = MutableStateFlow(NowPlaying(null, false))
    val now: StateFlow<NowPlaying> = _now.asStateFlow()

    private var controller: MediaController? = null

    val lyricsFolder: Uri? get() = prefs.getString("lyrics_tree", null)?.let(Uri::parse)

    fun setLyricsFolder(uri: Uri) {
        prefs.edit().putString("lyrics_tree", uri.toString()).apply()
        rescan()
    }

    fun rescan() {
        if (_scanning.value) return
        _scanning.value = true
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            _songs.value = withContext(Dispatchers.IO) { MusicScanner.scan(ctx, lyricsFolder) }
            _scanning.value = false
        }
    }

    fun connect() {
        if (controller != null) return
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        future.addListener({
            val c = runCatching { future.get() }.getOrNull() ?: return@addListener
            controller = c
            c.addListener(object : Player.Listener {
                override fun onEvents(player: Player, events: Player.Events) = publish(player)
            })
            publish(c)
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun publish(p: Player) {
        _now.value = NowPlaying(p.currentMediaItem?.mediaId?.toLongOrNull(), p.isPlaying)
    }

    /** Toca una canción: la lista visible pasa a ser la cola, empezando por ella. */
    fun play(list: List<Song>, index: Int) {
        val c = controller ?: return
        c.setMediaItems(list.map(::toItem), index, 0L)
        c.prepare()
        c.play()
    }

    fun playNext(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) return play(listOf(song), 0)
        c.addMediaItem(c.currentMediaItemIndex + 1, toItem(song))
    }

    fun enqueue(song: Song) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) return play(listOf(song), 0)
        c.addMediaItem(toItem(song))
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else {
            if (c.playbackState == Player.STATE_IDLE) c.prepare()
            c.play()
        }
    }

    fun next() {
        controller?.seekToNext()
    }

    private fun toItem(s: Song) = MediaItem.Builder()
        .setMediaId(s.id.toString())
        .setUri(s.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(s.title)
                .setArtist(s.artist)
                .setAlbumTitle(s.album)
                .build()
        )
        .build()

    override fun onCleared() {
        controller?.release()
        controller = null
    }
}
