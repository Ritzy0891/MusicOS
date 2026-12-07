package io.github.ritzy0891.musicos.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import io.github.ritzy0891.musicos.AppStyle
import io.github.ritzy0891.musicos.MainViewModel
import io.github.ritzy0891.musicos.R
import io.github.ritzy0891.musicos.data.Lrc
import io.github.ritzy0891.musicos.data.LrcLine
import io.github.ritzy0891.musicos.data.Song

private val Ink = Color(0xFF0E0E10)

@Composable
fun NowPlayingScreen(vm: MainViewModel, style: AppStyle, accent: Color, startOnQueue: Boolean, onClose: () -> Unit) {
    val now by vm.now.collectAsStateWithLifecycle()
    val current by vm.current.collectAsStateWithLifecycle()
    val song = vm.songById(now.songId)
    var showQueue by rememberSaveable { mutableStateOf(startOnQueue) }

    if (song == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val background = if (style == AppStyle.OSCURO) {
        Brush.verticalGradient(0f to accent, 0.62f to Ink)
    } else {
        Brush.verticalGradient(listOf(accent, accent))
    }
    val lyrics = if (current.songId == song.id) current.lyrics else emptyList()
    val cover = if (current.songId == song.id) current.cover else null
    val big = style != AppStyle.CLASICO && !showQueue

    Column(
        Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Barra de arriba: cerrar y Letra / Cola.
        Row(
            Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClose) {
                Icon(painterResource(R.drawable.ic_expand), "Cerrar", Modifier.size(28.dp), tint = Color.White)
            }
            Spacer(Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(20.dp)).background(Color.Black.copy(alpha = 0.18f)).padding(3.dp)
            ) {
                Segment("Letra", !showQueue, accent) { showQueue = false }
                Segment("Cola", showQueue, accent) { showQueue = true }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.width(48.dp))
        }

        if (big) {
            Column(Modifier.padding(horizontal = 24.dp).padding(top = 4.dp)) {
                BigCover(cover, song, Modifier.fillMaxWidth().heightIn(max = 300.dp).aspectRatio(342f / 300f, matchHeightConstraintsFirst = true))
                Spacer(Modifier.height(18.dp))
                Text(song.title, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(song.artist, color = Color.White.copy(alpha = 0.85f), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Row(
                Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.shadow(10.dp, RoundedCornerShape(10.dp))) { Cover(song, 64.dp, RoundedCornerShape(10.dp)) }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(song.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                showQueue -> QueueList(vm, now.queue, now.upcoming)
                lyrics.isNotEmpty() -> {
                    val card = style == AppStyle.OSCURO
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(
                                start = if (card) 24.dp else 0.dp, end = if (card) 24.dp else 0.dp,
                                top = if (big) 14.dp else 10.dp,
                            )
                            .clip(RoundedCornerShape(if (card) 16.dp else 0.dp))
                            .background(if (card) Color.White.copy(alpha = 0.08f) else Color.Transparent)
                    ) {
                        LyricsView(
                            lyrics, vm,
                            fontSize = if (big) 22.sp else 27.sp,
                            future = if (card) Color.White.copy(alpha = 0.38f) else Color.Black.copy(alpha = 0.75f),
                            horizontal = if (card) 16.dp else 24.dp,
                            onSeek = vm::seekTo,
                        )
                    }
                }
                !big -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    BigCover(cover, song, Modifier.fillMaxWidth().aspectRatio(1f, matchHeightConstraintsFirst = true))
                }
                else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (song.lrc == null) "Sin letra" else "",
                        color = Color.White.copy(alpha = 0.55f), fontSize = 15.sp,
                    )
                }
            }
        }

        Controls(vm, now.isPlaying, now.shuffle, now.repeatMode, accent, style)
    }
}

@Composable
private fun Segment(text: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) accent else Color.White,
        )
    }
}

@Composable
private fun BigCover(cover: android.graphics.Bitmap?, song: Song, modifier: Modifier) {
    val shape = RoundedCornerShape(16.dp)
    BoxWithConstraints(modifier.shadow(16.dp, shape).clip(shape)) {
        val iconSize = this.maxWidth / 3
        Crossfade(cover, animationSpec = tween(500), label = "cover") { bmp ->
        if (bmp != null) {
            val img = remember(bmp) { bmp.asImageBitmap() }
            Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_note), null, Modifier.size(iconSize), tint = Color.White.copy(alpha = 0.8f))
            }
        }
        }
    }
}

