
package com.example.myapplication.data.model

data class TvSeasonDetailsResponse(
    val id: Int = 0,
    val air_date: String? = null,
    val episodes: List<TvEpisode> = emptyList(),
    val name: String? = null,
    val overview: String? = null,
    val poster_path: String? = null,
    val season_number: Int = 0,
    val vote_average: Double = 0.0
)

data class TvEpisode(
    val id: Int = 0,
    val name: String? = null,
    val overview: String? = null,
    val air_date: String? = null,
    val episode_number: Int = 0,
    val episode_type: String? = null,
    val runtime: Int? = null,
    val season_number: Int = 0,
    val show_id: Int = 0,
    val still_path: String? = null,
    val vote_average: Double = 0.0,
    val vote_count: Int = 0
)
