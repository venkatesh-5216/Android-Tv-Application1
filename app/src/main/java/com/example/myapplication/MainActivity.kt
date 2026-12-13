
package com.example.myapplication

import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.example.myapplication.ui.home.HomeScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val BackgroundColor = Color(0xFF050505)
private val CardColor = Color(0xFF17263A)
private val AccentColor = Color(0xFFE50914)
private val FocusColor = Color(0xFFFF3434)

private const val PROFILE_PREFS = "local_profiles"
private const val PROFILE_KEY = "profiles"
private const val MIGRATION_KEY = "main_profile_data_migrated"

private val profileColors = listOf(
    Color(0xFF087EAE),
    Color(0xFF8B55B5),
    Color(0xFF21865A),
    Color(0xFFB56A24),
    Color(0xFFB04455),
    Color(0xFF526EB5)
)

private val legacyPreferenceNames = listOf(
    "recently_watched_movies",
    "my_watchlist",
    "movie_playback_progress"
)

data class UserProfile(
    val id: String,
    val name: String,
    val colorIndex: Int = 0
)

/*
 * Gives each profile its own SharedPreferences namespace.
 * Existing HomeScreen code can continue using LocalContext and
 * SharedPreferences without needing profile-specific changes.
 */
class ProfileScopedContext(
    base: Context,
    private val profileId: String
) : ContextWrapper(base) {

    override fun getSharedPreferences(
        name: String,
        mode: Int
    ): android.content.SharedPreferences {
        return baseContext.getSharedPreferences(
            "${name}_profile_$profileId",
            mode
        )
    }
}

/*
 * Copies existing unscoped data into the Main Profile once.
 * This protects the user's existing watchlist and playback progress.
 */
private fun migrateLegacyDataToMainProfile(context: Context) {
    val migrationPrefs = context.getSharedPreferences(
        PROFILE_PREFS,
        Context.MODE_PRIVATE
    )

    if (migrationPrefs.getBoolean(MIGRATION_KEY, false)) {
        return
    }

    val mainProfileContext = ProfileScopedContext(
        context,
        "main"
    )

    legacyPreferenceNames.forEach { preferenceName ->

        val oldPreferences = context.getSharedPreferences(
            preferenceName,
            Context.MODE_PRIVATE
        )

        val newPreferences = mainProfileContext.getSharedPreferences(
            preferenceName,
            Context.MODE_PRIVATE
        )

        if (newPreferences.all.isEmpty() && oldPreferences.all.isNotEmpty()) {
            val editor = newPreferences.edit()

            oldPreferences.all.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Set<*> -> {
                        @Suppress("UNCHECKED_CAST")
                        editor.putStringSet(
                            key,
                            value as Set<String>
                        )
                    }
                }
            }

            editor.apply()
        }
    }

    migrationPrefs.edit()
        .putBoolean(MIGRATION_KEY, true)
        .apply()
}

private fun loadProfiles(context: Context): List<UserProfile> {
    val preferences = context.getSharedPreferences(
        PROFILE_PREFS,
        Context.MODE_PRIVATE
    )

    val savedJson = preferences.getString(PROFILE_KEY, null)

    if (savedJson.isNullOrBlank()) {
        return listOf(
            UserProfile(
                id = "main",
                name = "Main",
                colorIndex = 0
            )
        )
    }

    return try {
        val jsonArray = JSONArray(savedJson)
        val profiles = mutableListOf<UserProfile>()

        for (index in 0 until jsonArray.length()) {
            val item = jsonArray.getJSONObject(index)

            profiles.add(
                UserProfile(
                    id = item.optString("id"),
                    name = item.optString("name"),
                    colorIndex = item.optInt("colorIndex", 0)
                        .coerceIn(0, profileColors.lastIndex)
                )
            )
        }

        if (profiles.isEmpty()) {
            listOf(
                UserProfile(
                    id = "main",
                    name = "Main",
                    colorIndex = 0
                )
            )
        } else {
            profiles
        }
    } catch (_: Exception) {
        listOf(
            UserProfile(
                id = "main",
                name = "Main",
                colorIndex = 0
            )
        )
    }
}

private fun saveProfiles(
    context: Context,
    profiles: List<UserProfile>
) {
    val jsonArray = JSONArray()

    profiles.forEach { profile ->
        val item = JSONObject().apply {
            put("id", profile.id)
            put("name", profile.name)
            put("colorIndex", profile.colorIndex)
        }

        jsonArray.put(item)
    }

    context.getSharedPreferences(
        PROFILE_PREFS,
        Context.MODE_PRIVATE
    ).edit()
        .putString(PROFILE_KEY, jsonArray.toString())
        .apply()
}

class MainActivity : ComponentActivity() {

