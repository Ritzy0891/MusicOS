package io.github.ritzy0891.musicos

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ritzy0891.musicos.ui.LibraryScreen
import io.github.ritzy0891.musicos.ui.MusicTheme
import io.github.ritzy0891.musicos.ui.NowPlayingScreen
import io.github.ritzy0891.musicos.ui.PermissionScreen
import io.github.ritzy0891.musicos.ui.SettingsScreen
import io.github.ritzy0891.musicos.ui.lookFor

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val audioPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasAudio() =
        ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED

    private var lastDarkBars: Boolean? = null

    /** Iconos de la barra de estado claros u oscuros según el fondo. */
    private fun setBars(darkBackground: Boolean) {
        if (lastDarkBars == darkBackground) return
        lastDarkBars = darkBackground
        val bar = if (darkBackground) SystemBarStyle.dark(AColor.TRANSPARENT)
        else SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        setBars(false)
        super.onCreate(savedInstanceState)
        vm.connect()
        if (hasAudio() && savedInstanceState == null) vm.rescan()

        setContent {
            val style by vm.style.collectAsStateWithLifecycle()
            val current by vm.current.collectAsStateWithLifecycle()
            // El color cambia poco a poco entre canciones (como un fundido).
            val accent by animateColorAsState(
                Color(current.accent), tween(durationMillis = 1200, easing = FastOutSlowInEasing), label = "accent",
            )
            val look = lookFor(style, accent)
            var granted by remember { mutableStateOf(hasAudio()) }
            var screen by rememberSaveable { mutableStateOf("library") }
            var queueFirst by rememberSaveable { mutableStateOf(false) }
            var tab by rememberSaveable { mutableIntStateOf(0) }
            var query by rememberSaveable { mutableStateOf("") }

            val askPermissions = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                granted = hasAudio()
                if (granted) vm.rescan()
            }
            val pickFolder = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocumentTree()
            ) { uri ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    vm.setMusicFolder(uri)
                }
            }

            val barsDark = when {
                !granted -> false
                screen == "player" -> true
                screen == "settings" -> false
                else -> look.darkBg
            }
            LaunchedEffect(barsDark) { setBars(barsDark) }

            MusicTheme(dark = style == AppStyle.OSCURO) {
                if (!granted) {
                    PermissionScreen {
                        val perms = buildList {
                            add(audioPermission)
                            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        askPermissions.launch(perms.toTypedArray())
                    }
                    return@MusicTheme
                }
                Box(Modifier.fillMaxSize()) {
                    if (screen == "settings") {
                        BackHandler { screen = "library" }
                        SettingsScreen(vm, onBack = { screen = "library" }, onPickFolder = { pickFolder.launch(null) })
                    } else {
                        LibraryScreen(
                            vm, look, tab, { tab = it }, query, { query = it },
                            onOpenPlayer = { queueFirst = false; screen = "player" },
                            onOpenQueue = { queueFirst = true; screen = "player" },
                            onOpenSettings = { screen = "settings" },
                            onPickFolder = { pickFolder.launch(null) },
                        )
                    }
                    AnimatedVisibility(
                        visible = screen == "player",
                        enter = slideInVertically { it },
                        exit = slideOutVertically { it },
                    ) {
                        BackHandler { screen = "library" }
                        NowPlayingScreen(vm, style, accent, queueFirst) { screen = "library" }
                    }
                }
            }
        }
    }
}
