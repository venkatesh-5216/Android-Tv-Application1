
package com.example.myapplication.ui.player

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

@Composable
fun VideoPlayerScreen(
    movieId: Int,
    videoUrl: String = "https://samplelib.com/mp4/sample-10s.mp4",
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current

    val preferences = remember(context) {
        context.getSharedPreferences(
            "movie_playback_progress",
            Context.MODE_PRIVATE
        )
    }

    val progressKey = "movie_progress_$movieId"

    var mediaPlayer by remember {
        mutableStateOf<MediaPlayer?>(null)
    }

    val latestPlayer by rememberUpdatedState(mediaPlayer)

    var isPrepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }

    var currentPosition by remember { mutableStateOf(0) }
    var videoDuration by remember { mutableStateOf(0) }
    var sliderPosition by remember { mutableStateOf(0f) }
    var isSeeking by remember { mutableStateOf(false) }

    fun saveProgress(player: MediaPlayer) {
        try {
            if (!isPrepared) return

            val position = player.currentPosition
            val duration = player.duration

            if (duration > 0 && position < duration) {
                preferences.edit()
                    .putInt(progressKey, position)
                    .apply()

                Log.d(
                    "TV_PLAYER",
                    "SAVED: movieId=$movieId, position=$position"
                )
            }
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Could not save playback progress", e)
        }
    }

    fun seekToPosition(targetPosition: Int) {
        val player = mediaPlayer ?: return

        if (!isPrepared || videoDuration <= 0) return

        try {
            val safePosition = targetPosition.coerceIn(0, videoDuration)

            player.seekTo(safePosition)

            currentPosition = safePosition
            sliderPosition = safePosition.toFloat()

            preferences.edit()
                .putInt(progressKey, safePosition)
                .apply()

            Log.d("TV_PLAYER", "SEEK: movieId=$movieId, position=$safePosition")
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Seeking failed", e)
            playerError = "Unable to seek video"
        }
    }

    // Update the playback timeline while the video is playing.
    LaunchedEffect(mediaPlayer, isPrepared, isSeeking) {
        while (true) {
            val player = mediaPlayer

            if (player != null && isPrepared && !isSeeking) {
                try {
                    val position = player.currentPosition
                    val duration = player.duration

                    if (duration > 0) {
                        currentPosition = position
                        videoDuration = duration
                        sliderPosition = position.toFloat()
                    }
                } catch (e: Exception) {
                    Log.e("TV_PLAYER", "Progress update failed", e)
                }
            }

            delay(500)
        }
    }

    BackHandler {
        mediaPlayer?.let { saveProgress(it) }
        onBackClick()
    }

    DisposableEffect(movieId) {
        onDispose {
            latestPlayer?.let { player ->
                try {
                    if (isPrepared) {
                        saveProgress(player)
                    }
                    player.release()
                } catch (e: Exception) {
                    Log.w("TV_PLAYER", "Player already released", e)
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->

                SurfaceView(viewContext).apply {
                    keepScreenOn = true

                    holder.addCallback(object : SurfaceHolder.Callback {

                        override fun surfaceCreated(holder: SurfaceHolder) {
                            val player = MediaPlayer()
                            mediaPlayer = player

                            isPrepared = false
                            isPlaying = false
                            isBuffering = true
                            playerError = null

                            try {
                                player.setAudioAttributes(
                                    AudioAttributes.Builder()
                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                        .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                        .build()
                                )

                                player.setDisplay(holder)

                                // Detect network buffering.
                                player.setOnInfoListener { _, what, extra ->
                                    when (what) {
                                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                                            isBuffering = true
                                            Log.d("TV_PLAYER", "Buffering started")
                                        }

                                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                                            isBuffering = false
                                            Log.d("TV_PLAYER", "Buffering ended")
                                        }

                                        MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> {
                                            isBuffering = false
                                        }
                                    }
                                    true
                                }

                                // Called when the video is ready.
                                player.setOnPreparedListener { preparedPlayer ->
                                    try {
                                        isPrepared = true
                                        playerError = null

                                        val savedPosition =
                                            preferences.getInt(progressKey, 0)

                                        videoDuration = preparedPlayer.duration
                                        currentPosition = savedPosition
                                        sliderPosition = savedPosition.toFloat()

                                        Log.d(
                                            "TV_PLAYER",
                                            "RESTORED: movieId=$movieId, position=$savedPosition"
                                        )

                                        if (
                                            savedPosition > 0 &&
                                            savedPosition < preparedPlayer.duration
                                        ) {
                                            isBuffering = true

                                            preparedPlayer.setOnSeekCompleteListener { seekPlayer ->
                                                // Remove this listener so future manual
                                                // seeks do not unexpectedly restart playback.
                                                seekPlayer.setOnSeekCompleteListener(null)

                                                try {
                                                    seekPlayer.start()
                                                    isPlaying = true
                                                    isBuffering = false

                                                    Log.d(
                                                        "TV_PLAYER",
                                                        "RESUMED: movieId=$movieId, position=${seekPlayer.currentPosition}"
                                                    )
                                                } catch (e: Exception) {
                                                    isBuffering = false
                                                    playerError = "Unable to start playback"
                                                    Log.e("TV_PLAYER", "Resume failed", e)
                                                }
                                            }

                                            preparedPlayer.seekTo(savedPosition)
                                        } else {
                                            preparedPlayer.start()
                                            isPlaying = true
                                            isBuffering = false

                                            Log.d(
                                                "TV_PLAYER",
                                                "Starting from beginning"
                                            )
                                        }
                                    } catch (e: Exception) {
                                        isBuffering = false
                                        playerError = "Unable to start video"
                                        Log.e("TV_PLAYER", "Preparation failed", e)
                                    }
                                }

                                player.setOnCompletionListener {
                                    isPlaying = false
                                    isBuffering = false
                                    currentPosition = videoDuration
                                    sliderPosition = videoDuration.toFloat()

                                    preferences.edit()
                                        .remove(progressKey)
                                        .apply()

                                    Log.d("TV_PLAYER", "Video completed")
                                }

                                player.setOnErrorListener { _, what, extra ->
                                    isPlaying = false
                                    isBuffering = false
                                    isPrepared = false

                                    playerError = "Playback failed ($what, $extra). Check your connection and try again."

                                    Log.e(
                                        "TV_PLAYER",
                                        "MediaPlayer error: $what, $extra"
                                    )

                                    true
                                }

                                player.setDataSource(
                                    viewContext,
                                    Uri.parse(videoUrl)
                                )

                                player.prepareAsync()

                                Log.d("TV_PLAYER", "Preparing native video")

                            } catch (e: Exception) {
                                isBuffering = false
                                playerError = e.message ?: "Unable to prepare video"

                                Log.e("TV_PLAYER", "Player setup failed", e)

                                player.release()
                                mediaPlayer = null
                            }
                        }

                        override fun surfaceChanged(
                            holder: SurfaceHolder,
                            format: Int,
                            width: Int,
                            height: Int
                        ) {
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            mediaPlayer?.let { player ->
                                try {
                                    if (isPrepared) {
                                        saveProgress(player)
                                    }
                                    player.release()
                                } catch (e: Exception) {
                                    Log.w("TV_PLAYER", "Player release failed", e)
                                }
                            }

                            mediaPlayer = null
                            isPrepared = false
                            isPlaying = false
                            isBuffering = false
                        }
                    })
                }
            }
        )

        // Loading spinner during initial preparation or network buffering.
        if (isBuffering && playerError == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = Color.White)

                Text(
                    text = "Loading video...",
                    color = Color.White,
                    fontSize = 16.sp
                )
            }
        }

        // Playback controls.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (playerError != null) {
                Text(
                    text = playerError ?: "",
                    color = Color.Red
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(currentPosition),
                    color = Color.White
                )

                Text(
                    text = formatTime(videoDuration),
                    color = Color.White
                )
            }

            Slider(
                value = sliderPosition.coerceIn(
                    0f,
                    videoDuration.coerceAtLeast(1).toFloat()
                ),
                onValueChange = { value ->
                    isSeeking = true
                    sliderPosition = value
                    currentPosition = value.toInt()
                },
                onValueChangeFinished = {
                    seekToPosition(sliderPosition.toInt())
                    isSeeking = false
                },
                enabled = isPrepared && videoDuration > 0,
                valueRange = 0f..videoDuration.coerceAtLeast(1).toFloat(),
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    if (isPrepared) {
                                        seekToPosition(currentPosition - 5000)
                                        true
                                    } else {
                                        false
                                    }
                                }

                                Key.DirectionRight -> {
                                    if (isPrepared) {
                                        seekToPosition(currentPosition + 5000)
                                        true
                                    } else {
                                        false
                                    }
                                }

                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .focusable()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    enabled = isPrepared,
                    onClick = {
                        val targetPosition = if (currentPosition >= videoDuration) {
                            (videoDuration - 5000).coerceAtLeast(0)
                        } else {
                            (currentPosition - 5000).coerceAtLeast(0)
                        }

                        seekToPosition(targetPosition)

                        val activePlayer = mediaPlayer
                        if (activePlayer != null && isPrepared && !activePlayer.isPlaying) {
                            activePlayer.start()
                            isPlaying = true
                        }
                    }
                ) {
                    Text("⏪ -5 sec")
                }

                Button(
                    enabled = isPrepared,
                    onClick = {
                        val player = mediaPlayer ?: return@Button

                        try {
                            if (isPlaying) {
                                player.pause()
                                saveProgress(player)
                                isPlaying = false
                            } else {
                                player.start()
                                isPlaying = true
                                playerError = null
                            }
                        } catch (e: Exception) {
                            Log.e("TV_PLAYER", "Play/Pause failed", e)
                            playerError = "Playback control failed. Please wait and try again."
                        }
                    }
                ) {
                    Text(
                        text = if (isPlaying) "Pause" else "Play",
                        fontSize = 18.sp
                    )
                }

                Button(
                    enabled = isPrepared,
                    onClick = {
                        seekToPosition(currentPosition + 5000)
                    }
                ) {
                    Text("⏩ +5 sec")
                }
            }
        }

        Button(
            onClick = {
                mediaPlayer?.let { saveProgress(it) }
                onBackClick()
            },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(24.dp)
        ) {
            Text(
                text = "← Back",
                fontSize = 18.sp
            )
        }
    }
}

private fun formatTime(milliseconds: Int): String {
    val totalSeconds = milliseconds / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60

    return "%02d:%02d".format(minutes, seconds)
}
