package com.example.myapplication.data.repository

import com.example.myapplication.data.remote.RetrofitClient

class MovieRepository {

    private val api = RetrofitClient.api

    suspend fun getTrendingMovies() =
        api.getTrendingMovies()

    suspend fun getPopularMovies() =
        api.getPopularMovies()

    suspend fun searchMovies(query: String) =
        api.searchMovies(query)

    suspend fun getMovieDetails(movieId: Int) =
        api.getMovieDetails(movieId)
    suspend fun getMovieVideos(movieId: Int) =
        api.getMovieVideos(movieId)
}
