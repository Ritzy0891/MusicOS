package io.github.ritzy0891.musicos.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ritzy0891.musicos.AppStyle
import io.github.ritzy0891.musicos.MainViewModel
import io.github.ritzy0891.musicos.R
import io.github.ritzy0891.musicos.data.MusicScanner

private val Text1 = Color(0xFF111111)
private val Text2 = Color(0xFF555555)
private val Line = Color(0xFFE2E2E2)

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, onPickFolder: () -> Unit) {
    val style by vm.style.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val withLyrics = songs.count { it.lrc != null }
    val folder by vm.musicFolder.collectAsStateWithLifecycle()

    Column(
        Modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(start = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onBack) { Icon(painterResource(R.drawable.ic_back), "Volver", tint = Text1) }
            Spacer(Modifier.width(6.dp))
            Text("Ajustes", color = Text1, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section("Estilo")
            AppStyle.entries.forEach { s -> StyleOption(s, s == style) { vm.setStyle(s) } }

            Spacer(Modifier.height(12.dp))
            Section("Biblioteca")
            SettingRow(
                R.drawable.ic_folder, "Carpeta de música",
                folder?.let {
                    MusicScanner.folderLabel(it) + " · ${songs.size} canciones, $withLyrics con letra"
                } ?: "Elige la carpeta donde tienes tus canciones y sus .lrc",
                onPickFolder,
            )
            SettingRow(
                R.drawable.ic_refresh, "Volver a buscar música",
                "Por si añadiste o borraste canciones",
                vm::rescan,
            )
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(text, color = Text2, fontSize = 14.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun StyleOption(style: AppStyle, selected: Boolean, onClick: () -> Unit) {
    val (bg, line) = when (style) {
        AppStyle.CLASICO -> Color.White to Color(0xFFCFCFCF)
        AppStyle.COLOR -> Color(0xFF7A2A3D) to Color.White.copy(alpha = 0.6f)
        AppStyle.OSCURO -> Color(0xFF0E0E10) to Color(0xFF4A4A52)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(2.dp, if (selected) Text1 else Line, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Mini vista previa del estilo.
        Column(
            Modifier
                .width(64.dp).height(108.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(1.dp, Line, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf(0.8f, 0.6f, 0.7f).forEach {
                    Box(Modifier.fillMaxWidth(it).height(5.dp).clip(RoundedCornerShape(3.dp)).background(line))
                }
            }
            Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFA23B52)))
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(style.label, color = Text1, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(style.description, color = Text2, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Box(
            Modifier.size(22.dp).clip(CircleShape).border(2.dp, Text1, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(12.dp).clip(CircleShape).background(Text1))
        }
    }
}

@Composable
private fun SettingRow(icon: Int, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), tint = Text1)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = Text1, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = Text2, fontSize = 14.sp)
        }
    }
}
