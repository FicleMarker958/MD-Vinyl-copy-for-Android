package com.example.minimalvinyl

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val exoPlayer = ExoPlayer.Builder(this).build()

        setContent {
            MaterialTheme {
                VinylApp(player = exoPlayer)
            }
        }
    }
}

private data class Track(
    val uri: Uri,
    val title: String,
    val artist: String
)

@Composable
private fun VinylApp(player: ExoPlayer) {
    val context = LocalContext.current
    val tracks = remember { mutableStateListOf<Track>() }
    var currentIndex by remember { mutableStateOf(-1) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentPosition by remember { mutableLongStateOf(0L) }
    var duration by remember { mutableLongStateOf(0L) }
    var trackTitle by remember { mutableStateOf("Выбери свою музыку") }
    var trackArtist by remember { mutableStateOf("Локальная фонотека") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        uris.forEach { uri ->
            try {
                // Keep access to files selected by the user after the app is restarted.
                // Some document providers may not support persistable permissions.
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val name = queryDisplayName(context, uri)
                tracks.add(
                    Track(
                        uri = uri,
                        title = name.substringBeforeLast('.', name),
                        artist = "Локальный файл"
                    )
                )
            } catch (_: Exception) {
                // Ignore files that the document provider does not make available.
            }
        }

        if (currentIndex == -1 && tracks.isNotEmpty()) {
            currentIndex = 0
            trackTitle = tracks[0].title
            trackArtist = tracks[0].artist
            playTrack(player, tracks[0])
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                currentPosition = 0L
                duration = player.duration.coerceAtLeast(0L)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player) {
        while (true) {
            currentPosition = player.currentPosition.coerceAtLeast(0L)
            duration = player.duration.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            delay(200)
        }
    }

    fun selectTrack(index: Int) {
        if (tracks.isEmpty()) return
        val safeIndex = index.coerceIn(0, tracks.lastIndex)
        currentIndex = safeIndex
        trackTitle = tracks[safeIndex].title
        trackArtist = tracks[safeIndex].artist
        playTrack(player, tracks[safeIndex])
    }

    val progress = if (duration > 0L) {
        (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF202024),
                        Color(0xFF77777A),
                        Color(0xFFB9B9BA),
                        Color(0xFF77777A)
                    )
                )
            )
            .padding(horizontal = 26.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(34.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MINIMAL VINYL",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    letterSpacing = 2.5.sp,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = { filePicker.launch(arrayOf("audio/*")) }) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Добавить музыку",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            VinylDeck(
                progress = progress,
                isPlaying = isPlaying,
                onSeek = { newProgress ->
                    if (duration > 0L) {
                        player.seekTo((duration * newProgress).toLong())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = trackTitle,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = trackArtist,
                    color = Color.White.copy(alpha = 0.68f),
                    fontSize = 14.sp
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(formatTime(currentPosition), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                    Text(formatTime(duration), color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .height(2.dp)
                            .background(Color.White, CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (player.isPlaying) {
                            player.pause()
                        } else if (player.currentMediaItem != null) {
                            player.play()
                        } else if (tracks.isNotEmpty()) {
                            selectTrack(if (currentIndex >= 0) currentIndex else 0)
                        }
                    },
                    modifier = Modifier
                        .size(52.dp)
                        .background(Color(0xFF29292D), CircleShape)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Пауза" else "Играть",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (tracks.isNotEmpty()) {
                                selectTrack((currentIndex - 1).mod(tracks.size))
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFF29292D), CircleShape)
                    ) {
                        Icon(Icons.Default.SkipPrevious, "Предыдущий трек", tint = Color.White)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    IconButton(
                        onClick = {
                            if (tracks.isNotEmpty()) {
                                selectTrack((currentIndex + 1).mod(tracks.size))
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(Color(0xFF29292D), CircleShape)
                    ) {
                        Icon(Icons.Default.SkipNext, "Следующий трек", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))
        }
    }
}

@Composable
private fun VinylDeck(
    progress: Float,
    isPlaying: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var rotationDegrees by remember { mutableStateOf(0f) }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            rotationDegrees = (rotationDegrees + 1.2f) % 360f
            delay(16)
        }
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { point ->
                    val center = Offset(size.width * 0.39f, size.height * 0.48f)
                    val radius = min(size.width * 0.43f, size.height * 0.39f)
                    val distance = (point - center).getDistance()
                    if (distance <= radius && distance >= radius * 0.25f) {
                        val newProgress = ((radius * 0.88f - distance) / (radius * 0.88f - radius * 0.30f))
                            .coerceIn(0f, 1f)
                        onSeek(newProgress)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    val center = Offset(size.width * 0.39f, size.height * 0.48f)
                    val radius = min(size.width * 0.43f, size.height * 0.39f)
                    val distance = (change.position - center).getDistance()
                    if (distance <= radius && distance >= radius * 0.25f) {
                        val newProgress = ((radius * 0.88f - distance) / (radius * 0.88f - radius * 0.30f))
                            .coerceIn(0f, 1f)
                        onSeek(newProgress)
                    }
                    change.consume()
                }
            }
    ) {
        val center = Offset(size.width * 0.39f, size.height * 0.48f)
        val radius = min(size.width * 0.43f, size.height * 0.39f)

        // Soft shadow under the record.
        drawCircle(
            color = Color.Black.copy(alpha = 0.25f),
            radius = radius * 1.02f,
            center = center + Offset(0f, 7f)
        )

        // The record, grooves and center label rotate together.
        rotate(rotationDegrees, pivot = center) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF303034),
                        Color(0xFF101012),
                        Color(0xFF050506),
                        Color(0xFF242428)
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Fine concentric grooves.
            for (index in 1..34) {
                val grooveRadius = radius * (0.43f + index * 0.015f)
                drawCircle(
                    color = if (index % 3 == 0) {
                        Color.White.copy(alpha = 0.105f)
                    } else {
                        Color.White.copy(alpha = 0.045f)
                    },
                    radius = grooveRadius,
                    center = center,
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            // Center label.
            drawCircle(
                color = Color(0xFF242328),
                radius = radius * 0.34f,
                center = center
            )
            drawCircle(
                color = Color(0xFF5B585D).copy(alpha = 0.6f),
                radius = radius * 0.34f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFB5B0B1),
                radius = radius * 0.012f,
                center = center
            )
        }

        // Tonearm pivot and stylus position.
        val angle = -35.0 * PI / 180.0
        val innerRadius = radius * (0.88f - progress * 0.58f)
        val stylus = Offset(
            x = center.x + cos(angle).toFloat() * innerRadius,
            y = center.y + sin(angle).toFloat() * innerRadius
        )
        val pivot = Offset(size.width * 0.88f, size.height * 0.13f)

        // Tonearm shadow and shaft.
        drawLine(
            color = Color.Black.copy(alpha = 0.24f),
            start = pivot + Offset(3f, 4f),
            end = stylus + Offset(3f, 4f),
            strokeWidth = 9.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFBFC0C2),
            start = pivot,
            end = stylus,
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFE7E7E8),
            start = pivot,
            end = stylus,
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Headshell.
        drawLine(
            color = Color(0xFF242428),
            start = stylus,
            end = stylus + Offset(13.dp.toPx(), 10.dp.toPx()),
            strokeWidth = 13.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF1B1B1E),
            radius = 11.dp.toPx(),
            center = pivot
        )
        drawCircle(
            color = Color(0xFF5C5D60),
            radius = 6.dp.toPx(),
            center = pivot
        )
        drawCircle(
            color = Color(0xFF111113),
            radius = 3.dp.toPx(),
            center = stylus
        )
    }
}

private fun playTrack(player: ExoPlayer, track: Track) {
    player.setMediaItem(MediaItem.fromUri(track.uri))
    player.prepare()
    player.play()
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    val cursor = context.contentResolver.query(
        uri,
        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )
    cursor?.use {
        if (it.moveToFirst()) {
            val index = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (index >= 0) return it.getString(index)
        }
    }
    return uri.lastPathSegment ?: "Аудиофайл"
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
