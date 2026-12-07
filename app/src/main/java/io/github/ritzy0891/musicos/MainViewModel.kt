package io.github.ritzy0891.musicos

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import io.github.ritzy0891.musicos.data.AccentColor
import io.github.ritzy0891.musicos.data.Lrc
import io.github.ritzy0891.musicos.data.LrcLine
import io.github.ritzy0891.musicos.data.MusicScanner
import io.github.ritzy0891.musicos.data.Song
import io.github.ritzy0891.musicos.data.Thumbnails
import io.github.ritzy0891.musicos.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppStyle(val label: String, val description: String) {
    CLASICO("Clásico", "Blanco y negro. El color del álbum solo al reproducir."),
    COLOR("Color", "Toda la app con el color del álbum que suena."),
    OSCURO("Oscuro", "Fondo negro y pestañas abajo."),
}

data class NowPlaying(
    val songId: Long? = null,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    /** Ids de toda la cola, en orden de reproducción. */
    val queue: List<Long> = emptyList(),
    val index: Int = -1,
    /** Índices de la cola que vienen después de la actual, en el orden real (con aleatorio). */
    val upcoming: List<Int> = emptyList(),
)

data class Progress(val posMs: Long = 0, val durMs: Long = 0)

/** Carátula grande, color de la canción y letra de lo que suena. */
data class Current(
    val songId: Long? = null,
    val cover: Bitmap? = null,
    val accent: Int = AccentColor.DEFAULT,
    val lyrics: List<LrcLine> = emptyList(),
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("musicos", Context.MODE_PRIVATE)

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()
    private var byId: Map<Long, Song> = emptyMap()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _now = MutableStateFlow(NowPlaying())
    val now: StateFlow<NowPlaying> = _now.asStateFlow()

    private val _current = MutableStateFlow(Current())
    val current: StateFlow<Current> = _current.asStateFlow()
    private var currentJob: Job? = null

    private val _style = MutableStateFlow(
        runCatching { AppStyle.valueOf(prefs.getString("style", null) ?: "") }.getOrDefault(AppStyle.CLASICO)
    )
    val style: StateFlow<AppStyle> = _style.asStateFlow()

    private var controller: MediaController? = null

    /** Posición de reproducción; solo se consulta mientras la pantalla está visible. */
    val progress: StateFlow<Progress> = flow {
        while (true) {
            controller?.let { emit(Progress(it.currentPosition, it.duration.coerceAtLeast(0))) }
            delay(250)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(500), Progress())

    private val _musicFolder = MutableStateFlow(
        (prefs.getString("music_tree", null) ?: prefs.getString("lyrics_tree", null))?.let(Uri::parse)
    )
    /** Carpeta de música elegida (canciones y .lrc); null = aún no elegida. */
    val musicFolder: StateFlow<Uri?> = _musicFolder.asStateFlow()

    fun setStyle(s: AppStyle) {
        _style.value = s
        prefs.edit().putString("style", s.name).apply()
    }

    fun setMusicFolder(uri: Uri) {
        prefs.edit().putString("music_tree", uri.toString()).remove("lyrics_tree").apply()
        _musicFolder.value = uri
        rescan()
    }

    fun songById(id: Long?): Song? = id?.let(byId::get)

    private var scanJob: Job? = null

    fun rescan() {
        scanJob?.cancel()
        _scanning.value = true
        scanJob = viewModelScope.launch {
            val ctx = getApplication<Application>()
            val list = withContext(Dispatchers.IO) { MusicScanner.scan(ctx, _musicFolder.value) }
            byId = list.associateBy { it.id }
            _songs.value = list
            _scanning.value = false
            tryRestore()
            // Ahora que conocemos los .lrc, recarga lo que suena (sin perder el color actual).
            currentJob?.cancel()
            currentJob = null
            _current.value = _current.value.copy(songId = null)
            refreshCurrent(_now.value.songId)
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
                override fun onEvents(player: Player, events: Player.Events) {
                    publish(player)
                    if (events.containsAny(
                            Player.EVENT_IS_PLAYING_CHANGED,
                            Player.EVENT_MEDIA_ITEM_TRANSITION,
                            Player.EVENT_TIMELINE_CHANGED,
                        )
                    ) saveState(player)
                }
            })
            publish(c)
            tryRestore()
        }, ContextCompat.getMainExecutor(ctx))
    }

    private fun publish(p: Player) {
        val ids = List(p.mediaItemCount) { p.getMediaItemAt(it).mediaId.toLongOrNull() ?: -1L }
        val id = p.currentMediaItem?.mediaId?.toLongOrNull()
        val upcoming = ArrayList<Int>()
        val t = p.currentTimeline
        if (!t.isEmpty) {
            var i = t.getNextWindowIndex(p.currentMediaItemIndex, Player.REPEAT_MODE_OFF, p.shuffleModeEnabled)
            while (i != C.INDEX_UNSET && upcoming.size < 500) {
                upcoming += i
                i = t.getNextWindowIndex(i, Player.REPEAT_MODE_OFF, p.shuffleModeEnabled)
            }
        }
        _now.value = NowPlaying(
            id, p.isPlaying, p.shuffleModeEnabled, p.repeatMode, ids, p.currentMediaItemIndex, upcoming,
        )
        refreshCurrent(id)
    }

    private fun refreshCurrent(id: Long?) {
        if (id == _current.value.songId && currentJob != null) return
        val song = songById(id)
        currentJob?.cancel()
        if (song == null) {
            _current.value = Current(songId = id, accent = _current.value.accent)
            currentJob = null
            return
        }
        val ctx = getApplication<Application>()
        currentJob = viewModelScope.launch {
            val c = withContext(Dispatchers.IO) {
                val cover = Thumbnails.loadLarge(ctx, song, 720)
                Current(
                    songId = song.id,
                    cover = cover,
                    accent = AccentColor.from(cover),
                    lyrics = song.lrc?.let { Lrc.load(ctx, it) }.orEmpty(),
                )
            }
            _current.value = c
        }
    }

    /** Guarda la cola y la posición para seguir donde lo dejaste al volver a abrir. */
    private fun saveState(p: Player) {
        if (p.mediaItemCount == 0) return
        val ids = (0 until p.mediaItemCount).joinToString(",") { p.getMediaItemAt(it).mediaId }
        prefs.edit()
            .putString("queue", ids)
            .putInt("queue_index", p.currentMediaItemIndex)
            .putLong("queue_pos", p.currentPosition)
            .putBoolean("shuffle", p.shuffleModeEnabled)
            .putInt("repeat", p.repeatMode)
            .apply()
    }

    private var restored = false

    /** Al abrir la app sin nada sonando, deja lista la última cola (en pausa). */
    private fun tryRestore() {
        val c = controller ?: return
        if (restored || byId.isEmpty()) return
        restored = true
        if (c.mediaItemCount > 0) return
        val ids = prefs.getString("queue", null)?.split(',')?.mapNotNull { it.toLongOrNull() }.orEmpty()
        val savedIndex = prefs.getInt("queue_index", 0)
        val savedId = ids.getOrNull(savedIndex)
        val items = ids.mapNotNull(byId::get)
        if (items.isEmpty()) return
        val index = items.indexOfFirst { it.id == savedId }.takeIf { it >= 0 } ?: 0
        val pos = if (index >= 0 && items[index].id == savedId) prefs.getLong("queue_pos", 0) else 0L
        c.setMediaItems(items.map(::toItem), index, pos)
        c.shuffleModeEnabled = prefs.getBoolean("shuffle", false)
        c.repeatMode = prefs.getInt("repeat", Player.REPEAT_MODE_OFF)
        c.prepare()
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
            if (c.playbackState == Player.STATE_ENDED) c.seekTo(0)
            c.play()
        }
    }

    fun next() { controller?.seekToNext() }

    fun previous() { controller?.seekToPrevious() }

    fun seekTo(ms: Long) { controller?.seekTo(ms.coerceAtLeast(0)) }

    fun playQueueIndex(i: Int) {
        val c = controller ?: return
        c.seekTo(i, 0L)
        c.play()
    }

    fun removeFromQueue(i: Int) { controller?.removeMediaItem(i) }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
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
        controller?.let(::saveState)
        controller?.release()
        controller = null
    }
}
