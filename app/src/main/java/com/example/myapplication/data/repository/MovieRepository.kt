
package com.example.myapplication.data.repository

import com.example.myapplication.data.remote.RetrofitClient

class MovieRepository {

    private val api = RetrofitClient.api

    // Trending
    suspend fun getTrendingMovies(page: Int = 1) =
        api.getTrendingMovies(page = page)

    suspend fun getTrendingTvShows(page: Int = 1) =
        api.getTrendingTvShows(page = page)

    // Popular
    suspend fun getPopularMovies(page: Int = 1) =
        api.getPopularMovies(page = page)

    suspend fun getPopularTvShows(page: Int = 1) =
        api.getPopularTvShows(page = page)

    // Top rated
    suspend fun getTopRatedMovies(page: Int = 1) =
        api.getTopRatedMovies(page = page)

    suspend fun getTopRatedTvShows(page: Int = 1) =
        api.getTopRatedTvShows(page = page)

    // Upcoming and airing
    suspend fun getUpcomingMovies(page: Int = 1) =
        api.getUpcomingMovies(page = page)

    suspend fun getAiringTodayTvShows(page: Int = 1) =
        api.getAiringTodayTvShows(page = page)

    suspend fun getOnTheAirTvShows(page: Int = 1) =
        api.getOnTheAirTvShows(page = page)

    // Search
    suspend fun searchMovies(query: String, page: Int = 1) =
        api.searchMovies(query = query, page = page)

    suspend fun searchTvShows(query: String, page: Int = 1) =
        api.searchTvShows(query = query, page = page)

    // Movie details
    suspend fun getMovieDetails(movieId: Int) =
        api.getMovieDetails(movieId)

    suspend fun getMovieVideos(movieId: Int) =
        api.getMovieVideos(movieId)

    // Movie credits
    suspend fun getMovieCredits(movieId: Int) =
        api.getMovieCredits(movieId)

    // Similar movies
    suspend fun getSimilarMovies(movieId: Int, page: Int = 1) =
        api.getSimilarMovies(movieId = movieId, page = page)

    // TV details
    suspend fun getTvShowDetails(seriesId: Int) =
        api.getTvShowDetails(seriesId)

    // TV seasons
    suspend fun getTvSeasonDetails(
        seriesId: Int,
        seasonNumber: Int
    ) = api.getTvSeasonDetails(
        seriesId = seriesId,
        seasonNumber = seasonNumber
    )
}
