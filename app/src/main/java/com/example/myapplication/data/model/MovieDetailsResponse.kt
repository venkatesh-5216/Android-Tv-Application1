
package com.example.myapplication.data.model

data class MovieDetailsResponse(
    val id: Int,
    val title: String?,
    val overview: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val release_date: String?,
    val vote_average: Double,
    val runtime: Int?,
    val genres: List<Genre>?
)

data class Genre(
    val id: Int,
    val name: String
)
