
package com.example.myapplication.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.MovieDetailsResponse
import com.example.myapplication.data.repository.MovieRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MovieDetailsViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _movieDetails =
        MutableStateFlow<MovieDetailsResponse?>(null)

    val movieDetails: StateFlow<MovieDetailsResponse?> =
        _movieDetails

    private val _isLoading = MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)

    val error: StateFlow<String?> = _error

    fun loadMovieDetails(movieId: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                _movieDetails.value =
                    repository.getMovieDetails(movieId)
            } catch (e: Exception) {
                _error.value =
                    e.message ?: "Unable to load movie details"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
