
package com.example.myapplication.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage

@Composable
fun MovieDetailsScreen(
    movieId: Int,
    onPlayClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onTrailerReady: (String) -> Unit = {},
    viewModel: MovieDetailsViewModel = viewModel()
) {
    val movieDetails by viewModel.movieDetails.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()

    val trailerViewModel: MovieTrailerViewModel = viewModel()
    val trailer by trailerViewModel.trailer.collectAsState()
    val isTrailerLoading by trailerViewModel.isLoading.collectAsState()
    val trailerError by trailerViewModel.error.collectAsState()

    LaunchedEffect(movieId) {
        viewModel.loadMovieDetails(movieId)
    }

    LaunchedEffect(trailer?.key) {
        trailer?.key?.let { key ->
            onTrailerReady(key)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF141414))
    ) {
        when {
            isLoading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = Color(0xFFE50914)
                )
            }

            error != null -> {
                Text(
                    text = error ?: "Unable to load movie",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            movieDetails != null -> {
                val movie = movieDetails!!

                val backdropUrl = movie.backdrop_path?.let {
                    "https://image.tmdb.org/t/p/original$it"
                }

                if (backdropUrl != null) {
                    AsyncImage(
                        model = backdropUrl,
                        contentDescription = "${movie.title} backdrop",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF141414),
                                    Color(0xDD141414),
                                    Color(0x66141414),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xCC141414)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .align(Alignment.CenterStart)
                        .padding(start = 48.dp, top = 30.dp, bottom = 30.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "MOVIE",
                        color = Color(0xFFE50914),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = movie.title ?: "Untitled",
                        color = Color.White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 45.sp
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "⭐ ${String.format("%.1f", movie.vote_average)}   |   " +
                                "${movie.release_date ?: "Release date unavailable"}   |   " +
                                "${movie.runtime?.let { "$it min" } ?: "Runtime unavailable"}",
                        color = Color.LightGray,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = movie.genres?.joinToString("  •  ") {
                            it.name
                        } ?: "Genres unavailable",
                        color = Color(0xFFE50914),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = movie.overview
                            ?: "No description available",
                        color = Color.White,
                        fontSize = 17.sp,
                        lineHeight = 26.sp,
                        maxLines = 5
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onPlayClick,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE50914),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "▶  Play",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = {
                                trailerViewModel.loadTrailer(movieId)
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF333333),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Back",
                                fontSize = 18.sp
                            )
                        }
                    }

                    if (isTrailerLoading) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Loading trailer...",
                            color = Color.White
                        )
                    }

                    trailerError?.let {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = it,
                            color = Color(0xFFFF6B6B),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            else -> {
                Text(
                    text = "No movie details available",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Button(
            onClick = onBackClick,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(24.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF333333)
            )
        ) {
            Text("← Back", color = Color.White)
        }
    }
}
