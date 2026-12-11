package com.example.myapplication.ui.player

import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding

@Composable
fun YouTubeTrailerScreen(
    videoId: String,
    onBackClick: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->

                WebView(context).apply {

                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = true

                    webViewClient = WebViewClient()
                    webChromeClient = WebChromeClient()

                    val html = """
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta name="viewport"
                                content="width=device-width,
                                initial-scale=1.0">
                            <style>
                                html, body {
                                    width: 100%;
                                    height: 100%;
                                    margin: 0;
                                    padding: 0;
                                    background: black;
                                    overflow: hidden;
                                }

                                iframe {
                                    width: 100%;
                                    height: 100%;
                                    position: absolute;
                                    top: 0;
                                    left: 0;
                                    border: 0;
                                }
                                iframe {
                                    width: 100%;
                                    height: 100%;
                                    position: absolute;
                                    border: 0;
                                }
                            </style>
                        </head>
                        <body>
                            <iframe
                                src="https://www.youtube.com/embed/${'$'}videoId?playsinline=1&rel=0&origin=https://com.example.myapplication"
                                allow="accelerometer; autoplay;
                                encrypted-media; gyroscope;
                                referrerpolicy="strict-origin"
                                picture-in-picture"
                                allowfullscreen>
                            </iframe>
                        </body>
                        </html>
                    """.trimIndent()

                    loadDataWithBaseURL(
                        "https://com.example.myapplication/",
                        html,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            }
        )

        Text(
            text = "Trailer Player",
            color = Color.White,
            fontSize = 18.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(20.dp)
        )
    }
}