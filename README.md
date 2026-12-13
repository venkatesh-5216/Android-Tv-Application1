# Android TV Application

A modern Android TV application built using **Kotlin and Jetpack Compose**, designed to provide a cinematic movie and TV-show browsing and playback experience.

## Features

### Home Screen
- Featured movie section.
- Trending movies and TV shows.
- Popular movies and TV shows.
- Top 10 movies and TV shows.
- Top-rated movies and TV shows.
- Upcoming movies.
- Airing Today and On The Air.
- Recently watched .
- My List.

### Movie Features
- Movie posters and backdrop images.
- Movie details, ratings and release dates.
- Cast and genre information.
- Similar movies.
- Movie search and filters.
- Watchlist functionality.

### TV Show Features
- TV show details.
- Seasons and episodes.
- Episode information.
- TV show search and browsing.

### Video Player
- Native Android MediaPlayer.
- Play and pause controls.
- Playback progress and seeking.
- Five-second rewind and forward.
- Fullscreen support.
- Volume and mute controls.
- Playback speed controls.
- Audio and subtitle track selection where supported.
- Resume playback from saved progress.

### Profiles
- Local profile selection.
- Separate watchlists and playback progress for profiles.
- No account registration required.

## Technologies Used

- Kotlin
- Jetpack Compose
- Material 3
- Android SDK
- Retrofit
- Gson
- Coil
- Kotlin Coroutines
- ViewModel
- StateFlow
- TMDB API
- Android MediaPlayer
- SharedPreferences
- Git and GitHub

## API Integration

This application uses [The Movie Database (TMDB)](https://www.themoviedb.org/) API to retrieve movie and television metadata.

The application uses TMDB for:
- Movie and TV show information.
- Trending and popular content.
- Ratings and release dates.
- Posters and backdrops.
- Cast and genres.
- Seasons and episodes.
- Similar movie information.

## Project Setup

### Requirements

- Android Studio.
- Android SDK.
- Android TV emulator or compatible Android TV device.
- Internet connection.
- TMDB API access token.

### Configure TMDB API Token

1. Create an account at [TMDB](https://www.themoviedb.org/).
2. Obtain your API access token.
3. Open the project's `../../../local.properties` file.
4. Add the following property:

```properties
TMDB_ACCESS_TOKEN=YOUR_TMDB_ACCESS_TOKEN
```

5. Sync the project with Gradle.

**Important:** Do not commit `../../../local.properties` or expose your API access token in GitHub.

### Build and Run

1. Clone the repository:

```bash
git clone https://github.com/venkatesh-5216/Android-Tv-Application1.git
```

2. Open the project in Android Studio.
3. Configure the TMDB access token.
4. Allow Gradle to sync.
5. Select an Android TV emulator or compatible device.
6. Click **Run**.

## Project Structure

```text
app/
 └── src/main/
     ├── java/com/example/myapplication/
     │   ├── data/
     │   │   ├── model/
     │   │   ├── remote/
     │   │   └── repository/
     │   ├── ui/
     │   │   ├── home/
     │   │   └── player/
     │   └── MainActivity.kt
     └── res/
         ├── drawable/
         ├── mipmap/
         └── values/
```

## Screenshots

### Profile Selection
![Profile Selection](screenshots/Profile%20Selection.png)

### Home Screen
![Home Screen](screenshots/Home%20Screen.png)

### Movie Details
![Movie Details](screenshots/Movie%20Details.png)

### TV Show Details
![TV Show Details](screenshots/TV%20Show%20Details.png)

### Seasons and Episodes
![Seasons and Episodes](screenshots/Seasons%20and%20Episodes.png)

### Native Video Player
![Native Video Player](screenshots/Video%20Playing.png)

### My List
![My List](screenshots/My%20List.png)


## Platform

- Platform: Android TV
- Language: Kotlin
- UI Framework: Jetpack Compose
- Minimum Android SDK: 24
- Target Android SDK: 37

## Repository

[Android-Tv-Application1 – GitHub](https://github.com/venkatesh-5216/Android-Tv-Application1)

## Disclaimer

This project is developed for educational and demonstration purposes. Movie and television metadata is provided by TMDB. This application is not endorsed or certified by TMDB.

Data and video availability depend on the configured sources.
