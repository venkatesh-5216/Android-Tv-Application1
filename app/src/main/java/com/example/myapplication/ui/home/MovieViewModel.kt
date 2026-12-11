
package com.example.myapplication.ui.home

import android.util.Log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.Movie
import com.example.myapplication.data.repository.MovieRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel

class MovieViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _trendingMovies =
        MutableStateFlow<List<Movie>>(emptyList())

    val trendingMovies: StateFlow<List<Movie>> =
        _trendingMovies

    private val _isLoading = MutableStateFlow(false)

    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)

    val error: StateFlow<String?> = _error

    fun loadTrendingMovies() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null

            try {
                val response = repository.getTrendingMovies()
                _trendingMovies.value = response.results
            }
            catch (e: retrofit2.HttpException) {
                val errorBody = e.response()?.errorBody()?.string()

                Log.e(
                    "TMDB_ERROR",
                    "HTTP ${e.code()}: $errorBody"
                )

                _error.value = "HTTP ${e.code()}: $errorBody"

            } catch (e: Exception) {
                Log.e("TMDB_ERROR", "Movie loading failed", e)

                _error.value = e.message ?: "Something went wrong"
            }

            finally {
                _isLoading.value = false
            }
        }
    }
}