/** Letra sincronizada: cantado blanco tenue, actual blanco, lo que viene oscuro. Tocar una línea = ir ahí. */
@Composable
private fun LyricsView(
    lines: List<LrcLine>,
    vm: MainViewModel,
    fontSize: TextUnit,
    future: Color,
    horizontal: Dp,
    onSeek: (Long) -> Unit,
) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val current = Lrc.indexAt(lines, progress.posMs + 150)
    val state = rememberLazyListState()
    val offsetPx = with(LocalDensity.current) { 90.dp.roundToPx() }
    LaunchedEffect(current, lines) {
        if (current >= 0) state.animateScrollToItem(current, -offsetPx)
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(start = horizontal, end = horizontal, top = 12.dp, bottom = 200.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        itemsIndexed(lines) { i, line ->
            val color = when {
                i < current -> Color.White.copy(alpha = 0.55f)
                i == current -> Color.White
                else -> future
            }
            Text(
                line.text.ifEmpty { "♪" },
                color = color,
                fontSize = fontSize,
                lineHeight = fontSize * 1.22f,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.fillMaxWidth().clickable { onSeek(line.timeMs) },
            )
        }
    }
}

@Composable
private fun QueueList(vm: MainViewModel, queue: List<Long>, upcoming: List<Int>) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Text(
                if (upcoming.isEmpty()) "No hay más canciones en la cola" else "A continuación",
                Modifier.padding(start = 24.dp, top = 10.dp, bottom = 8.dp),
                color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp, fontWeight = FontWeight.Bold,
            )
        }
        itemsIndexed(upcoming, key = { _, idx -> "$idx-${queue.getOrNull(idx)}" }) { _, idx ->
            val s = vm.songById(queue.getOrNull(idx)) ?: return@itemsIndexed
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clickable { vm.playQueueIndex(idx) }
                    .padding(start = 24.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Cover(s, 48.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(s.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.artist, color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton({ vm.removeFromQueue(idx) }) {
                    Icon(painterResource(R.drawable.ic_close), "Quitar de la cola", Modifier.size(20.dp), tint = Color.White.copy(alpha = 0.8f))
                }
            }
        }
    }
}

@Composable
private fun Controls(
    vm: MainViewModel,
    isPlaying: Boolean,
    shuffle: Boolean,
    repeatMode: Int,
    accent: Color,
    style: AppStyle,
) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val posMs = progress.posMs
    val durMs = progress.durMs
    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 20.dp)) {
        SeekBar(posMs, durMs, Color.White, vm::seekTo)
        Row(Modifier.fillMaxWidth()) {
            Text(formatTime(posMs), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
            Spacer(Modifier.weight(1f))
            Text(formatTime(durMs), color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(vm::toggleShuffle) {
                Icon(
                    painterResource(R.drawable.ic_shuffle), "Aleatorio", Modifier.size(24.dp),
                    tint = Color.White.copy(alpha = if (shuffle) 1f else 0.5f),
                )
            }
            IconButton(vm::previous, Modifier.size(56.dp)) {
                Icon(painterResource(R.drawable.ic_prev), "Anterior", Modifier.size(34.dp), tint = Color.White)
            }
            val playSize = if (style == AppStyle.CLASICO) 76.dp else 72.dp
            Box(
                Modifier.size(playSize).clip(CircleShape).background(Color.White).clickable(onClick = vm::togglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                    if (isPlaying) "Pausa" else "Reproducir",
                    Modifier.size(34.dp), tint = accent,
                )
            }
            IconButton(vm::next, Modifier.size(56.dp)) {
                Icon(painterResource(R.drawable.ic_next), "Siguiente", Modifier.size(34.dp), tint = Color.White)
            }
            IconButton(vm::cycleRepeat) {
                Icon(
                    painterResource(if (repeatMode == Player.REPEAT_MODE_ONE) R.drawable.ic_repeat_one else R.drawable.ic_repeat),
                    "Repetir", Modifier.size(24.dp),
                    tint = Color.White.copy(alpha = if (repeatMode == Player.REPEAT_MODE_OFF) 0.5f else 1f),
                )
            }
        }
    }
}
