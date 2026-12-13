
package com.example.myapplication.ui.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.myapplication.data.model.Movie
import com.example.myapplication.ui.player.VideoPlayerScreen
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private val Background = Color(0xFF07111F)
private val CardColor = Color(0xFF17263A)
private val Accent = Color(0xFF00A8E1)
private val FocusBorder = Color(0xFF35AFC5)

private const val SAMPLE_VIDEO_URL =
    "https://samplelib.com/mp4/sample-30s.mp4"

private const val RECENT_PREFS = "recently_watched_movies"
private const val RECENT_KEY = "recent_movies"

private const val WATCHLIST_PREFS = "my_watchlist"
private const val WATCHLIST_KEY = "saved_items"

private val PosterShape = RoundedCornerShape(12.dp)

private data class RecentWatched(
    val id: Int,
    val title: String,
    val posterPath: String?,
    val rating: Double
)

private data class SavedWatchItem(
    val id: Int,
    val type: String,
    val title: String,
    val posterPath: String?,
    val backdropPath: String?,
    val overview: String?,
    val rating: Double,
    val releaseDate: String?
)

private fun loadRecentlyWatched(context: Context): List<RecentWatched> {

    val data = context.getSharedPreferences(
        RECENT_PREFS,
        Context.MODE_PRIVATE
    ).getString(RECENT_KEY, null) ?: return emptyList()

    return try {
        val array = JSONArray(data)

        List(array.length()) { index ->
            val item = array.getJSONObject(index)

            RecentWatched(
                id = item.getInt("id"),
                title = item.getString("title"),
                posterPath = item.optString("posterPath")
                    .takeIf { it.isNotBlank() && it != "null" },
                rating = item.optDouble("rating", 0.0)
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveRecentlyWatched(
    context: Context,
    movies: List<RecentWatched>
) {
    val array = JSONArray()

    movies.forEach { movie ->
        array.put(JSONObject().apply {
            put("id", movie.id)
            put("title", movie.title)
            put("posterPath", movie.posterPath)
            put("rating", movie.rating)
        })
    }

    context.getSharedPreferences(
        RECENT_PREFS,
        Context.MODE_PRIVATE
    ).edit()
        .putString(RECENT_KEY, array.toString())
        .apply()
}

private fun loadWatchlist(context: Context): List<SavedWatchItem> {

    val data = context.getSharedPreferences(
        WATCHLIST_PREFS,
        Context.MODE_PRIVATE
    ).getString(WATCHLIST_KEY, null) ?: return emptyList()

    return try {
        val array = JSONArray(data)

        List(array.length()) { index ->
            val item = array.getJSONObject(index)

            SavedWatchItem(
                id = item.getInt("id"),
                type = item.optString("type", "movie"),
                title = item.optString("title", "Untitled"),
                posterPath = item.optString("posterPath")
                    .takeIf { it.isNotBlank() && it != "null" },
                backdropPath = item.optString("backdropPath")
                    .takeIf { it.isNotBlank() && it != "null" },
                overview = item.optString("overview")
                    .takeIf { it.isNotBlank() && it != "null" },
                rating = item.optDouble("rating", 0.0),
                releaseDate = item.optString("releaseDate")
                    .takeIf { it.isNotBlank() && it != "null" }
            )
        }
    } catch (_: Exception) {
        emptyList()
    }
}

private fun saveWatchlist(
    context: Context,
    items: List<SavedWatchItem>
) {
    val array = JSONArray()

    items.forEach { saved ->
        array.put(JSONObject().apply {
            put("id", saved.id)
            put("type", saved.type)
            put("title", saved.title)
            put("posterPath", saved.posterPath)
            put("backdropPath", saved.backdropPath)
            put("overview", saved.overview)
            put("rating", saved.rating)
            put("releaseDate", saved.releaseDate)
        })
    }

    context.getSharedPreferences(
        WATCHLIST_PREFS,
        Context.MODE_PRIVATE
    ).edit()
        .putString(WATCHLIST_KEY, array.toString())
        .apply()
}

private fun Movie.toSavedItem(type: String): SavedWatchItem {
    return SavedWatchItem(
        id = id,
        type = type,
        title = title ?: name ?: "Untitled",
        posterPath = poster_path,
        backdropPath = backdrop_path,
        overview = overview,
        rating = vote_average,
        releaseDate = release_date ?: first_air_date
    )
}

private fun SavedWatchItem.toMovie(): Movie {
    return Movie(
        id = id,
        title = if (type == "movie") title else null,
        name = if (type == "tv") title else null,
        overview = overview,
        poster_path = posterPath,
        backdrop_path = backdropPath,
        vote_average = rating,
        release_date = if (type == "movie") releaseDate else null,
        first_air_date = if (type == "tv") releaseDate else null
    )
}

@Composable
fun HomeScreen(
    movieViewModel: MovieViewModel = viewModel(),
    currentProfileName: String = "Profile",
    currentProfileColor: Color = Accent
) {

    val context = LocalContext.current

    val activeProfileName = currentProfileName
    val activeProfileColor = currentProfileColor

    var showExitDialog by remember { mutableStateOf(false) }

    var selectedTab by remember { mutableStateOf("Home") }

    // Navigation focus requesters
    val homeFocusRequester = remember { FocusRequester() }
    val moviesFocusRequester = remember { FocusRequester() }
    val tvFocusRequester = remember { FocusRequester() }
    val myListFocusRequester = remember { FocusRequester() }
    val searchTabFocusRequester = remember { FocusRequester() }

    // Separate requester for the Search input field
    val searchInputFocusRequester = remember { FocusRequester() }

    val homeListState = rememberLazyListState()

    var searchQuery by remember { mutableStateOf("") }

    // Search results from MovieViewModel
    val searchMovies by movieViewModel.searchMovies.collectAsState()
    val searchTvShows by movieViewModel.searchTvShows.collectAsState()
    val isSearchLoading by movieViewModel.isSearchLoading.collectAsState()
    val searchError by movieViewModel.searchError.collectAsState()

    LaunchedEffect(Unit) {
        homeFocusRequester.requestFocus()
    }

    LaunchedEffect(selectedTab) {
        homeListState.scrollToItem(0)
    }

    // Focus the Search input when entering Search tab
    LaunchedEffect(selectedTab) {
        if (selectedTab == "Search") {
            delay(200)
            searchInputFocusRequester.requestFocus()
        }
    }

    // Debounced TMDB search
    LaunchedEffect(searchQuery, selectedTab) {
        if (selectedTab == "Search") {
            delay(450)
            movieViewModel.searchContent(searchQuery)
        }
    }

    var selectedMovieId by remember { mutableStateOf<Int?>(null) }
    var selectedMovie by remember { mutableStateOf<Movie?>(null) }
    var selectedMediaType by remember { mutableStateOf("movie") }

    var isNativePlayerScreen by remember { mutableStateOf(false) }
    var isTrailerPlayback by remember { mutableStateOf(false) }

    var selectedPlayerId by remember { mutableIntStateOf(0) }

    var selectedPlaybackUrl by remember {
        mutableStateOf(SAMPLE_VIDEO_URL)
    }

    var recentlyWatched by remember(context) {
        mutableStateOf(loadRecentlyWatched(context))
    }

    var watchlist by remember(context) {
        mutableStateOf(loadWatchlist(context))
    }

    val trendingMovies by movieViewModel.trendingMovies.collectAsState()
    val trendingTvShows by movieViewModel.trendingTvShows.collectAsState()

    val popularMovies by movieViewModel.popularMovies.collectAsState()
    val popularTvShows by movieViewModel.popularTvShows.collectAsState()

    val top10Movies by movieViewModel.top10Movies.collectAsState()
    val top10TvShows by movieViewModel.top10TvShows.collectAsState()

    val topRatedMovies by movieViewModel.topRatedMovies.collectAsState()
    val topRatedTvShows by movieViewModel.topRatedTvShows.collectAsState()

    val upcomingMovies by movieViewModel.upcomingMovies.collectAsState()
    val airingTodayTvShows by movieViewModel.airingTodayTvShows.collectAsState()
    val onTheAirTvShows by movieViewModel.onTheAirTvShows.collectAsState()

    val isLoading by movieViewModel.isLoading.collectAsState()
    val error by movieViewModel.error.collectAsState()

    val featuredMovies = trendingMovies.take(10)

    var featuredIndex by remember {
        mutableIntStateOf(0)
    }

    LaunchedEffect(featuredMovies) {
        featuredIndex = 0

        if (featuredMovies.isNotEmpty()) {
            while (true) {
                delay(3000)
                featuredIndex =
                    (featuredIndex + 1) % featuredMovies.size
            }
        }
    }

    val featuredMovie = featuredMovies.getOrNull(featuredIndex)

    LaunchedEffect(Unit) {
        movieViewModel.loadAllHomeSections()
    }

    fun openMovie(movie: Movie) {
        selectedMovie = movie
        selectedMovieId = movie.id
        selectedMediaType = "movie"
    }

    fun openTvShow(show: Movie) {
        selectedMovie = show
        selectedMovieId = show.id
        selectedMediaType = "tv"
    }

    fun startPlayback(
        contentId: Int,
        url: String = SAMPLE_VIDEO_URL,
        isTrailer: Boolean = false
    ) {
        selectedPlayerId = contentId
        selectedPlaybackUrl = url
        isTrailerPlayback = isTrailer
        isNativePlayerScreen = true
    }

    fun addToRecentlyWatched(movie: Movie) {
        val item = RecentWatched(
            id = movie.id,
            title = movie.title ?: movie.name ?: "Untitled",
            posterPath = movie.poster_path,
            rating = movie.vote_average
        )

        recentlyWatched = (
                listOf(item) +
                        recentlyWatched.filter { it.id != movie.id }
                ).take(10)

        saveRecentlyWatched(context, recentlyWatched)
    }

    fun toggleWatchlist(movie: Movie, type: String) {
        val newItem = movie.toSavedItem(type)

        val existing = watchlist.any {
            it.id == newItem.id && it.type == type
        }

        watchlist = if (existing) {
            watchlist.filterNot {
                it.id == newItem.id && it.type == type
            }
        } else {
            listOf(newItem) + watchlist
        }

        saveWatchlist(context, watchlist)
    }

    fun toggleSelectedWatchlist() {
        selectedMovie?.let {
            toggleWatchlist(it, selectedMediaType)
        }
    }

    val selectedIsSaved = watchlist.any {
        it.id == selectedMovieId && it.type == selectedMediaType
    }

    // Back from Search returns to Home.
    // Back from other main tabs shows the exit confirmation.
    BackHandler(
        enabled = !isNativePlayerScreen && selectedMovieId == null
    ) {
        if (selectedTab == "Search") {
            selectedTab = "Home"
        } else {
            showExitDialog = true
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = {
                showExitDialog = false
            },
            title = {
                Text(
                    text = "Exit Android TV Application?",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to exit the application?",
                    color = Color.LightGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false

                        var currentContext: Context = context

                        while (currentContext is ContextWrapper) {
                            if (currentContext is Activity) {
                                currentContext.finish()
                                break
                            }

                            currentContext = currentContext.baseContext
                        }
                    }
                ) {
                    Text("Exit", color = Accent)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                    }
                ) {
                    Text("Stay in App", color = Color.White)
                }
            },
            containerColor = Color(0xFF14263A),
            titleContentColor = Color.White,
            textContentColor = Color.LightGray
        )
    }

    if (isNativePlayerScreen) {

        BackHandler {
            isNativePlayerScreen = false
        }

        VideoPlayerScreen(
            movieId = selectedPlayerId,
            videoUrl = selectedPlaybackUrl,
            savePlaybackProgress = !isTrailerPlayback,
            onBackClick = {
                isNativePlayerScreen = false
            }
        )

        return
    }

    if (selectedMovieId != null && selectedMediaType == "tv") {

        val currentShowId = selectedMovieId!!

        TvDetailsScreen(
            seriesId = currentShowId,
            isSaved = selectedIsSaved,
            onToggleWatchlist = ::toggleSelectedWatchlist,
            onBackClick = {
                selectedMovieId = null
                selectedMovie = null
            },
            onPlayClick = {
                startPlayback(
                    contentId = "tv_$currentShowId".hashCode(),
                    url = SAMPLE_VIDEO_URL,
                    isTrailer = false
                )
            },
            onTrailerClick = {
                startPlayback(
                    contentId = "tv_${currentShowId}_trailer".hashCode(),
                    url = SAMPLE_VIDEO_URL,
                    isTrailer = true
                )
            },
            onEpisodePlayClick = { seasonNumber, episodeNumber ->
                val episodePlaybackId =
                    "tv_${currentShowId}_season_${seasonNumber}_episode_${episodeNumber}"
                        .hashCode()

                startPlayback(
                    contentId = episodePlaybackId,
                    url = SAMPLE_VIDEO_URL,
                    isTrailer = false
                )
            },
            episodeVideoUrls = emptyMap()
        )

        return
    }

    if (selectedMovieId != null && selectedMediaType == "movie") {

        MovieDetailsScreen(
            movieId = selectedMovieId!!,
            isSaved = selectedIsSaved,
            onToggleWatchlist = ::toggleSelectedWatchlist,
            onPlayClick = {
                selectedMovie?.let {
                    addToRecentlyWatched(it)
                }

                startPlayback(
                    contentId = selectedMovieId!!,
                    url = SAMPLE_VIDEO_URL,
                    isTrailer = false
                )
            },
            onTrailerClick = {
                startPlayback(
                    contentId = selectedMovieId!!,
                    url = SAMPLE_VIDEO_URL,
                    isTrailer = true
                )
            },
            onSimilarMovieClick = { similarMovie ->
                selectedMovie = similarMovie
                selectedMovieId = similarMovie.id
                selectedMediaType = "movie"
            },
            onBackClick = {
                selectedMovieId = null
                selectedMovie = null
            }
        )

        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {

        val isMobile = maxWidth < 600.dp

        val pagePadding = if (isMobile) 16.dp else 32.dp
        val posterWidth = if (isMobile) 125.dp else 190.dp
        val posterHeight = if (isMobile) 185.dp else 255.dp

        LazyColumn(
            state = homeListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = pagePadding,
                end = pagePadding,
                top = pagePadding,
                bottom = 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {

            // Header and navigation
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "ANDROID TV",
                        color = Accent,
                        fontSize = if (isMobile) 21.sp else 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusGroup(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        FocusTabButton(
                            text = "Home",
                            selected = selectedTab == "Home",
                            focusRequester = homeFocusRequester,
                            left = searchTabFocusRequester,
                            right = moviesFocusRequester,
                            onClick = {
                                selectedTab = "Home"
                            }
                        )

                        FocusTabButton(
                            text = "Movies",
                            selected = selectedTab == "Movies",
                            focusRequester = moviesFocusRequester,
                            left = homeFocusRequester,
                            right = tvFocusRequester,
                            onClick = {
                                selectedTab = "Movies"
                            }
                        )

                        FocusTabButton(
                            text = "TV Shows",
                            selected = selectedTab == "TV Shows",
                            focusRequester = tvFocusRequester,
                            left = moviesFocusRequester,
                            right = myListFocusRequester,
                            onClick = {
                                selectedTab = "TV Shows"
                            }
                        )

                        FocusTabButton(
                            text = "My List",
                            selected = selectedTab == "My List",
                            focusRequester = myListFocusRequester,
                            left = tvFocusRequester,
                            right = searchTabFocusRequester,
                            onClick = {
                                selectedTab = "My List"
                            }
                        )

                        FocusTabButton(
                            text = "Search",
                            selected = selectedTab == "Search",
                            focusRequester = searchTabFocusRequester,
                            left = myListFocusRequester,
                            right = homeFocusRequester,
                            onClick = {
                                selectedTab = "Search"
                            }
                        )
                    }
                }
            }

            // Featured banner
            if (selectedTab == "Home" || selectedTab == "Movies") {
                item {
                    if (featuredMovie != null) {
                        FeaturedMovieBanner(
                            movie = featuredMovie,
                            isMobile = isMobile,
                            onPlayClick = {
                                openMovie(featuredMovie)
                            },
                            onMoreInfoClick = {
                                openMovie(featuredMovie)
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (isMobile) 300.dp else 480.dp)
                                .background(CardColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(color = Accent)
                            } else {
                                Text(
                                    "Featured movies will appear here",
                                    color = Color.LightGray
                                )
                            }
                        }
                    }
                }
            }

            // Recently watched
            if (selectedTab == "Home" && recentlyWatched.isNotEmpty()) {
                item {
                    RecentlyWatchedSection(
                        movies = recentlyWatched,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = { recent ->

                            val matching = (
                                    trendingMovies +
                                            popularMovies +
                                            top10Movies +
                                            topRatedMovies +
                                            upcomingMovies
                                    ).firstOrNull {
                                    it.id == recent.id
                                }

                            val movie = matching ?: Movie(
                                id = recent.id,
                                title = recent.title,
                                poster_path = recent.posterPath,
                                vote_average = recent.rating
                            )

                            openMovie(movie)
                        }
                    )
                }
            }

            // Home loading
            if (isLoading &&
                (selectedTab == "Home" ||
                        selectedTab == "Movies" ||
                        selectedTab == "TV Shows")
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Accent,
                            modifier = Modifier.size(24.dp)
                        )

                        Text(
                            "Loading content...",
                            color = Color.LightGray
                        )
                    }
                }
            }

            if (error != null &&
                (selectedTab == "Home" ||
                        selectedTab == "Movies" ||
                        selectedTab == "TV Shows")
            ) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            error ?: "Unable to load content",
                            color = Color.Red
                        )

                        Button(
                            onClick = {
                                movieViewModel.loadAllHomeSections()
                            }
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }

            // Movie sections
            if (selectedTab == "Home" || selectedTab == "Movies") {

                item {
                    MovieSection(
                        title = "Trending Movies",
                        movies = trendingMovies,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openMovie,
                        onLoadMore = {
                            movieViewModel.loadNextPage("trendingMovies")
                        }
                    )
                }

                item {
                    MovieSection(
                        title = "Popular Movies",
                        movies = popularMovies,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openMovie,
                        onLoadMore = {
                            movieViewModel.loadNextPage("popularMovies")
                        }
                    )
                }

                item {
                    MovieSection(
                        title = "Top 10 Movies",
                        movies = top10Movies,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openMovie
                    )
                }

                item {
                    MovieSection(
                        title = "Top Rated Movies",
                        movies = topRatedMovies,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openMovie,
                        onLoadMore = {
                            movieViewModel.loadNextPage("topRatedMovies")
                        }
                    )
                }

                item {
                    MovieSection(
                        title = "Upcoming Movies",
                        movies = upcomingMovies,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openMovie,
                        onLoadMore = {
                            movieViewModel.loadNextPage("upcomingMovies")
                        }
                    )
                }
            }

            // TV sections
            if (selectedTab == "Home" || selectedTab == "TV Shows") {

                item {
                    MovieSection(
                        title = "Trending TV Shows",
                        movies = trendingTvShows,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openTvShow,
                        onLoadMore = {
                            movieViewModel.loadNextPage("trendingTv")
                        }
                    )
                }

                item {
                    MovieSection(
                        title = "Popular TV Shows",
                        movies = popularTvShows,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openTvShow,
                        onLoadMore = {
                            movieViewModel.loadNextPage("popularTv")
                        }
                    )
                }

                item {
                    MovieSection(
                        title = "Top 10 TV Shows",
                        movies = top10TvShows,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openTvShow
                    )
                }

                item {
                    MovieSection(
                        title = "Top Rated TV Shows",
                        movies = topRatedTvShows,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openTvShow,
                        onLoadMore = {
                            movieViewModel.loadNextPage("topRatedTv")
                        }
                    )
                }

                item {
                    MovieSection(
                        title = "Airing Today",
                        movies = airingTodayTvShows,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openTvShow,
                        onLoadMore = {
                            movieViewModel.loadNextPage("airingTodayTv")
                        }
                    )
                }

                item {
                    MovieSection(
                        title = "On The Air",
                        movies = onTheAirTvShows,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openTvShow,
                        onLoadMore = {
                            movieViewModel.loadNextPage("onTheAirTv")
                        }
                    )
                }
            }

            // My List
            if (selectedTab == "My List") {
                item {
                    MyListSection(
                        savedItems = watchlist,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onRemove = { item ->

                            watchlist = watchlist.filterNot {
                                it.id == item.id && it.type == item.type
                            }

                            saveWatchlist(context, watchlist)
                        },
                        onItemClick = { item ->
                            selectedMovie = item.toMovie()
                            selectedMovieId = item.id
                            selectedMediaType = item.type
                        }
                    )
                }
            }

            // Search
            if (selectedTab == "Search") {
                item {
                    SearchScreenContent(
                        query = searchQuery,
                        onQueryChange = {
                            searchQuery = it
                        },
                        searchFocusRequester = searchInputFocusRequester,
                        movies = searchMovies,
                        tvShows = searchTvShows,
                        isLoading = isSearchLoading,
                        error = searchError,
                        posterWidth = posterWidth,
                        posterHeight = posterHeight,
                        onMovieClick = ::openMovie,
                        onTvShowClick = ::openTvShow
                    )
                }
            }
        }

        // Active profile badge
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(
                    top = if (isMobile) 12.dp else 28.dp,
                    end = pagePadding
                )
                .clip(RoundedCornerShape(30.dp))
                .background(CardColor)
                .border(
                    width = 1.dp,
                    color = activeProfileColor,
                    shape = RoundedCornerShape(30.dp)
                )
                .padding(
                    horizontal = 12.dp,
                    vertical = 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(activeProfileColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = activeProfileName
                        .firstOrNull()
                        ?.uppercase() ?: "P",
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = activeProfileName,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FocusTabButton(
    text: String,
    selected: Boolean,
    focusRequester: FocusRequester,
    left: FocusRequester,
    right: FocusRequester,
    onClick: () -> Unit
) {

    var focused by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (focused) 1.04f else 1f,
        label = "tabScale"
    )

    Button(
        onClick = onClick,
        modifier = Modifier
            .focusRequester(focusRequester)
            .focusProperties {
                this.left = left
                this.right = right
            }
            .onFocusChanged {
                focused = it.isFocused
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (focused) {
                    Modifier.border(
                        width = 2.dp,
                        color = FocusBorder,
                        shape = RoundedCornerShape(50)
                    )
                } else {
                    Modifier
                }
            ),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (focused || selected) FocusBorder else CardColor,
            contentColor = Color.White
        )
    ) {
        Text(
            text = text,
            color = Color.White,
            fontWeight = if (focused || selected) {
                FontWeight.Bold
            } else {
                FontWeight.Medium
            }
        )
    }
}

