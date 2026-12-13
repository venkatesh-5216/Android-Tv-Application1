
package com.example.myapplication.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.TvDetailsResponse
import com.example.myapplication.data.model.TvSeasonDetailsResponse
import com.example.myapplication.data.model.TvEpisode

private val TvBackground = Color(0xFF07111F)
private val TvCard = Color(0xFF17263A)
private val TvAccent = Color(0xFF00A8E1)
private val TvFocused = Color(0xFF35C8FF)

@Composable
fun TvDetailsScreen(
    seriesId: Int,
    isSaved: Boolean = false,
    onToggleWatchlist: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onPlayClick: () -> Unit = {},
    onTrailerClick: () -> Unit = {},
    onEpisodePlayClick: (Int, Int) -> Unit = { _, _ -> },
    episodeVideoUrls: Map<String, String> = emptyMap(),
    viewModel: TvDetailsViewModel = viewModel()
) {
    val tvDetails by viewModel.tvDetails.collectAsState()
    val seasonDetails by viewModel.seasonDetails.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingSeasons by viewModel.isLoadingSeasons.collectAsState()
    val error by viewModel.error.collectAsState()
    val seasonError by viewModel.seasonError.collectAsState()

    var expandedSeason by remember {
        mutableIntStateOf(-1)
    }

    LaunchedEffect(seriesId) {
        expandedSeason = -1
        viewModel.loadTvDetails(seriesId)
    }

    BackHandler {
        onBackClick()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TvBackground)
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = TvAccent
                )
            }

            error != null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = error ?: "Something went wrong",
                        color = Color.White
                    )

                    Button(
                        onClick = {
                            viewModel.loadTvDetails(seriesId)
                        }
                    ) {
                        Text("Retry")
                    }
                }
            }

            tvDetails != null -> {
                TvDetailsContent(
                    tv = tvDetails!!,
                    seasonDetails = seasonDetails,
                    isLoadingSeasons = isLoadingSeasons,
                    seasonError = seasonError,
                    expandedSeason = expandedSeason,
                    onSeasonExpand = {
                        expandedSeason = it
                    },
                    isSaved = isSaved,
                    onToggleWatchlist = onToggleWatchlist,
                    onPlayClick = onPlayClick,
                    onTrailerClick = onTrailerClick,
                    onEpisodePlayClick = onEpisodePlayClick,
                    episodeVideoUrls = episodeVideoUrls
                )
            }
        }
    }
}

