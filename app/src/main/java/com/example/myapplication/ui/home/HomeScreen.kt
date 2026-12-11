
package com.example.myapplication.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.ui.player.YouTubeTrailerScreen
import com.example.myapplication.ui.player.VideoPlayerScreen
import androidx.activity.compose.BackHandler

private val Background = Color(0xFF07111F)
private val CardColor = Color(0xFF17263A)
private val Accent = Color(0xFF00A8E1)


@Composable
fun HomeScreen(

    movieViewModel: MovieViewModel = viewModel()
) {
    var selectedTab by remember {
        mutableStateOf("Home")
    }
    var selectedMovieId by remember {
        mutableStateOf<Int?>(null)
    }

    // Exo player
    var isPlayerScreen by remember {
        mutableStateOf(false)
    }
    var selectedMovie by remember {
        mutableStateOf("Discover Movies")
    }
    var selectedTrailerId by remember {
        mutableStateOf<String?>(null)
    }
    var isNativePlayerScreen by remember {
        mutableStateOf(false)
    }
    val navigationItems = listOf(
        "Home", "Movies", "TV Shows", "My List"
    )

    val trendingMovies by
    movieViewModel.trendingMovies.collectAsState()

    val isLoading by
    movieViewModel.isLoading.collectAsState()

    val error by
    movieViewModel.error.collectAsState()

    LaunchedEffect(Unit) {
        movieViewModel.loadTrendingMovies()
    }

    if (isNativePlayerScreen) {

        VideoPlayerScreen(
            movieId = selectedMovieId ?: return@HomeScreen,
            onBackClick = {
                isNativePlayerScreen = false
            }
        )

    } else if (isPlayerScreen && selectedTrailerId != null) {

        YouTubeTrailerScreen(
            videoId = selectedTrailerId!!,
            onBackClick = {
                isPlayerScreen = false
                selectedTrailerId = null
            }
        )

    }
    else if (selectedMovieId != null)
    {
        BackHandler {
            selectedMovieId = null
        }

        MovieDetailsScreen(
            movieId = selectedMovieId!!,

            onPlayClick = {
                isNativePlayerScreen = true
            },

            onTrailerReady = { videoId ->
                selectedTrailerId = videoId
                isPlayerScreen = true
            },

            onBackClick = {
                selectedMovieId = null
            }

        )

    } else {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Background)
                .padding(32.dp)
        ) {


            // Top navigation
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "ANDROID TV",
                    color = Accent,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    navigationItems.forEach { item ->
                        Button(
                            onClick = { selectedTab = item },
                            colors = ButtonDefaults.buttonColors(
                                containerColor =
                                    if (selectedTab == item) Accent
                                    else CardColor
                            )
                        ) {
                            Text(item)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(35.dp))

            // Featured section
            Text(
                text = "FEATURED",
                color = Accent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = selectedMovie,
                color = Color.White,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Discover movies and television shows.",
                color = Color.LightGray,
                fontSize = 18.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { selectedTab = "Movies" }
            ) {
                Text("Explore Movies")
            }

            Spacer(modifier = Modifier.height(35.dp))

            // Trending movies
            Text(
                text = "Trending Movies",
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            when {
                isLoading -> {
                    CircularProgressIndicator(color = Accent)
                }

                error != null -> {
                    Text(
                        text = "Unable to load movies: $error",
                        color = Color.Red,
                        fontSize = 16.sp
                    )

                    Button(
                        onClick = {
                            movieViewModel.loadTrendingMovies()
                        }
                    ) {
                        Text("Retry")
                    }
                }

                trendingMovies.isEmpty() -> {
                    Text(
                        text = "No movies available.",
                        color = Color.LightGray
                    )
                }

                else -> {
                    LazyRow(
                        horizontalArrangement =
                            Arrangement.spacedBy(16.dp)
                    ) {
                        items(trendingMovies) { movie ->

                            val movieTitle =
                                movie.title ?: movie.name ?: "Untitled"


                            val posterUrl = movie.poster_path?.let {
                                "https://image.tmdb.org/t/p/w500$it"
                            }

                            Card(
                                onClick = {
                                    selectedMovie = movieTitle
                                    selectedMovieId = movie.id
                                },
                                modifier = Modifier
                                    .width(190.dp)
                                    .height(320.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = CardColor
                                )
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize()
                                ) {

                                    // Movie poster
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(255.dp),
                                        contentAlignment = Alignment.Center
                                    ) {

                                        if (posterUrl != null) {
                                            AsyncImage(
                                                model = posterUrl,
                                                contentDescription = "$movieTitle poster",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Text(
                                                text = "No Poster Available",
                                                color = Color.LightGray,
                                                fontSize = 14.sp
                                            )
                                        }
                                    }

                                    // Movie title and rating
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp)
                                    ) {
                                        Text(
                                            text = movieTitle,
                                            color = Color.White,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )

                                        Spacer(
                                            modifier = Modifier.height(5.dp)
                                        )

                                        Text(
                                            text = "⭐ ${movie.vote_average}",
                                            color = Color.LightGray,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

