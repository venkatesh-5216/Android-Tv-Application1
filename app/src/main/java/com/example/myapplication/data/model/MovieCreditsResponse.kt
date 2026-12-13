
package com.example.myapplication.data.model

import com.google.gson.annotations.SerializedName

data class MovieCreditsResponse(
    val id: Int,
    val cast: List<MovieCastMember> = emptyList(),
    val crew: List<MovieCrewMember> = emptyList()
)

data class MovieCastMember(
    val id: Int,
    val name: String,
    val character: String?,
    @SerializedName("profile_path")
    val profilePath: String?,
    val order: Int = 0
)

data class MovieCrewMember(
    val id: Int,
    val name: String,
    val job: String?,
    val department: String?,
    @SerializedName("profile_path")
    val profilePath: String?
)