@Composable
private fun FeaturedMovieBanner(
    movie: Movie,
    isMobile: Boolean,
    onPlayClick: () -> Unit,
    onMoreInfoClick: () -> Unit
) {

    val imagePath = movie.backdrop_path ?: movie.poster_path

    val imageUrl = imagePath?.let {
        "https://image.tmdb.org/t/p/original$it"
    }

    var playFocused by remember { mutableStateOf(false) }
    var infoFocused by remember { mutableStateOf(false) }

    val playScale by animateFloatAsState(
        targetValue = if (playFocused) 1.04f else 1f,
        label = "featuredPlayScale"
    )

    val infoScale by animateFloatAsState(
        targetValue = if (infoFocused) 1.04f else 1f,
        label = "featuredInfoScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isMobile) 430.dp else 480.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(CardColor)
    ) {

        Crossfade(
            targetState = imageUrl,
            label = "featuredBackdrop"
        ) { url ->
            if (url != null) {
                AsyncImage(
                    model = url,
                    contentDescription = movie.title ?: movie.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color(0xFF07111F),
                            Color(0xDD07111F),
                            Color(0x8807111F),
                            Color.Transparent
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0x3307111F),
                            Color(0xEE07111F)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(if (isMobile) 0.98f else 0.72f)
                .padding(
                    start = if (isMobile) 16.dp else 32.dp,
                    end = 16.dp,
                    bottom = 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                "NOW TRENDING",
                color = Accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Text(
                movie.title ?: movie.name ?: "Featured Movie",
                color = Color.White,
                fontSize = if (isMobile) 27.sp else 38.sp,
                fontWeight = FontWeight.ExtraBold,
                lineHeight = if (isMobile) 33.sp else 45.sp,
                maxLines = 2
            )

            Text(
                movie.overview?.takeIf { it.isNotBlank() }
                    ?: "Discover this movie and explore its details.",
                color = Color.White,
                fontSize = if (isMobile) 13.sp else 16.sp,
                lineHeight = 22.sp,
                maxLines = if (isMobile) 3 else 4
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Button(
                    onClick = onPlayClick,
                    modifier = Modifier
                        .onFocusChanged {
                            playFocused = it.isFocused
                        }
                        .graphicsLayer {
                            scaleX = playScale
                            scaleY = playScale
                        }
                        .then(
                            if (playFocused) {
                                Modifier.border(
                                    2.dp,
                                    FocusBorder,
                                    RoundedCornerShape(50)
                                )
                            } else {
                                Modifier
                            }
                        ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playFocused) FocusBorder else CardColor,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        "▶ Details / Play",
                        fontWeight = if (playFocused) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Medium
                        }
                    )
                }

                OutlinedButton(
                    onClick = onMoreInfoClick,
                    modifier = Modifier
                        .onFocusChanged {
                            infoFocused = it.isFocused
                        }
                        .graphicsLayer {
                            scaleX = infoScale
                            scaleY = infoScale
                        }
                        .then(
                            if (infoFocused) {
                                Modifier.border(
                                    2.dp,
                                    FocusBorder,
                                    RoundedCornerShape(50)
                                )
                            } else {
                                Modifier
                            }
                        ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (infoFocused) FocusBorder else CardColor,
                        contentColor = Color.White
                    )
                ) {
                    Text("More Info")
                }
            }
        }
    }
}

