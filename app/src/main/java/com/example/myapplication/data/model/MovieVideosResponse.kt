
package com.example.myapplication.data.model

data class MovieVideosResponse(
    val id: Int,
    val results: List<MovieVideo>
)

data class MovieVideo(
    val key: String,
    val name: String,
    val site: String,
    val type: String,
    val official: Boolean
)
