package io.github.ritzy0891.musicos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ritzy0891.musicos.AppStyle
import io.github.ritzy0891.musicos.MainViewModel
import io.github.ritzy0891.musicos.R
import io.github.ritzy0891.musicos.data.Song
import java.text.Normalizer

private fun fold(s: String) =
    Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

@Composable
fun LibraryScreen(
    vm: MainViewModel,
    look: Look,
    tab: Int,
    onTab: (Int) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickFolder: () -> Unit,
) {
    val songs by vm.songs.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val folder by vm.musicFolder.collectAsStateWithLifecycle()

    // Texto de búsqueda sin acentos, calculado una sola vez por canción.
    val keys = remember(songs) { songs.map { fold(it.title + "\n" + it.artist + "\n" + it.album) } }
    val filtered = remember(songs, keys, query) {
        val q = fold(query.trim())
        if (q.isEmpty()) songs
        else songs.filterIndexed { i, _ -> keys[i].contains(q) }
    }
    val current = vm.songById(now.songId)
    val dark = look.style == AppStyle.OSCURO
    val bottomSpace = (if (current != null) 92.dp else 8.dp) + (if (dark) 72.dp else 0.dp)

    Box(Modifier.fillMaxSize().background(look.bg)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 8.dp)) {
                if (!dark) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Pill("Canciones", tab == 0, look) { onTab(0) }
                        Spacer(Modifier.width(4.dp))
                        Pill("Artistas", tab == 1, look) { onTab(1) }
                        Spacer(Modifier.weight(1f))
                        LibraryMenu(look, onOpenSettings, vm::rescan)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SearchPill(
                        query, onQuery, look,
                        if (tab == 1) "Buscar artista" else "Buscar canción o artista",
                        Modifier.weight(1f).padding(end = if (dark) 0.dp else 8.dp),
                    )
                    if (dark) LibraryMenu(look, onOpenSettings, vm::rescan)
                }
            }
            Box(Modifier.weight(1f)) {
                when {
                    folder == null -> FolderPrompt(look, onPickFolder)
                    songs.isEmpty() && scanning ->
                        CircularProgressIndicator(Modifier.align(Alignment.Center), color = look.text)
                    songs.isEmpty() -> Column(
                        Modifier.align(Alignment.Center).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("No encontré canciones en esa carpeta.", color = look.text)
                        Spacer(Modifier.height(16.dp))
                        Button(onPickFolder) { Text("Elegir otra carpeta") }
                    }
                    filtered.isEmpty() -> Text("Sin resultados", Modifier.padding(24.dp), color = look.subtext)
                    tab == 0 -> SongList(filtered, now.songId, look, vm, bottomSpace)
                    else -> ArtistList(filtered, look, bottomSpace) { artist -> onQuery(artist); onTab(0) }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            if (current != null) {
                MiniPlayer(current, now.isPlaying, look, vm, onOpenPlayer)
            }
            if (dark) BottomNav(tab, look, onTab, onOpenQueue)
            else Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun FolderPrompt(look: Look, onPickFolder: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(R.drawable.ic_folder), null, Modifier.size(56.dp), tint = look.subtext)
        Spacer(Modifier.height(16.dp))
        Text(
            "Elige la carpeta donde tienes tu música y sus letras (.lrc). Solo se leerá esa carpeta.",
            color = look.text, fontSize = 16.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Button(onPickFolder) { Text("Elegir carpeta de música") }
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, look: Look, onClick: () -> Unit) {
    Box(
        Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) look.pillSelectedBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) look.pillSelectedText else look.pillText,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SearchPill(value: String, onChange: (String) -> Unit, look: Look, hint: String, modifier: Modifier) {
    Row(
        modifier
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(look.searchBg)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp), tint = look.searchText)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(hint, color = look.searchText, fontSize = 16.sp, maxLines = 1)
            BasicTextField(
                value, onChange,
                singleLine = true,
                textStyle = TextStyle(color = look.text, fontSize = 16.sp),
                cursorBrush = SolidColor(look.text),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) IconButton({ onChange("") }) {
            Icon(painterResource(R.drawable.ic_close), "Borrar", tint = look.searchText)
        }
    }
}

@Composable
private fun LibraryMenu(look: Look, onOpenSettings: () -> Unit, onRescan: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton({ open = true }) { Icon(painterResource(R.drawable.ic_more), "Menú", tint = look.text) }
        DropdownMenu(open, { open = false }) {
            DropdownMenuItem({ Text("Ajustes") }, { open = false; onOpenSettings() })
            DropdownMenuItem({ Text("Volver a buscar música") }, { open = false; onRescan() })
        }
    }
}

