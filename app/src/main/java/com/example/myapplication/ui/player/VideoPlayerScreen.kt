
package com.example.myapplication.ui.player

import android.app.Activity
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import java.util.Locale

private const val DEFAULT_VIDEO_URL =
    "https://samplelib.com/mp4/sample-30s.mp4"

private const val SEEK_INTERVAL_MS = 5000

private data class AudioTrackOption(
    val index: Int,
    val label: String
)

private data class SubtitleTrackOption(
    val index: Int,
    val label: String
)

@Composable
fun VideoPlayerScreen(
    movieId: Int,
    videoUrl: String = DEFAULT_VIDEO_URL,
    onBackClick: () -> Unit = {},
    savePlaybackProgress: Boolean = true,
    movieTitle: String = "Now Playing"
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val preferences = remember(context) {
        context.getSharedPreferences(
            "movie_playback_progress",
            Context.MODE_PRIVATE
        )
    }

    val progressKey = "movie_progress_$movieId"
    val durationKey = "movie_duration_$movieId"

    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    val latestPlayer by rememberUpdatedState(mediaPlayer)

    val releasedPlayers = remember { mutableSetOf<MediaPlayer>() }

    var isPrepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var isCompleted by remember { mutableStateOf(false) }

    var currentPosition by remember { mutableIntStateOf(0) }
    var videoDuration by remember { mutableIntStateOf(0) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }

    var isSeeking by remember { mutableStateOf(false) }
    var isSeekPending by remember { mutableStateOf(false) }
    var resumeAfterSeek by remember { mutableStateOf(false) }

    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }

    var volume by remember { mutableFloatStateOf(1f) }
    var lastAudibleVolume by remember { mutableFloatStateOf(1f) }

    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var isFullscreen by remember { mutableStateOf(true) }

    var audioTracks by remember {
        mutableStateOf<List<AudioTrackOption>>(emptyList())
    }
    var selectedAudioTrack by remember { mutableIntStateOf(-1) }

    var subtitleTracks by remember {
        mutableStateOf<List<SubtitleTrackOption>>(emptyList())
    }
    var selectedSubtitleTrack by remember { mutableIntStateOf(-1) }

    var audioMenuExpanded by remember { mutableStateOf(false) }
    var subtitleMenuExpanded by remember { mutableStateOf(false) }
    var settingsMenuExpanded by remember { mutableStateOf(false) }

    var controlsVisible by remember { mutableStateOf(true) }
    var shortcutsVisible by remember { mutableStateOf(false) }
    var interactionVersion by remember { mutableIntStateOf(0) }

    var subtitleSize by remember { mutableFloatStateOf(24f) }

    val rootFocusRequester = remember { FocusRequester() }
    val speedOptions = listOf(0.5f, 1f, 1.25f, 1.5f, 2f)

    fun showControls() {
        controlsVisible = true
        interactionVersion++
    }

    fun saveProgress(player: MediaPlayer) {
        if (!savePlaybackProgress || !isPrepared) return

        try {
            val position = player.currentPosition
            val duration = player.duration

            if (duration > 0 && position > 0 && position < duration - 3000) {
                preferences.edit()
                    .putInt(progressKey, position)
                    .putInt(durationKey, duration)
                    .apply()
            } else {
                preferences.edit()
                    .remove(progressKey)
                    .remove(durationKey)
                    .apply()
            }
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Could not save playback progress", e)
        }
    }

    fun releasePlayer(player: MediaPlayer) {
        if (!releasedPlayers.add(player)) return

        try {
            if (mediaPlayer === player) {
                if (isPrepared) saveProgress(player)
                mediaPlayer = null
            }

            player.setOnPreparedListener(null)
            player.setOnCompletionListener(null)
            player.setOnErrorListener(null)
            player.setOnInfoListener(null)
            player.setOnSeekCompleteListener(null)

            try {
                if (player.isPlaying) player.pause()
            } catch (_: Exception) {
            }

            player.release()
        } catch (e: Exception) {
            Log.w("TV_PLAYER", "Player release failed", e)
        }

        if (mediaPlayer == null) {
            isPrepared = false
            isPlaying = false
            isBuffering = false
            isSeekPending = false
            resumeAfterSeek = false
            audioTracks = emptyList()
            subtitleTracks = emptyList()
            selectedAudioTrack = -1
            selectedSubtitleTrack = -1
        }
    }

    fun applyVolume(player: MediaPlayer) {
        try {
            player.setVolume(volume, volume)
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Volume adjustment failed", e)
        }
    }

    fun changeVolume(amount: Float) {
        volume = (volume + amount).coerceIn(0f, 1f)
        if (volume > 0f) lastAudibleVolume = volume
        mediaPlayer?.let { applyVolume(it) }
    }

    fun applyPlaybackSpeed(player: MediaPlayer, speed: Float) {
        try {
            player.playbackParams = PlaybackParams().setSpeed(speed)
            playbackSpeed = speed
            playerError = null
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Playback speed change failed", e)
            playerError = "This video does not support the selected speed."
        }
    }

    fun loadTracks(player: MediaPlayer) {
        try {
            val availableAudio = mutableListOf<AudioTrackOption>()
            val availableSubtitles = mutableListOf<SubtitleTrackOption>()

            player.trackInfo.forEachIndexed { index, track ->
                when (track.trackType) {
                    MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_AUDIO -> {
                        availableAudio.add(
                            AudioTrackOption(
                                index,
                                getAudioLanguageName(
                                    track.language,
                                    availableAudio.size + 1
                                )
                            )
                        )
                    }

                    MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_SUBTITLE,
                    MediaPlayer.TrackInfo.MEDIA_TRACK_TYPE_TIMEDTEXT -> {
                        availableSubtitles.add(
                            SubtitleTrackOption(
                                index,
                                getAudioLanguageName(
                                    track.language,
                                    availableSubtitles.size + 1
                                )
                            )
                        )
                    }
                }
            }

            audioTracks = availableAudio
            subtitleTracks = availableSubtitles
            selectedAudioTrack = availableAudio.firstOrNull()?.index ?: -1
            selectedSubtitleTrack = -1
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Could not read media tracks", e)
            audioTracks = emptyList()
            subtitleTracks = emptyList()
        }
    }

    fun selectAudioTrack(track: AudioTrackOption) {
        val player = mediaPlayer ?: return
        if (!isPrepared) return

        try {
            player.selectTrack(track.index)
            selectedAudioTrack = track.index
            playerError = null
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Audio selection failed", e)
            playerError = "Unable to change audio track."
        }
    }

    fun selectSubtitleTrack(track: SubtitleTrackOption?) {
        val player = mediaPlayer ?: return
        if (!isPrepared) return

        try {
            if (selectedSubtitleTrack >= 0) {
                player.deselectTrack(selectedSubtitleTrack)
            }

            if (track != null) {
                player.selectTrack(track.index)
                selectedSubtitleTrack = track.index
            } else {
                selectedSubtitleTrack = -1
            }

            playerError = null
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Subtitle selection failed", e)
            playerError = "Unable to change subtitles."
        }
    }

    fun toggleSubtitles() {
        if (!isPrepared) return

        if (selectedSubtitleTrack >= 0) {
            selectSubtitleTrack(null)
        } else {
            subtitleTracks.firstOrNull()?.let {
                selectSubtitleTrack(it)
            }
        }
    }

    fun seekToPosition(targetPosition: Int) {
        val player = mediaPlayer ?: return
        if (!isPrepared || videoDuration <= 0) return

        try {
            val safePosition = targetPosition.coerceIn(0, videoDuration)

            resumeAfterSeek = try {
                player.isPlaying || isCompleted
            } catch (_: Exception) {
                isCompleted
            }

            isSeekPending = true
            isCompleted = false
            currentPosition = safePosition
            sliderPosition = safePosition.toFloat()

            if (savePlaybackProgress) {
                preferences.edit()
                    .putInt(progressKey, safePosition)
                    .putInt(durationKey, videoDuration)
                    .apply()
            }

            player.seekTo(safePosition)
        } catch (e: Exception) {
            isSeekPending = false
            resumeAfterSeek = false
            Log.e("TV_PLAYER", "Seeking failed", e)
            playerError = "Unable to seek video."
        }
    }

    fun seekBy(amount: Int) {
        seekToPosition(currentPosition + amount)
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: return
        if (!isPrepared) return

        try {
            if (isSeekPending) {
                if (isPlaying) {
                    resumeAfterSeek = false
                    player.pause()
                    isPlaying = false
                } else {
                    resumeAfterSeek = true
                    isPlaying = true
                }
                return
            }

            if (isPlaying) {
                player.pause()
                saveProgress(player)
                isPlaying = false
            } else if (isCompleted) {
                seekToPosition(0)
            } else {
                player.start()
                isPlaying = true
                playerError = null
            }
        } catch (e: Exception) {
            Log.e("TV_PLAYER", "Play/Pause failed", e)
            playerError = "Playback control failed."
        }
    }

    fun toggleMute() {
        if (volume > 0f) {
            lastAudibleVolume = volume
            volume = 0f
        } else {
            volume = lastAudibleVolume.coerceIn(0.05f, 1f)
        }
        mediaPlayer?.let { applyVolume(it) }
    }

    fun updateFullscreen(enabled: Boolean) {
        isFullscreen = enabled
        val window = activity?.window ?: return

        window.decorView.systemUiVisibility = if (enabled) {
            (
                    View.SYSTEM_UI_FLAG_FULLSCREEN or
                            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    )
        } else {
            View.SYSTEM_UI_FLAG_VISIBLE
        }
    }

    LaunchedEffect(interactionVersion, controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying && !shortcutsVisible) {
            delay(5000)
            controlsVisible = false
            audioMenuExpanded = false
            subtitleMenuExpanded = false
            settingsMenuExpanded = false
        }
    }

    LaunchedEffect(Unit) {
        try {
            rootFocusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    LaunchedEffect(mediaPlayer, isPrepared) {
        while (true) {
            val player = mediaPlayer

            if (player != null && isPrepared && !isSeeking && !isSeekPending) {
                try {
                    val position = player.currentPosition
                    val duration = player.duration

                    if (duration > 0) {
                        currentPosition = position
                        videoDuration = duration
                        sliderPosition = position.toFloat()
                    }
                } catch (e: Exception) {
                    Log.w("TV_PLAYER", "Progress update skipped", e)
                }
            }

            delay(500)
        }
    }

    DisposableEffect(activity) {
        val originalVisibility =
            activity?.window?.decorView?.systemUiVisibility

        onDispose {
            if (originalVisibility != null) {
                activity.window.decorView.systemUiVisibility =
                    originalVisibility
            }
        }
    }

    LaunchedEffect(isFullscreen) {
        updateFullscreen(isFullscreen)
    }

    BackHandler {
        mediaPlayer?.let { saveProgress(it) }
        onBackClick()
    }

    DisposableEffect(Unit) {
        onDispose {
            latestPlayer?.let { releasePlayer(it) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocusRequester)
            .onPreviewKeyEvent { event ->

                if (event.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }

                showControls()

                when (event.key) {
                    Key.Spacebar,
                    Key.Enter,
                    Key.DirectionCenter -> {
                        if (shortcutsVisible) {
                            shortcutsVisible = false
                        } else {
                            togglePlayPause()
                        }
                        true
                    }

                    Key.DirectionRight -> {
                        seekBy(SEEK_INTERVAL_MS)
                        true
                    }

                    Key.DirectionLeft -> {
                        seekBy(-SEEK_INTERVAL_MS)
                        true
                    }

                    Key.DirectionUp -> {
                        changeVolume(0.05f)
                        true
                    }

                    Key.DirectionDown -> {
                        changeVolume(-0.05f)
                        true
                    }

                    Key.M -> {
                        toggleMute()
                        true
                    }

                    Key.F -> {
                        updateFullscreen(!isFullscreen)
                        true
                    }

                    Key.C -> {
                        toggleSubtitles()
                        true
                    }

                    Key.Slash -> {
                        shortcutsVisible = !shortcutsVisible
                        true
                    }

                    Key.Minus -> {
                        subtitleSize =
                            (subtitleSize - 2f).coerceAtLeast(14f)
                        true
                    }

                    Key.Equals,
                    Key.Plus -> {
                        subtitleSize =
                            (subtitleSize + 2f).coerceAtMost(48f)
                        true
                    }

                    Key.Zero -> {
                        seekToPosition(0)
                        true
                    }

                    Key.One -> {
                        seekToPosition(videoDuration / 10)
                        true
                    }

                    Key.Two -> {
                        seekToPosition(videoDuration * 2 / 10)
                        true
                    }

                    Key.Three -> {
                        seekToPosition(videoDuration * 3 / 10)
                        true
                    }

                    Key.Four -> {
                        seekToPosition(videoDuration * 4 / 10)
                        true
                    }

                    Key.Five -> {
                        seekToPosition(videoDuration * 5 / 10)
                        true
                    }

                    Key.Six -> {
                        seekToPosition(videoDuration * 6 / 10)
                        true
                    }

                    Key.Seven -> {
                        seekToPosition(videoDuration * 7 / 10)
                        true
                    }

                    Key.Eight -> {
                        seekToPosition(videoDuration * 8 / 10)
                        true
                    }

                    Key.Nine -> {
                        seekToPosition(videoDuration * 9 / 10)
                        true
                    }

                    else -> false
                }
            }
            .focusable()
    ) {

        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val availableRatio =
                if (maxHeight.value > 0f) {
                    maxWidth.value / maxHeight.value
                } else {
                    16f / 9f
                }

            val displayWidth: androidx.compose.ui.unit.Dp
            val displayHeight: androidx.compose.ui.unit.Dp

            if (videoAspectRatio > availableRatio) {
                displayWidth = maxWidth
                displayHeight = maxWidth / videoAspectRatio
            } else {
                displayHeight = maxHeight
                displayWidth = maxHeight * videoAspectRatio
            }

            AndroidView(
                modifier = Modifier
                    .width(displayWidth)
                    .height(displayHeight),
                factory = { viewContext ->
                    SurfaceView(viewContext).apply {
                        keepScreenOn = true

                        holder.addCallback(object : SurfaceHolder.Callback {

                            override fun surfaceCreated(holder: SurfaceHolder) {
                                mediaPlayer?.let { releasePlayer(it) }

                                val player = MediaPlayer()
                                mediaPlayer = player

                                isPrepared = false
                                isPlaying = false
                                isBuffering = true
                                playerError = null
                                isCompleted = false
                                isSeekPending = false
                                resumeAfterSeek = false
                                currentPosition = 0
                                videoDuration = 0
                                sliderPosition = 0f
                                videoAspectRatio = 16f / 9f
                                audioTracks = emptyList()
                                subtitleTracks = emptyList()
                                selectedAudioTrack = -1
                                selectedSubtitleTrack = -1

                                try {
                                    player.setAudioAttributes(
                                        AudioAttributes.Builder()
                                            .setUsage(AudioAttributes.USAGE_MEDIA)
                                            .setContentType(
                                                AudioAttributes.CONTENT_TYPE_MOVIE
                                            )
                                            .build()
                                    )

                                    player.setDisplay(holder)
                                    applyVolume(player)

                                    player.setOnInfoListener { _, what, _ ->
                                        when (what) {
                                            MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                                                isBuffering = true
                                            }

                                            MediaPlayer.MEDIA_INFO_BUFFERING_END,
                                            MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> {
                                                isBuffering = false
                                            }
                                        }
                                        true
                                    }

                                    player.setOnPreparedListener { preparedPlayer ->
                                        try {
                                            isPrepared = true
                                            playerError = null
                                            isCompleted = false
                                            videoDuration = preparedPlayer.duration

                                            val width = preparedPlayer.videoWidth
                                            val height = preparedPlayer.videoHeight

                                            if (width > 0 && height > 0) {
                                                videoAspectRatio =
                                                    width.toFloat() / height.toFloat()
                                            }

                                            applyVolume(preparedPlayer)
                                            loadTracks(preparedPlayer)
                                            applyPlaybackSpeed(
                                                preparedPlayer,
                                                playbackSpeed
                                            )

                                            val savedPosition =
                                                if (savePlaybackProgress) {
                                                    preferences.getInt(progressKey, 0)
                                                } else {
                                                    0
                                                }

                                            val canResume =
                                                savePlaybackProgress &&
                                                        savedPosition > 0 &&
                                                        savedPosition <
                                                        preparedPlayer.duration - 3000

                                            if (canResume) {
                                                currentPosition = savedPosition
                                                sliderPosition = savedPosition.toFloat()
                                                isBuffering = true
                                                isSeekPending = true
                                                resumeAfterSeek = true

                                                Log.d(
                                                    "TV_PLAYER",
                                                    "RESTORE REQUESTED: movieId=$movieId, position=$savedPosition"
                                                )

                                                preparedPlayer.seekTo(savedPosition)
                                            } else {
                                                currentPosition = 0
                                                sliderPosition = 0f
                                                preparedPlayer.start()
                                                isPlaying = true
                                                isBuffering = false

                                                Log.d(
                                                    "TV_PLAYER",
                                                    "Starting from beginning: movieId=$movieId"
                                                )
                                            }
                                        } catch (e: Exception) {
                                            isBuffering = false
                                            playerError = "Unable to start video."
                                            Log.e("TV_PLAYER", "Preparation failed", e)
                                        }
                                    }

                                    player.setOnSeekCompleteListener { seekPlayer ->
                                        if (mediaPlayer !== seekPlayer) {
                                            return@setOnSeekCompleteListener
                                        }

                                        try {
                                            val actualPosition = seekPlayer.currentPosition
                                            currentPosition = actualPosition
                                            sliderPosition = actualPosition.toFloat()
                                            isSeekPending = false

                                            if (resumeAfterSeek) {
                                                if (!seekPlayer.isPlaying) {
                                                    seekPlayer.start()
                                                }
                                                isPlaying = true
                                                isBuffering = false
                                                isCompleted = false
                                            } else {
                                                if (seekPlayer.isPlaying) {
                                                    seekPlayer.pause()
                                                }
                                                isPlaying = false
                                                isBuffering = false
                                            }

                                            resumeAfterSeek = false

                                            if (savePlaybackProgress) {
                                                preferences.edit()
                                                    .putInt(progressKey, actualPosition)
                                                    .putInt(durationKey, videoDuration)
                                                    .apply()
                                            }

                                            Log.d(
                                                "TV_PLAYER",
                                                "SEEK COMPLETE: movieId=$movieId, position=$actualPosition"
                                            )
                                        } catch (e: Exception) {
                                            isSeekPending = false
                                            isBuffering = false
                                            playerError = "Unable to continue playback."
                                            Log.e("TV_PLAYER", "Seek completion failed", e)
                                        }
                                    }

                                    player.setOnCompletionListener {
                                        isPlaying = false
                                        isBuffering = false
                                        isCompleted = true
                                        isSeekPending = false
                                        resumeAfterSeek = false
                                        currentPosition = videoDuration
                                        sliderPosition = videoDuration.toFloat()

                                        if (savePlaybackProgress) {
                                            preferences.edit()
                                                .remove(progressKey)
                                                .remove(durationKey)
                                                .apply()
                                        }

                                        showControls()
                                    }

                                    player.setOnErrorListener { failedPlayer, what, extra ->
                                        val playbackContinues = try {
                                            failedPlayer.isPlaying
                                        } catch (_: Exception) {
                                            false
                                        }

                                        Log.e(
                                            "TV_PLAYER",
                                            "MediaPlayer error: $what, $extra"
                                        )

                                        if (!playbackContinues) {
                                            isPlaying = false
                                            isBuffering = false
                                            isPrepared = false
                                            isSeekPending = false
                                            resumeAfterSeek = false
                                            playerError =
                                                "Playback failed ($what, $extra). Check the video source."
                                            showControls()
                                        }

                                        true
                                    }

                                    player.setDataSource(
                                        viewContext,
                                        Uri.parse(videoUrl)
                                    )
                                    player.prepareAsync()

                                    Log.d(
                                        "TV_PLAYER",
                                        "Preparing native video: $videoUrl"
                                    )
                                } catch (e: Exception) {
                                    isBuffering = false
                                    playerError =
                                        e.message ?: "Unable to prepare video."
                                    Log.e("TV_PLAYER", "Player setup failed", e)
                                    releasePlayer(player)
                                }
                            }

                            override fun surfaceChanged(
                                holder: SurfaceHolder,
                                format: Int,
                                width: Int,
                                height: Int
                            ) = Unit

                            override fun surfaceDestroyed(holder: SurfaceHolder) {
                                mediaPlayer?.let { releasePlayer(it) }
                            }
                        })
                    }
                }
            )
        }

        if (isBuffering && playerError == null) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(color = Color.White)
                Text("Loading video...", color = Color.White, fontSize = 16.sp)
            }
        }

        if (playerError != null) {
            Text(
                text = playerError ?: "",
                color = Color(0xFFFF7777),
                fontSize = 15.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0xCC111111))
                    .padding(16.dp)
            )
        }

        if (controlsVisible && !shortcutsVisible) {
            Row(
                modifier = Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(34.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerControlButton(
                    text = "↶ 5 sec",
                    enabled = isPrepared,
                    onClick = {
                        showControls()
                        seekBy(-SEEK_INTERVAL_MS)
                    }
                )

                PlayerControlButton(
                    text = if (isPlaying) "Ⅱ" else "▶",
                    enabled = isPrepared,
                    prominent = true,
                    onClick = {
                        showControls()
                        togglePlayPause()
                    }
                )

                PlayerControlButton(
                    text = "5 sec ↷",
                    enabled = isPrepared,
                    onClick = {
                        showControls()
                        seekBy(SEEK_INTERVAL_MS)
                    }
                )
            }
        }

        if (controlsVisible && !shortcutsVisible) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0xCC080808))
                    .padding(horizontal = 30.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerControlButton(
                    text = "← Back",
                    onClick = {
                        mediaPlayer?.let { saveProgress(it) }
                        onBackClick()
                    }
                )

                Spacer(modifier = Modifier.width(20.dp))

                Column {
                    Text(
                        text = movieTitle,
                        color = Color.White,
                        fontSize = 21.sp
                    )
                    Text(
                        text = if (isPlaying) "Now playing" else "Paused",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                PlayerControlButton(
                    text = "⌨ Shortcuts",
                    onClick = {
                        shortcutsVisible = true
                        showControls()
                    }
                )

                Spacer(modifier = Modifier.width(10.dp))

                PlayerControlButton(
                    text = if (isFullscreen) "⛶" else "Fullscreen",
                    onClick = {
                        updateFullscreen(!isFullscreen)
                        showControls()
                    }
                )
            }
        }

        if (controlsVisible && !shortcutsVisible) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xE6080808))
                    .padding(horizontal = 34.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Slider(
                    value = sliderPosition.coerceIn(
                        0f,
                        videoDuration.coerceAtLeast(1).toFloat()
                    ),
                    onValueChange = {
                        isSeeking = true
                        sliderPosition = it
                        currentPosition = it.toInt()
                        showControls()
                    },
                    onValueChangeFinished = {
                        seekToPosition(sliderPosition.toInt())
                        isSeeking = false
                    },
                    enabled = isPrepared && videoDuration > 0,
                    valueRange = 0f..videoDuration.coerceAtLeast(1).toFloat(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        formatTime(currentPosition),
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Text(
                        "-${formatTime(videoDuration - currentPosition)}",
                        color = Color.LightGray,
                        fontSize = 13.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PlayerControlButton(
                        text = if (volume == 0f) "🔇" else "🔊",
                        enabled = isPrepared,
                        onClick = {
                            toggleMute()
                            showControls()
                        }
                    )

                    Text(
                        "${(volume * 100).toInt()}%",
                        color = Color.White,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Box {
                        PlayerControlButton(
                            text = if (selectedSubtitleTrack >= 0) "CC On" else "CC",
                            enabled = isPrepared,
                            onClick = {
                                subtitleMenuExpanded = true
                                showControls()
                            }
                        )

                        DropdownMenu(
                            expanded = subtitleMenuExpanded,
                            onDismissRequest = {
                                subtitleMenuExpanded = false
                            }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (selectedSubtitleTrack == -1) {
                                            "✓ Subtitles Off"
                                        } else {
                                            "Subtitles Off"
                                        }
                                    )
                                },
                                onClick = {
                                    selectSubtitleTrack(null)
                                    subtitleMenuExpanded = false
                                    showControls()
                                }
                            )

                            if (subtitleTracks.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No subtitles available") },
                                    onClick = {
                                        subtitleMenuExpanded = false
                                    }
                                )
                            } else {
                                subtitleTracks.forEach { track ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (selectedSubtitleTrack == track.index) {
                                                    "✓ ${track.label}"
                                                } else {
                                                    track.label
                                                }
                                            )
                                        },
                                        onClick = {
                                            selectSubtitleTrack(track)
                                            subtitleMenuExpanded = false
                                            showControls()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Box {
                        PlayerControlButton(
                            text = "⚙ ${playbackSpeed}x",
                            enabled = isPrepared,
                            onClick = {
                                settingsMenuExpanded = true
                                showControls()
                            }
                        )

                        DropdownMenu(
                            expanded = settingsMenuExpanded,
                            onDismissRequest = {
                                settingsMenuExpanded = false
                            }
                        ) {
                            speedOptions.forEach { speed ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (playbackSpeed == speed) {
                                                "✓ ${speed}x"
                                            } else {
                                                "${speed}x"
                                            }
                                        )
                                    },
                                    onClick = {
                                        mediaPlayer?.let {
                                            applyPlaybackSpeed(it, speed)
                                        }
                                        settingsMenuExpanded = false
                                        showControls()
                                    }
                                )
                            }

                            DropdownMenuItem(
                                text = {
                                    Text("Subtitle size: ${subtitleSize.toInt()}")
                                },
                                onClick = {
                                    subtitleSize =
                                        (subtitleSize + 2f).coerceAtMost(48f)
                                    settingsMenuExpanded = false
                                    showControls()
                                }
                            )
                        }
                    }

                    Box {
                        PlayerControlButton(
                            text = "♪ Audio",
                            enabled = isPrepared,
                            onClick = {
                                audioMenuExpanded = true
                                showControls()
                            }
                        )

                        DropdownMenu(
                            expanded = audioMenuExpanded,
                            onDismissRequest = {
                                audioMenuExpanded = false
                            }
                        ) {
                            if (audioTracks.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No audio tracks detected") },
                                    onClick = {
                                        audioMenuExpanded = false
                                    }
                                )
                            } else {
                                audioTracks.forEach { track ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (selectedAudioTrack == track.index) {
                                                    "✓ ${track.label}"
                                                } else {
                                                    track.label
                                                }
                                            )
                                        },
                                        onClick = {
                                            selectAudioTrack(track)
                                            audioMenuExpanded = false
                                            showControls()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (shortcutsVisible) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE6101722)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(470.dp)
                        .background(Color(0xFF182433))
                        .padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Keyboard shortcuts",
                        color = Color.White,
                        fontSize = 24.sp
                    )

                    ShortcutLine("Space / Enter", "Play or pause")
                    ShortcutLine("← / →", "Rewind or forward 5 seconds")
                    ShortcutLine("↑ / ↓", "Increase or decrease volume")
                    ShortcutLine("M", "Mute or unmute")
                    ShortcutLine("C", "Subtitles on or off")
                    ShortcutLine("F", "Fullscreen or exit fullscreen")
                    ShortcutLine("0–9", "Seek to 0%–90% of the video")
                    ShortcutLine("+ / =", "Increase subtitle size")
                    ShortcutLine("-", "Decrease subtitle size")
                    ShortcutLine("/", "Close this shortcuts guide")

                    Spacer(modifier = Modifier.height(8.dp))

                    PlayerControlButton(
                        text = "Close",
                        prominent = true,
                        onClick = {
                            shortcutsVisible = false
                            showControls()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShortcutLine(
    shortcut: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            shortcut,
            color = Color(0xFF64C8FF),
            fontSize = 14.sp
        )
        Text(
            description,
            color = Color.White,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun PlayerControlButton(
    text: String,
    enabled: Boolean = true,
    prominent: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (prominent) {
                Color(0xFFE50914)
            } else {
                Color(0xFF263445)
            },
            contentColor = Color.White,
            disabledContainerColor = Color(0xFF303030),
            disabledContentColor = Color.LightGray
        )
    ) {
        Text(
            text = text,
            fontSize = if (prominent) 22.sp else 14.sp
        )
    }
}

private fun getAudioLanguageName(
    language: String?,
    trackNumber: Int
): String {
    if (language.isNullOrBlank() || language == "und") {
        return "Track $trackNumber"
    }

    return try {
        val locale = Locale.forLanguageTag(language)
        val displayName = locale.getDisplayName(Locale.getDefault())

        if (displayName.isBlank() || displayName.equals(language, true)) {
            "Track $trackNumber ($language)"
        } else {
            displayName.replaceFirstChar {
                if (it.isLowerCase()) {
                    it.titlecase(Locale.getDefault())
                } else {
                    it.toString()
                }
            }
        }
    } catch (_: Exception) {
        "Track $trackNumber ($language)"
    }
}

private fun formatTime(milliseconds: Int): String {
    val totalSeconds = milliseconds.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return if (hours > 0) {
        "%02d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
