package com.example.myapplication.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.MovieVideo
import com.example.myapplication.data.repository.MovieRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class MovieTrailerViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _trailer =
        MutableStateFlow<MovieVideo?>(null)

    val trailer: StateFlow<MovieVideo?> = _trailer

    private val _isLoading =
        MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error =
        MutableStateFlow<String?>(null)

    val error: StateFlow<String?> = _error

    fun loadTrailer(movieId: Int) {
        viewModelScope.launch {
            _trailer.value = null
            _error.value = null
            _isLoading.value = true

            try {
                val response =
                    repository.getMovieVideos(movieId)

                _trailer.value =
                    response.results.firstOrNull {
                        it.site.equals("YouTube", true) &&
                                it.type.equals("Trailer", true) &&
                                it.official
                    } ?: response.results.firstOrNull {
                        it.site.equals("YouTube", true) &&
                                it.type.equals("Trailer", true)
                    }

                if (_trailer.value == null) {
                    _error.value = "No YouTube trailer available"
                }

            } catch (e: Exception) {
                _error.value =
                    e.message ?: "Unable to load trailer"
            } finally {
                _isLoading.value = false
            }
        }
    }
}