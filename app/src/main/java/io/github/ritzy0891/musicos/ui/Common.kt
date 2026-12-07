package io.github.ritzy0891.musicos.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.ritzy0891.musicos.R
import io.github.ritzy0891.musicos.data.Song
import io.github.ritzy0891.musicos.data.Thumbnails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Pocas lecturas de carátulas a la vez, para no trabar el scroll. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private val coverDispatcher = Dispatchers.IO.limitedParallelism(3)

fun formatTime(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return "%d:%02d".format(s / 60, s % 60)
}

/** Carátula pequeña; si no hay, una nota musical sobre un color suave. */
@Composable
fun Cover(song: Song, size: Dp, shape: Shape = RoundedCornerShape(8.dp)) {
    val ctx = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }.coerceAtLeast(96)
    // Ojo: Compose reutiliza esta misma caja para otra canción (lista que se
    // recicla, mini reproductor al cambiar de canción). Por eso el estado va
    // atado al id: así nunca se queda mostrando la carátula anterior.
    val songId = song.id
    val bmp by produceState(Thumbnails.cached(songId) to songId, songId) {
        val cached = Thumbnails.cached(songId)
        value = cached to songId
        if (cached == null && !Thumbnails.isKnown(songId)) {
            value = withContext(coverDispatcher) { Thumbnails.load(ctx, song, px) } to songId
        }
    }
    val image = bmp.first.takeIf { bmp.second == songId } ?: Thumbnails.cached(songId)
    if (image != null) {
        Image(
            image.asImageBitmap(), null,
            Modifier.size(size).clip(shape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            Modifier.size(size).clip(shape).background(Color(0xFFD9C7CF)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_note), null,
                Modifier.size(size / 2),
                tint = Color(0xFF6E4A5A),
            )
        }
    }
}

/** Barra de progreso gruesa con bolita; se puede tocar o arrastrar. */
@Composable
fun SeekBar(
    posMs: Long,
    durMs: Long,
    color: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val fraction = dragFraction ?: if (durMs > 0) (posMs.toFloat() / durMs).coerceIn(0f, 1f) else 0f
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(durMs) {
                detectTapGestures { o ->
                    if (durMs > 0) onSeek((o.x / size.width * durMs).toLong())
                }
            }
            .pointerInput(durMs) {
                detectHorizontalDragGestures(
                    onDragStart = { o -> dragFraction = (o.x / size.width).coerceIn(0f, 1f) },
                    onDragEnd = {
                        dragFraction?.let { if (durMs > 0) onSeek((it * durMs).toLong()) }
                        dragFraction = null
                    },
                    onDragCancel = { dragFraction = null },
                ) { change, _ ->
                    dragFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val w = maxWidth
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = 0.3f)))
        Box(Modifier.fillMaxWidth(fraction).height(4.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Box(
            Modifier
                .offset(x = w * fraction - 7.dp)
                .size(14.dp)
                .clip(CircleShape)
                .background(color)
        )
        Box(Modifier.fillMaxHeight())
    }
}
