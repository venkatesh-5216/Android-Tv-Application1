
package com.example.myapplication.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.Movie
import com.example.myapplication.data.model.MovieCastMember
import com.example.myapplication.data.model.MovieCrewMember
import com.example.myapplication.data.model.MovieDetailsResponse
import com.example.myapplication.data.repository.MovieRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MovieDetailsViewModel : ViewModel() {

    private val repository = MovieRepository()

    // Movie details
    private val _movieDetails =
        MutableStateFlow<MovieDetailsResponse?>(null)

    val movieDetails: StateFlow<MovieDetailsResponse?> =
        _movieDetails

    // Similar movies
    private val _similarMovies =
        MutableStateFlow<List<Movie>>(emptyList())

    val similarMovies: StateFlow<List<Movie>> =
        _similarMovies

    // Movie cast
    private val _movieCast =
        MutableStateFlow<List<MovieCastMember>>(emptyList())

    val movieCast: StateFlow<List<MovieCastMember>> =
        _movieCast

    // Movie crew
    private val _movieCrew =
        MutableStateFlow<List<MovieCrewMember>>(emptyList())

    val movieCrew: StateFlow<List<MovieCrewMember>> =
        _movieCrew

    // Loading states
    private val _isLoading = MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> =
        _isLoading

    private val _isLoadingSimilar =
        MutableStateFlow(false)

    val isLoadingSimilar: StateFlow<Boolean> =
        _isLoadingSimilar

    private val _isLoadingCredits =
        MutableStateFlow(false)

    val isLoadingCredits: StateFlow<Boolean> =
        _isLoadingCredits

    // Errors
    private val _error =
        MutableStateFlow<String?>(null)

    val error: StateFlow<String?> =
        _error

    private val _creditsError =
        MutableStateFlow<String?>(null)

    val creditsError: StateFlow<String?> =
        _creditsError

    // Jobs
    private var detailsJob: Job? = null
    private var similarJob: Job? = null
    private var creditsJob: Job? = null

    // Load all movie information
    fun loadMovieDetails(movieId: Int) {

        detailsJob?.cancel()
        similarJob?.cancel()
        creditsJob?.cancel()

        detailsJob = viewModelScope.launch {

            _movieDetails.value = null
            _similarMovies.value = emptyList()
            _movieCast.value = emptyList()
            _movieCrew.value = emptyList()

            _error.value = null
            _creditsError.value = null

            _isLoading.value = true

            try {

                _movieDetails.value =
                    repository.getMovieDetails(movieId)

                loadSimilarMovies(movieId)
                loadMovieCredits(movieId)

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _error.value =
                    e.message ?: "Unable to load movie details"

            } finally {
                _isLoading.value = false
            }
        }
    }

    // Load similar movies
    fun loadSimilarMovies(movieId: Int) {

        similarJob?.cancel()

        similarJob = viewModelScope.launch {

            _isLoadingSimilar.value = true

            try {

                val response =
                    repository.getSimilarMovies(movieId)

                _similarMovies.value =
                    response.results
                        .filter { it.id != movieId }
                        .distinctBy { it.id }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _similarMovies.value = emptyList()

            } finally {
                _isLoadingSimilar.value = false
            }
        }
    }

    // Load movie cast and crew
    fun loadMovieCredits(movieId: Int) {

        creditsJob?.cancel()

        creditsJob = viewModelScope.launch {

            _isLoadingCredits.value = true
            _creditsError.value = null

            try {

                val response =
                    repository.getMovieCredits(movieId)

                _movieCast.value =
                    response.cast
                        .sortedBy { it.order }
                        .distinctBy { it.id }

                _movieCrew.value =
                    response.crew
                        .distinctBy { it.id to it.job }

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _movieCast.value = emptyList()
                _movieCrew.value = emptyList()

                _creditsError.value =
                    e.message ?: "Unable to load cast and crew"

            } finally {
                _isLoadingCredits.value = false
            }
        }
    }
}