    @Suppress("DEPRECATION")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )

        setContent {
            MyApplicationTheme {
                AppEntry()
            }
        }
    }
}

private enum class AppScreen {
    SPLASH,
    PROFILES,
    HOME
}

@Composable
fun AppEntry() {
    val context = LocalContext.current

    var currentScreen by remember {
        mutableStateOf(AppScreen.SPLASH)
    }

    var profiles by remember {
        mutableStateOf(loadProfiles(context))
    }

    var selectedProfile by remember {
        mutableStateOf<UserProfile?>(null)
    }

    LaunchedEffect(Unit) {
        migrateLegacyDataToMainProfile(context)
        delay(2800)
        currentScreen = AppScreen.PROFILES
    }

    BackHandler(
        enabled = currentScreen == AppScreen.HOME
    ) {
        selectedProfile = null
        currentScreen = AppScreen.PROFILES
    }

    Crossfade(
        targetState = currentScreen,
        animationSpec = tween(450),
        label = "app_screen_transition"
    ) { screen ->

        when (screen) {

            AppScreen.SPLASH -> {
                SplashScreen()
            }

            AppScreen.PROFILES -> {
                ProfileSelectionScreen(
                    profiles = profiles,

                    onProfileSelected = { profile ->
                        selectedProfile = profile
                        currentScreen = AppScreen.HOME
                    },

                    onProfilesChanged = { updatedProfiles ->
                        profiles = updatedProfiles
                        saveProfiles(context, updatedProfiles)
                    }
                )
            }

            AppScreen.HOME -> {
                val profile = selectedProfile

                if (profile != null) {
                    val profileContext = remember(profile.id) {
                        ProfileScopedContext(
                            context,
                            profile.id
                        )
                    }

                    CompositionLocalProvider(
                        LocalContext provides profileContext
                    ) {
                        HomeScreen()
                    }
                } else {
                    currentScreen = AppScreen.PROFILES
                }
            }
        }
    }
}

@Composable
fun SplashScreen() {
    var visible by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        visible = true
    }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.78f,
        animationSpec = tween(
            durationMillis = 1300,
            easing = FastOutSlowInEasing
        ),
        label = "splash_scale"
    )

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(1100),
        label = "splash_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .scale(scale)
                .graphicsLayer {
                    this.alpha = alpha
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Custom Compose logo: no drawable file required.
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .border(
                        width = 3.dp,
                        color = AccentColor,
                        shape = CircleShape
                    )
                    .background(Color(0xFF101010)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(0.dp)
                )

                androidx.compose.foundation.Canvas(
                    modifier = Modifier.size(46.dp)
                ) {
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(size.width * 0.22f, size.height * 0.08f)
                        lineTo(size.width * 0.88f, size.height * 0.50f)
                        lineTo(size.width * 0.22f, size.height * 0.92f)
                        close()
                    }

                    drawPath(
                        path = path,
                        color = AccentColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(25.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ANDROID",
                    color = Color.White,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "TV",
                    color = AccentColor,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .width(180.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(AccentColor)
            )
        }
    }
}

