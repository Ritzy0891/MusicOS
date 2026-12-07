package io.github.ritzy0891.musicos

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import io.github.ritzy0891.musicos.ui.LibraryScreen
import io.github.ritzy0891.musicos.ui.MusicTheme
import io.github.ritzy0891.musicos.ui.PermissionScreen

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by viewModels()

    private val audioPermission =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasAudio() =
        ContextCompat.checkSelfPermission(this, audioPermission) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vm.connect()
        if (hasAudio() && savedInstanceState == null) vm.rescan()

        setContent {
            MusicTheme {
                var granted by remember { mutableStateOf(hasAudio()) }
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
                        contentResolver.takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                        vm.setLyricsFolder(uri)
                    }
                }
                if (granted) {
                    LibraryScreen(vm, onPickLyricsFolder = { pickFolder.launch(null) })
                } else {
                    PermissionScreen {
                        val perms = buildList {
                            add(audioPermission)
                            if (Build.VERSION.SDK_INT >= 33) add(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        askPermissions.launch(perms.toTypedArray())
                    }
                }
            }
        }
    }
}