@Composable
private fun RecentlyWatchedSection(
    movies: List<RecentWatched>,
    posterWidth: Dp,
    posterHeight: Dp,
    onMovieClick: (RecentWatched) -> Unit
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            "Recently Watched",
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .focusGroup(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(
                horizontal = 14.dp,
                vertical = 16.dp
            )
        ) {

            items(
                movies,
                key = { it.id }
            ) { movie ->

                var focused by remember {
                    mutableStateOf(false)
                }

                val scale by animateFloatAsState(
                    targetValue = if (focused) 1.04f else 1f,
                    label = "recentPosterScale"
                )

                val url = movie.posterPath?.let {
                    "https://image.tmdb.org/t/p/w500$it"
                }

                Card(
                    onClick = {
                        onMovieClick(movie)
                    },
                    modifier = Modifier
                        .width(posterWidth)
                        .onFocusChanged {
                            focused = it.isFocused
                        }
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .then(
                            if (focused) {
                                Modifier.border(
                                    2.dp,
                                    FocusBorder,
                                    PosterShape
                                )
                            } else {
                                Modifier
                            }
                        ),
                    shape = PosterShape,
                    colors = CardDefaults.cardColors(
                        containerColor = CardColor
                    )
                ) {

                    if (url != null) {
                        AsyncImage(
                            model = url,
                            contentDescription = movie.title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(posterHeight),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(posterHeight),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "No Poster Available",
                                color = Color.LightGray
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieSection(
    title: String,
    movies: List<Movie>,
    posterWidth: Dp,
    posterHeight: Dp,
    onMovieClick: (Movie) -> Unit,
    onLoadMore: (() -> Unit)? = null
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        Text(
            title,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        if (movies.isEmpty()) {

            Text(
                "No content available yet.",
                color = Color.LightGray
            )

        } else {

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(
                    horizontal = 14.dp,
                    vertical = 16.dp
                )
            ) {

                items(
                    items = movies.distinctBy { it.id },
                    key = { "${title}_${it.id}" }
                ) { movie ->

                    val itemTitle =
                        movie.title ?: movie.name ?: "Untitled"

                    val posterUrl = movie.poster_path?.let {
                        "https://image.tmdb.org/t/p/w500$it"
                    }

                    var focused by remember {
                        mutableStateOf(false)
                    }

                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.04f else 1f,
                        label = "moviePosterScale"
                    )

                    Card(
                        onClick = {
                            onMovieClick(movie)
                        },
                        modifier = Modifier
                            .width(posterWidth)
                            .onFocusChanged {
                                focused = it.isFocused
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .then(
                                if (focused) {
                                    Modifier.border(
                                        2.dp,
                                        FocusBorder,
                                        PosterShape
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        shape = PosterShape,
                        colors = CardDefaults.cardColors(
                            containerColor = CardColor
                        )
                    ) {

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(posterHeight),
                            contentAlignment = Alignment.Center
                        ) {

                            if (posterUrl != null) {
                                AsyncImage(
                                    model = posterUrl,
                                    contentDescription = "$itemTitle poster",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Text(
                                    "No Poster Available",
                                    color = Color.LightGray
                                )
                            }
                        }
                    }
                }
            }

            if (onLoadMore != null) {
                TextButton(
                    onClick = onLoadMore
                ) {
                    Text(
                        "Load More $title",
                        color = Accent
                    )
                }
            }
        }
    }
}

@Composable
private fun MyListSection(
    savedItems: List<SavedWatchItem>,
    posterWidth: Dp,
    posterHeight: Dp,
    onRemove: (SavedWatchItem) -> Unit,
    onItemClick: (SavedWatchItem) -> Unit
) {

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        Text(
            "My List",
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold
        )

        if (savedItems.isEmpty()) {

            Text(
                "Your list is empty. Open a movie or TV show and select Add to My List.",
                color = Color.LightGray,
                fontSize = 16.sp
            )

        } else {

            Text(
                "${savedItems.size} saved item(s)",
                color = Color.LightGray,
                fontSize = 14.sp
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(
                    horizontal = 14.dp,
                    vertical = 16.dp
                )
            ) {

                items(
                    savedItems,
                    key = { "${it.type}_${it.id}" }
                ) { item ->

                    var focused by remember {
                        mutableStateOf(false)
                    }

                    val scale by animateFloatAsState(
                        targetValue = if (focused) 1.04f else 1f,
                        label = "myListPosterScale"
                    )

                    Card(
                        onClick = {
                            onItemClick(item)
                        },
                        modifier = Modifier
                            .width(posterWidth)
                            .onFocusChanged {
                                focused = it.isFocused
                            }
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .then(
                                if (focused) {
                                    Modifier.border(
                                        2.dp,
                                        FocusBorder,
                                        PosterShape
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        shape = PosterShape,
                        colors = CardDefaults.cardColors(
                            containerColor = CardColor
                        )
                    ) {

                        Column {

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(posterHeight)
                            ) {

                                val url = item.posterPath?.let {
                                    "https://image.tmdb.org/t/p/w500$it"
                                }

                                if (url != null) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "${item.title} poster",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "No Poster Available",
                                            color = Color.LightGray
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(7.dp)
                                        .size(38.dp)
                                        .clickable {
                                            onRemove(item)
                                        },
                                    shape = RoundedCornerShape(50),
                                    color = Accent
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "×",
                                            color = Color.White,
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {

                                Text(
                                    item.title,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2
                                )

                                Text(
                                    if (item.type == "tv") "TV SHOW" else "MOVIE",
                                    color = Accent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// SEARCH SCREEN
@Composable
private fun SearchScreenContent(
    query: String,
    onQueryChange: (String) -> Unit,
    searchFocusRequester: FocusRequester,
    movies: List<Movie>,
    tvShows: List<Movie>,
    isLoading: Boolean,
    error: String?,
    posterWidth: Dp,
    posterHeight: Dp,
    onMovieClick: (Movie) -> Unit,
    onTvShowClick: (Movie) -> Unit
) {

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {

        Text(
            text = "Search Movies & TV Shows",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(searchFocusRequester),
            placeholder = {
                Text(
                    "Search movies and TV shows...",
                    color = Color.LightGray
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Accent,
                unfocusedBorderColor = Color.Gray,
                cursorColor = Accent,
                focusedContainerColor = CardColor,
                unfocusedContainerColor = CardColor,
                focusedPlaceholderColor = Color.LightGray,
                unfocusedPlaceholderColor = Color.LightGray
            )
        )

        if (query.isBlank()) {

            Text(
                text = "Enter a title to discover movies and TV shows.",
                color = Color.LightGray,
                fontSize = 16.sp
            )

        } else if (isLoading) {

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                CircularProgressIndicator(
                    color = Accent,
                    modifier = Modifier.size(25.dp)
                )

                Text(
                    "Searching TMDB...",
                    color = Color.LightGray
                )
            }
        }

        if (error != null) {
            Text(
                text = "Search failed: $error",
                color = Color.Red,
                fontSize = 15.sp
            )
        }

        if (query.isNotBlank() && !isLoading && error == null) {

            if (movies.isEmpty() && tvShows.isEmpty()) {
                Text(
                    text = "No results found for \"$query\".",
                    color = Color.LightGray,
                    fontSize = 16.sp
                )
            }

            if (movies.isNotEmpty()) {
                MovieSection(
                    title = "Movies",
                    movies = movies,
                    posterWidth = posterWidth,
                    posterHeight = posterHeight,
                    onMovieClick = onMovieClick
                )
            }

            if (tvShows.isNotEmpty()) {
                MovieSection(
                    title = "TV Shows",
                    movies = tvShows,
                    posterWidth = posterWidth,
                    posterHeight = posterHeight,
                    onMovieClick = onTvShowClick
                )
            }
        }
    }
}