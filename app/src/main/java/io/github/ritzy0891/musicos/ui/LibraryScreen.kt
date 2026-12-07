package io.github.ritzy0891.musicos.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ritzy0891.musicos.MainViewModel
import io.github.ritzy0891.musicos.R
import io.github.ritzy0891.musicos.data.Song
import io.github.ritzy0891.musicos.data.Thumbnails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Normalizer

private fun fold(s: String) =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(vm: MainViewModel, onPickLyricsFolder: () -> Unit) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    val filtered = remember(songs, query) {
        val q = fold(query.trim())
        if (q.isEmpty()) songs
        else songs.filter { fold(it.title).contains(q) || fold(it.artist).contains(q) || fold(it.album).contains(q) }
    }
    val current = remember(songs, now.songId) { songs.firstOrNull { it.id == now.songId } }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchField(query, { query = it }, Modifier.weight(1f))
            LibraryMenu(onPickLyricsFolder, vm::rescan)
        }
        PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Canciones") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Artistas") })
        }
        Box(Modifier.weight(1f)) {
            when {
                songs.isEmpty() && scanning -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                songs.isEmpty() -> Text(
                    "No encontré música en este teléfono.",
                    Modifier.align(Alignment.Center).padding(32.dp),
                )
                tab == 0 -> SongList(filtered, now.songId, vm)
                else -> ArtistList(filtered) { artist -> query = artist; tab = 0 }
            }
        }
        if (current != null) MiniPlayer(current, now.isPlaying, vm::togglePlay, vm::next)
        else Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier) {
    TextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier,
        singleLine = true,
        placeholder = { Text("Buscar canciones o artistas") },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), null) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton({ onChange("") }) {
                Icon(painterResource(R.drawable.ic_close), "Borrar")
            }
        },
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedIndicatorColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    )
}

@Composable
private fun LibraryMenu(onPickLyricsFolder: () -> Unit, onRescan: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(painterResource(R.drawable.ic_more), "Menú") }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem({ Text("Volver a buscar música") }, { open = false; onRescan() })
            DropdownMenuItem({ Text("Elegir carpeta con letras (.lrc)") }, { open = false; onPickLyricsFolder() })
        }
    }
}

@Composable
private fun SongList(songs: List<Song>, playingId: Long?, vm: MainViewModel) {
    if (songs.isEmpty()) {
        Text("Sin resultados", Modifier.padding(24.dp))
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            val withLyrics = songs.count { it.lrc != null }
            Text(
                buildString {
                    append(songs.size).append(if (songs.size == 1) " canción" else " canciones")
                    if (withLyrics > 0) append(" · ").append(withLyrics).append(" con letra")
                },
                Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
            SongRow(
                song = s,
                playing = s.id == playingId,
                onClick = { vm.play(songs, i) },
                onPlayNext = { vm.playNext(s) },
                onEnqueue = { vm.enqueue(s) },
            )
        }
    }
}

@Composable
private fun SongRow(
    song: Song,
    playing: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onEnqueue: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(start = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(song, 56.dp)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                song.title,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (playing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                song.artist,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_more), "Más opciones") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem({ Text("Reproducir siguiente") }, { menu = false; onPlayNext() })
                DropdownMenuItem({ Text("Añadir a la cola") }, { menu = false; onEnqueue() })
            }
        }
    }
}

/** Carátula redondeada; si no hay, una nota musical sobre el color del tema. */
@Composable
fun Cover(song: Song, size: Dp) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bmp by produceState(Thumbnails.cached(song.id), song.id) {
        if (value == null && !Thumbnails.isKnown(song.id)) {
            value = withContext(Dispatchers.IO) { Thumbnails.load(ctx, song, px) }
        }
    }
    val shape = RoundedCornerShape(size / 5)
    val image = bmp
    if (image != null) {
        Image(
            image.asImageBitmap(), null,
            Modifier.size(size).clip(shape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            Modifier.size(size).clip(shape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_note), null,
                Modifier.size(size / 2),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun ArtistList(songs: List<Song>, onArtist: (String) -> Unit) {
    val artists = remember(songs) {
        songs.groupBy { it.artist }.toList().sortedBy { fold(it.first) }
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(artists, key = { it.first }) { (name, list) ->
            Row(
                Modifier.fillMaxWidth().clickable { onArtist(name) }.padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Cover(list.first(), 56.dp)
                Column(Modifier.padding(start = 14.dp)) {
                    Text(name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${list.size} " + if (list.size == 1) "canción" else "canciones",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPlayer(song: Song, isPlaying: Boolean, onToggle: () -> Unit, onNext: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Cover(song, 48.dp)
            Column(Modifier.weight(1f)) {
                Text(song.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    song.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledIconButton(onToggle, Modifier.size(48.dp), shape = CircleShape) {
                Icon(
                    painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    if (isPlaying) "Pausar" else "Reproducir",
                )
            }
            IconButton(onNext) { Icon(painterResource(R.drawable.ic_next), "Siguiente") }
        }
    }
}

@Composable
fun PermissionScreen(onAsk: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painterResource(R.drawable.ic_note), null,
            Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(16.dp))
        Text("MusicOS necesita permiso para leer la música de tu teléfono.")
        Spacer(Modifier.height(24.dp))
        Button(onAsk) { Text("Permitir acceso a la música") }
        Spacer(Modifier.width(1.dp))
    }
}
