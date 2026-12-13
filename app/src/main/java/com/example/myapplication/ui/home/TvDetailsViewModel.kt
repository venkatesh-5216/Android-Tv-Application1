
package com.example.myapplication.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.data.model.TvDetailsResponse
import com.example.myapplication.data.model.TvSeasonDetailsResponse
import com.example.myapplication.data.repository.MovieRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TvDetailsViewModel : ViewModel() {

    private val repository = MovieRepository()

    private val _tvDetails =
        MutableStateFlow<TvDetailsResponse?>(null)
    val tvDetails: StateFlow<TvDetailsResponse?> = _tvDetails

    private val _seasonDetails =
        MutableStateFlow<List<TvSeasonDetailsResponse>>(emptyList())
    val seasonDetails: StateFlow<List<TvSeasonDetailsResponse>> =
        _seasonDetails

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _isLoadingSeasons = MutableStateFlow(false)
    val isLoadingSeasons: StateFlow<Boolean> = _isLoadingSeasons

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _seasonError = MutableStateFlow<String?>(null)
    val seasonError: StateFlow<String?> = _seasonError

    private var loadJob: Job? = null
    private var seasonJob: Job? = null

    fun loadTvDetails(seriesId: Int) {
        loadJob?.cancel()
        seasonJob?.cancel()

        loadJob = viewModelScope.launch {
            _tvDetails.value = null
            _seasonDetails.value = emptyList()
            _error.value = null
            _seasonError.value = null
            _isLoading.value = true

            try {
                val details =
                    repository.getTvShowDetails(seriesId)

                _tvDetails.value = details

                loadSeasons(
                    seriesId = seriesId,
                    numberOfSeasons = details.number_of_seasons ?: 0
                )

            } catch (e: Exception) {
                _error.value =
                    e.message ?: "Unable to load TV show details"
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun loadSeasons(
        seriesId: Int,
        numberOfSeasons: Int
    ) {
        seasonJob?.cancel()

        seasonJob = viewModelScope.launch {
            _isLoadingSeasons.value = true
            _seasonDetails.value = emptyList()
            _seasonError.value = null

            try {
                val loadedSeasons =
                    mutableListOf<TvSeasonDetailsResponse>()

                for (seasonNumber in 1..numberOfSeasons) {
                    try {
                        val season =
                            repository.getTvSeasonDetails(
                                seriesId = seriesId,
                                seasonNumber = seasonNumber
                            )

                        loadedSeasons.add(season)
                        _seasonDetails.value = loadedSeasons.toList()

                    } catch (e: Exception) {
                        _seasonError.value =
                            "Some seasons could not be loaded."
                    }
                }

            } finally {
                _isLoadingSeasons.value = false
            }
        }

        seasonJob?.join()
    }
}
