
package com.example.myapplication.ui.home

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.Movie

private val MovieDetailsBackground = Color(0xFF07111F)
private val MovieDetailsAccent = Color(0xFF00A8E1)
private val MovieDetailsCard = Color(0xFF17263A)
private val MovieDetailsFocused = Color(0xFF35C8FF)

@Composable
fun MovieDetailsScreen(
    movieId: Int,
    isSaved: Boolean = false,
    onToggleWatchlist: () -> Unit = {},
    onPlayClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onTrailerClick: () -> Unit = {},
    onTrailerReady: (String) -> Unit = {},
    onSimilarMovieClick: (Movie) -> Unit = {},
    viewModel: MovieDetailsViewModel = viewModel()
) {
    val context = LocalContext.current

    val details by viewModel.movieDetails.collectAsState()
    val similarMovies by viewModel.similarMovies.collectAsState()
    val movieCast by viewModel.movieCast.collectAsState()
    val movieCrew by viewModel.movieCrew.collectAsState()

    val isLoading by viewModel.isLoading.collectAsState()
    val isLoadingSimilar by viewModel.isLoadingSimilar.collectAsState()
    val isLoadingCredits by viewModel.isLoadingCredits.collectAsState()

    val error by viewModel.error.collectAsState()

    var savedPosition by remember(movieId) {
        mutableLongStateOf(0L)
    }

    var savedDuration by remember(movieId) {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(movieId) {
        val prefs = context.getSharedPreferences(
            "movie_playback_progress",
            Context.MODE_PRIVATE
        )

        fun getLongSafely(key: String): Long {
            return try {
                prefs.getLong(key, 0L)
            } catch (e: ClassCastException) {
                try {
                    prefs.getInt(key, 0).toLong()
                } catch (ignored: ClassCastException) {
                    0L
                }
            }
        }

        savedPosition = getLongSafely("movie_progress_$movieId")
        savedDuration = getLongSafely("movie_duration_$movieId")

        viewModel.loadMovieDetails(movieId)
    }

    val canResume = savedPosition > 0L &&
            (savedDuration <= 0L || savedPosition < savedDuration - 5000L)

    BackHandler {
        onBackClick()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MovieDetailsBackground)
    ) {
        when {
            isLoading && details == null -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = MovieDetailsAccent
                )
            }

            error != null && details == null -> {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = error ?: "Unable to load movie details",
                        color = Color.White,
                        fontSize = 17.sp
                    )

                    Button(
                        onClick = {
                            viewModel.loadMovieDetails(movieId)
                        }
                    ) {
                        Text("Retry")
                    }

                    TextButton(onClick = onBackClick) {
                        Text(
                            "Back",
                            color = MovieDetailsAccent
                        )
                    }
                }
            }

            details != null -> {
                val movie = details!!

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {

                    // HERO BACKDROP
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(410.dp)
                    ) {
                        val imagePath =
                            movie.backdrop_path ?: movie.poster_path

                        if (imagePath != null) {
                            AsyncImage(
                                model = "https://image.tmdb.org/t/p/original$imagePath",
                                contentDescription = movie.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.35f),
                                            Color.Transparent,
                                            MovieDetailsBackground.copy(alpha = 0.65f),
                                            MovieDetailsBackground
                                        )
                                    )
                                )
                        )

                        TextButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(16.dp)
                        ) {
                            Text(
                                "‹  Back",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Text(
                                "MOVIE",
                                color = MovieDetailsAccent,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.sp,
                                fontSize = 14.sp
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                movie.title ?: "Untitled Movie",
                                color = Color.White,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 40.sp
                            )
                        }
                    }

                    // MOVIE INFORMATION
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 24.dp,
                                vertical = 18.dp
                            ),
                        verticalArrangement = Arrangement.spacedBy(17.dp)
                    ) {

                        // RATING AND RELEASE INFORMATION
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InfoChip(
                                text = "★ ${
                                    String.format("%.1f", movie.vote_average)
                                } / 10",
                                highlighted = true
                            )

                            InfoChip(
                                text = movie.release_date
                                    ?.takeIf { it.isNotBlank() }
                                    ?: "Release date unavailable"
                            )
                        }

                        // RUNTIME
                        movie.runtime?.let { runtime ->
                            if (runtime > 0) {
                                InfoChip(
                                    text = formatMovieRuntime(runtime)
                                )
                            }
                        }

                        // GENRES
                        val genres = movie.genres
                            .orEmpty()
                            .joinToString("  •  ") { it.name }

                        if (genres.isNotBlank()) {
                            Text(
                                text = genres,
                                color = MovieDetailsAccent,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // OVERVIEW
                        Text(
                            text = "Overview",
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = movie.overview
                                ?.takeIf { it.isNotBlank() }
                                ?: "No description is available.",
                            color = Color.LightGray,
                            fontSize = 16.sp,
                            lineHeight = 25.sp
                        )

                        // ACTION BUTTONS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MovieFocusButton(
                                text = if (canResume) "▶ Resume" else "▶ Play",
                                modifier = Modifier.weight(1f),
                                primary = true,
                                onClick = onPlayClick
                            )

                            MovieFocusButton(
                                text = "Trailer",
                                modifier = Modifier.weight(1f),
                                primary = false,
                                onClick = onTrailerClick
                            )

                            MovieFocusButton(
                                text = if (isSaved) "✓ My List" else "+ My List",
                                modifier = Modifier.weight(1f),
                                primary = false,
                                onClick = onToggleWatchlist
                            )
                        }
                    }

                    // TOP CAST
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 12.dp)
                    ) {
                        Text(
                            text = "Top Cast",
                            modifier = Modifier.padding(
                                horizontal = 24.dp,
                                vertical = 12.dp
                            ),
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        when {
                            isLoadingCredits && movieCast.isEmpty() -> {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(24.dp)
                                        .size(28.dp),
                                    color = MovieDetailsAccent
                                )
                            }

                            movieCast.isEmpty() -> {
                                Text(
                                    text = "Cast information is not available.",
                                    modifier = Modifier.padding(
                                        horizontal = 24.dp,
                                        vertical = 8.dp
                                    ),
                                    color = Color.LightGray
                                )
                            }

                            else -> {
                                LazyRow(
                                    contentPadding = PaddingValues(
                                        horizontal = 24.dp
                                    ),
                                    horizontalArrangement =
                                        Arrangement.spacedBy(16.dp)
                                ) {
                                    items(
                                        items = movieCast.take(20),
                                        key = { it.id }
                                    ) { actor ->
                                        CastMemberCard(
                                            name = actor.name,
                                            character = actor.character,
                                            profilePath = actor.profilePath
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // CREW INFORMATION
                    val directors = movieCrew
                        .filter {
                            it.job.equals("Director", ignoreCase = true)
                        }
                        .distinctBy { it.id }

                    val writers = movieCrew
                        .filter {
                            it.job.equals("Writer", ignoreCase = true) ||
                                    it.job.equals("Screenplay", ignoreCase = true) ||
                                    it.job.equals("Story", ignoreCase = true)
                        }
                        .distinctBy { it.id to it.job }

                    val producers = movieCrew
                        .filter {
                            it.job.equals("Producer", ignoreCase = true) ||
                                    it.job.equals("Executive Producer", ignoreCase = true)
                        }
                        .distinctBy { it.id to it.job }

                    if (
                        directors.isNotEmpty() ||
                        writers.isNotEmpty() ||
                        producers.isNotEmpty()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = 12.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Crew",
                                color = Color.White,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold
                            )

                            if (directors.isNotEmpty()) {
                                CrewCreditRow(
                                    role = "Director",
                                    names = directors.joinToString {
                                        it.name
                                    }
                                )
                            }

                            if (writers.isNotEmpty()) {
                                CrewCreditRow(
                                    role = "Writers",
                                    names = writers.joinToString {
                                        it.name
                                    }
                                )
                            }

                            if (producers.isNotEmpty()) {
                                CrewCreditRow(
                                    role = "Producers",
                                    names = producers.joinToString {
                                        it.name
                                    }
                                )
                            }
                        }
                    }

                    // SIMILAR MOVIES
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = 12.dp,
                                bottom = 30.dp
                            )
                    ) {
                        Text(
                            text = "Similar Movies",
                            modifier = Modifier.padding(
                                horizontal = 24.dp,
                                vertical = 12.dp
                            ),
                            color = Color.White,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold
                        )

                        when {
                            isLoadingSimilar && similarMovies.isEmpty() -> {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(24.dp)
                                        .size(28.dp),
                                    color = MovieDetailsAccent
                                )
                            }

                            similarMovies.isEmpty() -> {
                                Text(
                                    text = "No similar movies are available.",
                                    modifier = Modifier.padding(
                                        horizontal = 24.dp,
                                        vertical = 8.dp
                                    ),
                                    color = Color.LightGray
                                )
                            }

                            else -> {
                                LazyRow(
                                    contentPadding = PaddingValues(
                                        horizontal = 24.dp
                                    ),
                                    horizontalArrangement =
                                        Arrangement.spacedBy(16.dp)
                                ) {
                                    items(
                                        items = similarMovies,
                                        key = { it.id }
                                    ) { similarMovie ->
                                        SimilarMovieCard(
                                            movie = similarMovie,
                                            onClick = {
                                                onSimilarMovieClick(similarMovie)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CastMemberCard(
    name: String,
    character: String?,
    profilePath: String?
) {
    Column(
        modifier = Modifier.width(125.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(
                width = 115.dp,
                height = 145.dp
            ),
            shape = RoundedCornerShape(12.dp),
            color = MovieDetailsCard
        ) {
            if (profilePath != null) {
                AsyncImage(
                    model = "https://image.tmdb.org/t/p/w185$profilePath",
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MovieDetailsCard),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = name.take(1).uppercase(),
                        color = MovieDetailsAccent,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(9.dp))

        Text(
            text = name,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2
        )

        Text(
            text = character ?: "Cast",
            color = Color.LightGray,
            fontSize = 12.sp,
            maxLines = 2
        )
    }
}

@Composable
private fun CrewCreditRow(
    role: String,
    names: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MovieDetailsCard,
                RoundedCornerShape(10.dp)
            )
            .padding(14.dp)
    ) {
        Text(
            text = role,
            color = MovieDetailsAccent,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(Modifier.height(5.dp))

        Text(
            text = names,
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun InfoChip(
    text: String,
    highlighted: Boolean = false
) {
    Surface(
        color = if (highlighted) {
            MovieDetailsAccent.copy(alpha = 0.18f)
        } else {
            MovieDetailsCard
        },
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (highlighted) MovieDetailsAccent else Color.Transparent
        )
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 9.dp
            ),
            color = if (highlighted) {
                MovieDetailsFocused
            } else {
                Color.LightGray
            },
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatMovieRuntime(minutes: Int): String {
    val hours = minutes / 60
    val remainingMinutes = minutes % 60

    return if (hours > 0) {
        "${hours}h ${remainingMinutes}m"
    } else {
        "${remainingMinutes}m"
    }
}

@Composable
private fun MovieFocusButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        label = "movieButtonScale"
    )

    val backgroundColor = if (isFocused) {
        MovieDetailsFocused
    } else {
        MovieDetailsCard
    }

    val contentColor = if (isFocused) {
        Color.Black
    } else {
        Color.White
    }

    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 52.dp)
            .onFocusChanged {
                isFocused = it.isFocused
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isFocused) 12.dp else 0.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = MovieDetailsFocused,
                spotColor = MovieDetailsFocused
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) {
                    Color.White
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(12.dp)
            ),
        contentPadding = PaddingValues(
            horizontal = 6.dp,
            vertical = 10.dp
        ),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            contentColor = contentColor
        )
    ) {
        Text(
            text = text,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun SimilarMovieCard(
    movie: Movie,
    onClick: () -> Unit
) {
    var isFocused by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.08f else 1f,
        label = "similarMovieScale"
    )

    Card(
        onClick = onClick,
        modifier = Modifier
            .width(145.dp)
            .height(195.dp)
            .onFocusChanged {
                isFocused = it.isFocused
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (isFocused) 1f else 0.88f
            }
            .shadow(
                elevation = if (isFocused) 16.dp else 2.dp,
                shape = RoundedCornerShape(10.dp),
                ambientColor = MovieDetailsFocused,
                spotColor = MovieDetailsFocused
            )
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) {
                    MovieDetailsFocused
                } else {
                    Color.Transparent
                },
                shape = RoundedCornerShape(10.dp)
            ),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) {
                MovieDetailsFocused
            } else {
                MovieDetailsCard
            }
        )
    ) {
        AsyncImage(
            model = movie.poster_path?.let {
                "https://image.tmdb.org/t/p/w500$it"
            },
            contentDescription = movie.title ?: movie.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}