@Composable
private fun TvDetailsContent(
    tv: TvDetailsResponse,
    seasonDetails: List<TvSeasonDetailsResponse>,
    isLoadingSeasons: Boolean,
    seasonError: String?,
    expandedSeason: Int,
    onSeasonExpand: (Int) -> Unit,
    isSaved: Boolean,
    onToggleWatchlist: () -> Unit,
    onPlayClick: () -> Unit,
    onTrailerClick: () -> Unit,
    onEpisodePlayClick: (Int, Int) -> Unit,
    episodeVideoUrls: Map<String, String>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .background(TvCard)
            ) {
                val backdropUrl = tv.backdrop_path?.let {
                    "https://image.tmdb.org/t/p/w1280$it"
                }

                if (backdropUrl != null) {
                    AsyncImage(
                        model = backdropUrl,
                        contentDescription = tv.name ?: "TV show backdrop",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.58f))
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(28.dp)
                ) {
                    Text(
                        text = "TV SERIES",
                        color = TvAccent,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = tv.name ?: "TV Show",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = buildString {
                            append("★ ${tv.vote_average}")
                            append("   •   ${tv.first_air_date ?: "Release date unavailable"}")
                            append("   •   ${tv.number_of_seasons ?: 0} Seasons")
                            append("   •   ${tv.number_of_episodes ?: 0} Episodes")
                        },
                        color = Color.White
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(
                    horizontal = 28.dp,
                    vertical = 20.dp
                )
            ) {
                val genreText = tv.genres
                    .orEmpty()
                    .mapNotNull { it.name }
                    .joinToString("  •  ")

                if (genreText.isNotBlank()) {
                    Text(
                        text = genreText,
                        color = TvAccent,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = tv.overview?.takeIf {
                        it.isNotBlank()
                    } ?: "No description available.",
                    color = Color.LightGray,
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvFocusActionButton(
                        text = "▶  Play",
                        primary = true,
                        onClick = onPlayClick
                    )

                    TvFocusActionButton(
                        text = "Trailer",
                        primary = false,
                        onClick = onTrailerClick
                    )

                    TvFocusActionButton(
                        text = if (isSaved) "✓  My List" else "+  My List",
                        primary = false,
                        onClick = onToggleWatchlist
                    )
                }
            }
        }

        item {
            Text(
                text = "Seasons & Episodes",
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(
                    horizontal = 28.dp,
                    vertical = 12.dp
                )
            )
        }

        if (isLoadingSeasons) {
            item {
                Row(
                    modifier = Modifier.padding(28.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = TvAccent,
                        modifier = Modifier.size(22.dp)
                    )

                    Text(
                        text = "Loading seasons and episodes...",
                        color = Color.LightGray
                    )
                }
            }
        }

        if (seasonError != null) {
            item {
                Text(
                    text = seasonError,
                    color = Color.Red,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
            }
        }

        if (
            !isLoadingSeasons &&
            seasonError == null &&
            seasonDetails.isEmpty()
        ) {
            item {
                Text(
                    text = "Season information is not available.",
                    color = Color.LightGray,
                    modifier = Modifier.padding(horizontal = 28.dp)
                )
            }
        }

        items(
            items = seasonDetails,
            key = { "${it.season_number}_${it.id}" }
        ) { season ->

            val isExpanded =
                expandedSeason == season.season_number

            var seasonFocused by remember {
                mutableStateOf(false)
            }

            val seasonScale by animateFloatAsState(
                targetValue = if (seasonFocused) 1.02f else 1f,
                label = "seasonCardScale"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = 28.dp,
                        vertical = 6.dp
                    )
            ) {
                Card(
                    onClick = {
                        onSeasonExpand(
                            if (isExpanded) -1
                            else season.season_number
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged {
                            seasonFocused = it.isFocused
                        }
                        .graphicsLayer {
                            scaleX = seasonScale
                            scaleY = seasonScale
                        }
                        .then(
                            if (seasonFocused) {
                                Modifier
                                    .shadow(
                                        elevation = 14.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        ambientColor = TvFocused,
                                        spotColor = TvFocused
                                    )
                                    .border(
                                        2.dp,
                                        TvFocused,
                                        RoundedCornerShape(12.dp)
                                    )
                            } else {
                                Modifier
                            }
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = TvCard
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = season.name
                                    ?: "Season ${season.season_number}",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "${season.episodes.size} Episodes",
                                color = Color.LightGray
                            )
                        }

                        Text(
                            text = if (isExpanded) "▲" else "▼",
                            color = TvAccent
                        )
                    }
                }

                if (isExpanded) {
                    if (season.episodes.isEmpty()) {
                        Text(
                            text = "No episodes available.",
                            color = Color.LightGray,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        season.episodes.forEach { episode ->
                            EpisodeItem(
                                episode = episode,
                                seasonNumber = season.season_number,
                                onEpisodePlayClick = onEpisodePlayClick
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeItem(
    episode: TvEpisode,
    seasonNumber: Int,
    onEpisodePlayClick: (Int, Int) -> Unit
) {
    var isFocused by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.02f else 1f,
        label = "episodeCardScale"
    )

    Card(
        onClick = {
            onEpisodePlayClick(
                seasonNumber,
                episode.episode_number
            )
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = 8.dp,
                vertical = 5.dp
            )
            .onFocusChanged {
                isFocused = it.isFocused
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isFocused) {
                    Modifier
                        .shadow(
                            elevation = 12.dp,
                            shape = RoundedCornerShape(10.dp),
                            ambientColor = TvFocused,
                            spotColor = TvFocused
                        )
                        .border(
                            width = 2.dp,
                            color = TvFocused,
                            shape = RoundedCornerShape(10.dp)
                        )
                } else {
                    Modifier
                }
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) {
                Color(0xFF203B55)
            } else {
                Color(0xFF101E30)
            }
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val stillUrl = episode.still_path?.let {
                "https://image.tmdb.org/t/p/w300$it"
            }

            if (stillUrl != null) {
                AsyncImage(
                    model = stillUrl,
                    contentDescription = episode.name ?: "Episode image",
                    modifier = Modifier
                        .width(150.dp)
                        .height(90.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(90.dp)
                        .background(TvCard),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No Image",
                        color = Color.LightGray
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${episode.episode_number}. ${episode.name ?: "Episode"}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = episode.overview?.takeIf {
                        it.isNotBlank()
                    } ?: "No description available.",
                    color = Color.LightGray,
                    maxLines = 3
                )

                Spacer(modifier = Modifier.height(5.dp))

                Text(
                    text = episode.air_date ?: "Air date unavailable",
                    color = TvAccent
                )

                episode.runtime?.let { runtime ->
                    Text(
                        text = "$runtime min",
                        color = Color.LightGray
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "▶  Press OK to Play Episode",
                    color = TvAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TvFocusActionButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1f,
        label = "tvButtonScale"
    )

    val backgroundColor = when {
        isFocused -> TvFocused
        primary -> TvAccent
        else -> TvCard
    }

    val contentColor = if (isFocused) {
        Color.Black
    } else {
        Color.White
    }

    Button(
        onClick = onClick,
        modifier = Modifier
            .onFocusChanged {
                isFocused = it.isFocused
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (isFocused) {
                    Modifier
                        .shadow(
                            elevation = 14.dp,
                            shape = RoundedCornerShape(12.dp),
                            ambientColor = TvFocused,
                            spotColor = TvFocused
                        )
                        .border(
                            width = 2.dp,
                            color = Color.White,
                            shape = RoundedCornerShape(12.dp)
                        )
                } else {
                    Modifier
                }
            ),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            fontWeight = FontWeight.Bold
        )
    }
}