@Composable
fun ProfileSelectionScreen(
    profiles: List<UserProfile>,
    onProfileSelected: (UserProfile) -> Unit,
    onProfilesChanged: (List<UserProfile>) -> Unit
) {
    var showAddDialog by remember {
        mutableStateOf(false)
    }

    var editingProfile by remember {
        mutableStateOf<UserProfile?>(null)
    }

    var deletingProfile by remember {
        mutableStateOf<UserProfile?>(null)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Text(
                text = "ANDROID TV",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(42.dp))

            Text(
                text = "Who's Watching?",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Choose your profile to continue",
                color = Color.LightGray,
                fontSize = 16.sp
            )

            Spacer(modifier = Modifier.height(42.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = 16.dp
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(
                    items = profiles,
                    key = { it.id }
                ) { profile ->

                    ProfileCard(
                        profile = profile,
                        onClick = {
                            onProfileSelected(profile)
                        },
                        onEdit = {
                            editingProfile = profile
                        },
                        onDelete = {
                            deletingProfile = profile
                        },
                        canDelete = profile.id != "main"
                    )

                    Spacer(modifier = Modifier.width(22.dp))
                }

                if (profiles.size < 6) {
                    item {
                        AddProfileCard(
                            onClick = {
                                showAddDialog = true
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "${profiles.size} of 6 profiles",
                color = Color.Gray,
                fontSize = 13.sp
            )
        }
    }

    if (showAddDialog) {
        ProfileNameDialog(
            title = "Create Profile",
            initialName = "",
            confirmText = "Create",
            onDismiss = {
                showAddDialog = false
            },
            onConfirm = { name ->
                if (profiles.size < 6) {
                    val newProfile = UserProfile(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        colorIndex = profiles.size % profileColors.size
                    )

                    onProfilesChanged(
                        profiles + newProfile
                    )
                }

                showAddDialog = false
            }
        )
    }

    editingProfile?.let { profile ->
        ProfileNameDialog(
            title = "Edit Profile",
            initialName = profile.name,
            confirmText = "Save",
            onDismiss = {
                editingProfile = null
            },
            onConfirm = { newName ->
                val updatedProfiles = profiles.map {
                    if (it.id == profile.id) {
                        it.copy(name = newName)
                    } else {
                        it
                    }
                }

                onProfilesChanged(updatedProfiles)
                editingProfile = null
            }
        )
    }

    deletingProfile?.let { profile ->
        AlertDialog(
            onDismissRequest = {
                deletingProfile = null
            },
            containerColor = CardColor,
            title = {
                Text(
                    "Delete Profile?",
                    color = Color.White
                )
            },
            text = {
                Text(
                    "Delete ${profile.name}'s profile? Their profile-specific watchlist and playback data will no longer be available.",
                    color = Color.LightGray
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onProfilesChanged(
                            profiles.filterNot {
                                it.id == profile.id
                            }
                        )

                        deletingProfile = null
                    }
                ) {
                    Text(
                        "Delete",
                        color = AccentColor
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deletingProfile = null
                    }
                ) {
                    Text(
                        "Cancel",
                        color = Color.White
                    )
                }
            }
        )
    }
}

@Composable
fun ProfileCard(
    profile: UserProfile,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    canDelete: Boolean
) {
    var focused by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = tween(180),
        label = "profile_card_scale"
    )

    val profileColor = profileColors[
        profile.colorIndex.coerceIn(
            0,
            profileColors.lastIndex
        )
    ]

    Column(
        modifier = Modifier
            .width(175.dp)
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(CardColor)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) FocusColor else Color(0xFF293B50),
                shape = RoundedCornerShape(18.dp)
            )
            .onFocusChanged {
                focused = it.hasFocus
            }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onClick()
                }
                .focusable()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EmptyProfileAvatar(
                color = profileColor,
                avatarSize = 95.dp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = profile.name,
                color = if (focused) FocusColor else Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onEdit
            ) {
                Text(
                    "Edit",
                    color = AccentColor,
                    fontSize = 13.sp
                )
            }

            if (canDelete) {
                TextButton(
                    onClick = onDelete
                ) {
                    Text(
                        "Delete",
                        color = Color(0xFFFF7777),
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AddProfileCard(
    onClick: () -> Unit
) {
    var focused by remember {
        mutableStateOf(false)
    }

    val scale by animateFloatAsState(
        targetValue = if (focused) 1.06f else 1f,
        animationSpec = tween(180),
        label = "add_profile_scale"
    )

    Column(
        modifier = Modifier
            .width(175.dp)
            .scale(scale)
            .clip(RoundedCornerShape(18.dp))
            .background(CardColor)
            .border(
                width = if (focused) 3.dp else 1.dp,
                color = if (focused) FocusColor else Color(0xFF293B50),
                shape = RoundedCornerShape(18.dp)
            )
            .onFocusChanged {
                focused = it.hasFocus
            }
            .clickable {
                onClick()
            }
            .focusable()
            .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(95.dp)
                .clip(CircleShape)
                .background(Color(0xFF26384D)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "+",
                color = Color.White,
                fontSize = 58.sp,
                fontWeight = FontWeight.Light
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Add Profile",
            color = if (focused) FocusColor else Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun EmptyProfileAvatar(
    color: Color,
    avatarSize: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .size(avatarSize)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f

            drawCircle(
                color = Color.White.copy(alpha = 0.95f),
                radius = size.width * 0.19f,
                center = androidx.compose.ui.geometry.Offset(
                    centerX,
                    centerY - size.height * 0.17f
                )
            )

            drawOval(
                color = Color.White.copy(alpha = 0.95f),
                topLeft = androidx.compose.ui.geometry.Offset(
                    centerX - size.width * 0.31f,
                    centerY + size.height * 0.10f
                ),
                size = androidx.compose.ui.geometry.Size(
                    size.width * 0.62f,
                    size.height * 0.42f
                )
            )
        }
    }
}

@Composable
private fun ProfileNameDialog(
    title: String,
    initialName: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) {
        mutableStateOf(initialName)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardColor,
        title = {
            Text(
                text = title,
                color = Color.White
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(20)
                },
                singleLine = true,
                label = {
                    Text("Profile name")
                }
            )
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    onConfirm(name.trim())
                }
            ) {
                Text(
                    confirmText,
                    color = AccentColor
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    "Cancel",
                    color = Color.White
                )
            }
        }
    )
}