@Composable
private fun SongList(songs: List<Song>, playingId: Long?, look: Look, vm: MainViewModel, bottom: androidx.compose.ui.unit.Dp) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottom)) {
        itemsIndexed(songs, key = { _, s -> s.id }) { i, s ->
            SongRow(
                song = s, look = look,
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
    look: Look,
    playing: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onEnqueue: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .height(68.dp)
            .background(if (playing) look.rowPlaying else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Cover(song, 52.dp)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(
                song.title, color = look.text, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                song.artist, color = look.subtext, fontSize = 14.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (song.durationMs > 0) Text(formatTime(song.durationMs), color = look.subtext, fontSize = 13.sp)
        Box {
            IconButton({ menu = true }) {
                Icon(painterResource(R.drawable.ic_more), "Más opciones", Modifier.size(20.dp), tint = look.subtext)
            }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(
                    { Text("Reproducir siguiente") }, { menu = false; onPlayNext() },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_play_next), null) },
                )
                DropdownMenuItem(
                    { Text("Añadir a la cola") }, { menu = false; onEnqueue() },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_add_queue), null) },
                )
            }
        }
    }
}

@Composable
private fun ArtistList(songs: List<Song>, look: Look, bottom: androidx.compose.ui.unit.Dp, onArtist: (String) -> Unit) {
    val artists = remember(songs) {
        songs.groupBy { it.artist }.toList().sortedBy { fold(it.first) }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 4.dp, bottom = bottom)) {
        items(artists, key = { it.first }) { (name, list) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clickable { onArtist(name) }
                    .padding(start = 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Cover(list.first(), 56.dp, CircleShape)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(
                        name, color = look.text, fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${list.size} " + if (list.size == 1) "canción" else "canciones",
                        color = look.subtext, fontSize = 14.sp,
                    )
                }
                Icon(painterResource(R.drawable.ic_chevron), null, tint = look.subtext)
            }
        }
    }
}

@Composable
private fun MiniPlayer(song: Song, isPlaying: Boolean, look: Look, vm: MainViewModel, onOpen: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .fillMaxWidth()
            .height(if (look.style == AppStyle.CLASICO) 72.dp else 68.dp)
            .shadow(10.dp, shape)
            .clip(shape)
            .background(look.miniBg)
            .clickable(onClick = onOpen),
    ) {
        if (look.style == AppStyle.CLASICO) {
            val p by vm.progress.collectAsStateWithLifecycle()
            val f = if (p.durMs > 0) (p.posMs.toFloat() / p.durMs).coerceIn(0f, 1f) else 0f
            Box(Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.25f)))
            Box(Modifier.fillMaxWidth(f).height(3.dp).background(Color.White))
        }
        Row(
            Modifier.fillMaxSize().padding(start = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Cover(song, 48.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    song.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    song.artist, color = Color.White.copy(alpha = 0.82f), fontSize = 13.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(vm::togglePlay, Modifier.size(48.dp)) {
                Icon(
                    painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    if (isPlaying) "Pausa" else "Reproducir",
                    Modifier.size(28.dp), tint = Color.White,
                )
            }
            if (look.style == AppStyle.CLASICO) IconButton(vm::next, Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_next), "Siguiente", Modifier.size(26.dp), tint = Color.White)
            }
        }
    }
}

@Composable
private fun BottomNav(tab: Int, look: Look, onTab: (Int) -> Unit, onOpenQueue: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(look.navBg)
            .navigationBarsPadding()
            .height(72.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavItem("Canciones", R.drawable.ic_note, tab == 0, look) { onTab(0) }
        NavItem("Artistas", R.drawable.ic_person, tab == 1, look) { onTab(1) }
        NavItem("Cola", R.drawable.ic_queue, false, look, onOpenQueue)
    }
}

@Composable
private fun NavItem(label: String, icon: Int, selected: Boolean, look: Look, onClick: () -> Unit) {
    Column(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .height(30.dp).width(60.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(if (selected) look.pillSelectedBg else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), null, Modifier.size(22.dp), tint = if (selected) Color.White else look.pillText)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else look.pillText,
        )
    }
}

@Composable
fun PermissionScreen(onAsk: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.White).padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(painterResource(R.drawable.ic_note), null, Modifier.size(64.dp), tint = Orquidea)
        Spacer(Modifier.height(16.dp))
        Text("MusicOS necesita permiso para leer la música de tu teléfono.", color = Color(0xFF111111))
        Spacer(Modifier.height(24.dp))
        Button(onAsk) { Text("Permitir acceso a la música") }
    }
}
