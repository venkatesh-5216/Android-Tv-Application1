
package com.example.myapplication.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.Movie
import com.example.myapplication.data.repository.MovieRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MovieViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _trendingMovies = MutableStateFlow<List<Movie>>(emptyList())
    val trendingMovies: StateFlow<List<Movie>> = _trendingMovies

    private val _trendingTvShows = MutableStateFlow<List<Movie>>(emptyList())
    val trendingTvShows: StateFlow<List<Movie>> = _trendingTvShows

    private val _popularMovies = MutableStateFlow<List<Movie>>(emptyList())
    val popularMovies: StateFlow<List<Movie>> = _popularMovies

    private val _popularTvShows = MutableStateFlow<List<Movie>>(emptyList())
    val popularTvShows: StateFlow<List<Movie>> = _popularTvShows

    private val _top10Movies = MutableStateFlow<List<Movie>>(emptyList())
    val top10Movies: StateFlow<List<Movie>> = _top10Movies

    private val _top10TvShows = MutableStateFlow<List<Movie>>(emptyList())
    val top10TvShows: StateFlow<List<Movie>> = _top10TvShows

    private val _topRatedMovies = MutableStateFlow<List<Movie>>(emptyList())
    val topRatedMovies: StateFlow<List<Movie>> = _topRatedMovies

    private val _topRatedTvShows = MutableStateFlow<List<Movie>>(emptyList())
    val topRatedTvShows: StateFlow<List<Movie>> = _topRatedTvShows

    private val _upcomingMovies = MutableStateFlow<List<Movie>>(emptyList())
    val upcomingMovies: StateFlow<List<Movie>> = _upcomingMovies

    private val _airingTodayTvShows = MutableStateFlow<List<Movie>>(emptyList())
    val airingTodayTvShows: StateFlow<List<Movie>> = _airingTodayTvShows

    private val _onTheAirTvShows = MutableStateFlow<List<Movie>>(emptyList())
    val onTheAirTvShows: StateFlow<List<Movie>> = _onTheAirTvShows

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    // Search states
    private val _searchMovies = MutableStateFlow<List<Movie>>(emptyList())
    val searchMovies: StateFlow<List<Movie>> = _searchMovies

    private val _searchTvShows = MutableStateFlow<List<Movie>>(emptyList())
    val searchTvShows: StateFlow<List<Movie>> = _searchTvShows

    private val _isSearchLoading = MutableStateFlow(false)
    val isSearchLoading: StateFlow<Boolean> = _isSearchLoading

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError

    private var searchJob: Job? = null

    private val pageNumbers = mutableMapOf<String, Int>()
    private val loadingSections = mutableSetOf<String>()

    private fun loadSection(
        name: String,
        page: Int = 1,
        request: suspend (Int) -> List<Movie>,
        update: (List<Movie>) -> Unit
    ) {
        if (name in loadingSections) return

        loadingSections.add(name)
        _isLoading.value = true
        _error.value = null

        viewModelScope.launch {
            try {
                val result = request(page)

                update(
                    if (page == 1) {
                        result.distinctBy { it.id }
                    } else {
                        (currentList(name) + result).distinctBy { it.id }
                    }
                )

                pageNumbers[name] = page

                Log.d(
                    "MOVIE_DATA",
                    "$name loaded: ${result.size}, page $page"
                )
            } catch (e: Exception) {
                Log.e("MOVIE_DATA", "Failed to load $name", e)
                _error.value = e.message ?: "Unable to load $name"
            } finally {
                loadingSections.remove(name)
                _isLoading.value = loadingSections.isNotEmpty()
            }
        }
    }

    private fun currentList(name: String): List<Movie> {
        return when (name) {
            "trendingMovies" -> _trendingMovies.value
            "trendingTv" -> _trendingTvShows.value
            "popularMovies" -> _popularMovies.value
            "popularTv" -> _popularTvShows.value
            "top10Movies" -> _top10Movies.value
            "top10Tv" -> _top10TvShows.value
            "topRatedMovies" -> _topRatedMovies.value
            "topRatedTv" -> _topRatedTvShows.value
            "upcomingMovies" -> _upcomingMovies.value
            "airingTodayTv" -> _airingTodayTvShows.value
            "onTheAirTv" -> _onTheAirTvShows.value
            else -> emptyList()
        }
    }

    // Trending Movies
    fun loadTrendingMovies(page: Int = 1) =
        loadSection(
            "trendingMovies",
            page,
            { repository.getTrendingMovies(it).results },
            { _trendingMovies.value = it }
        )

    // Trending TV Shows
    fun loadTrendingTvShows(page: Int = 1) =
        loadSection(
            "trendingTv",
            page,
            { repository.getTrendingTvShows(it).results },
            { _trendingTvShows.value = it }
        )

    // Popular Movies
    fun loadPopularMovies(page: Int = 1) =
        loadSection(
            "popularMovies",
            page,
            { repository.getPopularMovies(it).results },
            { _popularMovies.value = it }
        )

    // Popular TV Shows
    fun loadPopularTvShows(page: Int = 1) =
        loadSection(
            "popularTv",
            page,
            { repository.getPopularTvShows(it).results },
            { _popularTvShows.value = it }
        )

    // Top 10 Movies
    fun loadTop10Movies(page: Int = 1) =
        loadSection(
            "top10Movies",
            page,
            { repository.getTopRatedMovies(it).results.take(10) },
            { _top10Movies.value = it.take(10) }
        )

    // Top 10 TV Shows
    fun loadTop10TvShows(page: Int = 1) =
        loadSection(
            "top10Tv",
            page,
            { repository.getTopRatedTvShows(it).results.take(10) },
            { _top10TvShows.value = it.take(10) }
        )

    // Top Rated Movies
    fun loadTopRatedMovies(page: Int = 1) =
        loadSection(
            "topRatedMovies",
            page,
            { repository.getTopRatedMovies(it).results },
            { _topRatedMovies.value = it }
        )

    // Top Rated TV Shows
    fun loadTopRatedTvShows(page: Int = 1) =
        loadSection(
            "topRatedTv",
            page,
            { repository.getTopRatedTvShows(it).results },
            { _topRatedTvShows.value = it }
        )

    // Upcoming Movies
    fun loadUpcomingMovies(page: Int = 1) =
        loadSection(
            "upcomingMovies",
            page,
            { repository.getUpcomingMovies(it).results },
            { _upcomingMovies.value = it }
        )

    // Airing Today TV Shows
    fun loadAiringTodayTvShows(page: Int = 1) =
        loadSection(
            "airingTodayTv",
            page,
            { repository.getAiringTodayTvShows(it).results },
            { _airingTodayTvShows.value = it }
        )

    // On The Air TV Shows
    fun loadOnTheAirTvShows(page: Int = 1) =
        loadSection(
            "onTheAirTv",
            page,
            { repository.getOnTheAirTvShows(it).results },
            { _onTheAirTvShows.value = it }
        )

    // Search Movies and TV Shows together
    fun searchContent(query: String) {
        val searchQuery = query.trim()

        searchJob?.cancel()

        if (searchQuery.isBlank()) {
            _searchMovies.value = emptyList()
            _searchTvShows.value = emptyList()
            _searchError.value = null
            _isSearchLoading.value = false
            return
        }

        searchJob = viewModelScope.launch {
            _isSearchLoading.value = true
            _searchError.value = null

            try {
                val results = coroutineScope {
                    val moviesDeferred = async {
                        repository.searchMovies(searchQuery).results
                    }

                    val tvDeferred = async {
                        repository.searchTvShows(searchQuery).results
                    }

                    Pair(
                        moviesDeferred.await(),
                        tvDeferred.await()
                    )
                }

                _searchMovies.value = results.first.distinctBy { it.id }
                _searchTvShows.value = results.second.distinctBy { it.id }

                Log.d(
                    "MOVIE_SEARCH",
                    "Query: $searchQuery, Movies: ${results.first.size}, TV: ${results.second.size}"
                )
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e

                Log.e("MOVIE_SEARCH", "Search failed", e)
                _searchError.value = e.message ?: "Unable to search"
                _searchMovies.value = emptyList()
                _searchTvShows.value = emptyList()
            } finally {
                _isSearchLoading.value = false
            }
        }
    }

    // Load the next page
    fun loadNextPage(section: String) {
        val currentPage = pageNumbers[section] ?: return
        val nextPage = currentPage + 1

        when (section) {
            "trendingMovies" -> loadTrendingMovies(nextPage)
            "trendingTv" -> loadTrendingTvShows(nextPage)
            "popularMovies" -> loadPopularMovies(nextPage)
            "popularTv" -> loadPopularTvShows(nextPage)
            "topRatedMovies" -> loadTopRatedMovies(nextPage)
            "topRatedTv" -> loadTopRatedTvShows(nextPage)
            "upcomingMovies" -> loadUpcomingMovies(nextPage)
            "airingTodayTv" -> loadAiringTodayTvShows(nextPage)
            "onTheAirTv" -> loadOnTheAirTvShows(nextPage)
        }
    }

    // Load all Home Screen sections
    fun loadAllHomeSections() {
        loadTrendingMovies()
        loadTrendingTvShows()
        loadPopularMovies()
        loadPopularTvShows()
        loadTop10Movies()
        loadTop10TvShows()
        loadTopRatedMovies()
        loadTopRatedTvShows()
        loadUpcomingMovies()
        loadAiringTodayTvShows()
        loadOnTheAirTvShows()
    }
}
