# MusicOS

Reproductor de música local para Android, ligero y minimalista. Es la app
compañera de [Opensourcemusic](https://github.com/Ritzy0891/Opensourcemusic),
el reproductor para PC.

Hecho con Kotlin, Jetpack Compose y Media3 (ExoPlayer). Sin anuncios, sin
cuentas y sin internet: solo lee la música que ya tienes en el teléfono.

## Qué hace (versión 0.1)

- Lee solo la carpeta de música que elijas y muestra Canciones y Artistas, con buscador.
- Reproduce con notificación de medios, controles en la pantalla de bloqueo y
  pausa al desconectar los audífonos.
- Menú ⋮ en cada canción: «Reproducir siguiente» y «Añadir a la cola».
- Letras `.lrc` sincronizadas de la misma carpeta (mismo nombre que la canción).
- Tres estilos en Ajustes: Clásico, Color y Oscuro, con el color de la carátula.

Próximamente: Reproduciendo ahora a pantalla completa, letras sincronizadas,
karaoke, temas (Orquídea, Rosa, Lavanda…) y «Color de la canción».

## Instalar

Cada cambio genera un APK en GitHub Actions: pestaña **Actions** → la ejecución
más reciente → sección **Artifacts** → `MusicOS-apk`. Descomprime el zip
y abre `MusicOS.apk` en el teléfono.

## Compilar

```sh
./gradlew assembleRelease
```

## Licencia

GPL-3.0, igual que la versión de PC.
