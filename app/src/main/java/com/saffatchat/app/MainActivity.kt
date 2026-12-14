package com.saffatchat.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.saffatchat.app.auth.AuthScreen
import com.saffatchat.app.auth.TokenApi
import com.saffatchat.app.home.HomeScreen
import com.saffatchat.app.ui.theme.SaffatTheme
import com.saffatchat.app.ui.theme.ThemePrefs
import io.getstream.chat.android.client.ChatClient
import io.getstream.chat.android.client.models.User as ChatUser
import io.getstream.video.android.core.GEO
import io.getstream.video.android.core.StreamVideo
import io.getstream.video.android.core.StreamVideoBuilder
import io.getstream.video.android.model.ApiKey
import io.getstream.video.android.model.User as VideoUser
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MainActivity : ComponentActivity() {
    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { AppRoot() }
    }
}

@Composable
fun AppRoot() {
    val ctx = LocalContext.current
    var themeMode by remember { mutableStateOf(ThemePrefs.get(ctx)) }
    var signedIn by remember { mutableStateOf(FirebaseAuth.getInstance().currentUser != null) }
    var connected by remember { mutableStateOf(false) }
    var connectError by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val auth = FirebaseAuth.getInstance()
        val listener = FirebaseAuth.AuthStateListener { fa ->
            signedIn = fa.currentUser != null
            if (fa.currentUser == null) connected = false
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    // Runs when the user signs in, on app start if already signed in, and on Retry.
    LaunchedEffect(signedIn, retry) {
        if (!signedIn || connected) return@LaunchedEffect
        val user = FirebaseAuth.getInstance().currentUser ?: return@LaunchedEffect
        connectError = null
        try {
            connectServices(ctx, user)
            connected = true
        } catch (e: Exception) {
            connectError = e.message ?: "Connection failed"
        }
    }

    SaffatTheme(themeMode) {
        Surface(Modifier.fillMaxSize()) {
            when {
                !signedIn -> AuthScreen()
                !connected -> ConnectingScreen(
                    error = connectError,
                    onRetry = { retry++ },
                    onSignOut = { FirebaseAuth.getInstance().signOut() }
                )
                else -> HomeScreen(
                    themeMode = themeMode,
                    onThemeChange = {
                        themeMode = it
                        ThemePrefs.set(ctx, it)
                    }
                )
            }
        }
    }
}

/** Gets a Stream token from our server, then connects chat and video. */
suspend fun connectServices(ctx: android.content.Context, user: FirebaseUser) {
    val idToken = user.getIdToken(false).await().token ?: error("No Firebase token")
    val name = SaffatApp.pendingName?.takeIf { it.isNotBlank() }
        ?: user.displayName?.takeIf { it.isNotBlank() }
        ?: user.email?.substringBefore("@")
        ?: "User"
    val image = user.photoUrl?.toString() ?: ""
    val streamToken = TokenApi.fetchStreamToken(idToken, name)

    connectChat(ChatUser(id = user.uid, name = name, image = image), streamToken)
    SaffatApp.pendingName = null

    if (!StreamVideo.isInstalled) {
        StreamVideoBuilder(
            context = ctx,
            apiKey = ApiKey(com.saffatchat.app.BuildConfig.STREAM_API_KEY),
            geo = GEO.GLOBAL,
            user = VideoUser(id = user.uid, name = name, image = image),
            token = streamToken
        ).build()
    }
}

private suspend fun connectChat(user: ChatUser, token: String) =
    suspendCancellableCoroutine<Unit> { cont ->
        ChatClient.instance().connectUser(user, token).enqueue { result ->
            if (result.isSuccess) cont.resume(Unit)
            else cont.resumeWithException(IllegalStateException("Chat connection failed"))
        }
    }

@Composable
fun ConnectingScreen(error: String?, onRetry: () -> Unit, onSignOut: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (error == null) {
                CircularProgressIndicator()
                Text("Connecting...", modifier = Modifier.padding(top = 16.dp))
                Text(
                    "The first start can take up to a minute.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            } else {
                Text("Could not connect: $error", color = MaterialTheme.colorScheme.error)
                Button(onClick = onRetry, modifier = Modifier.padding(top = 16.dp)) { Text("Retry") }
                OutlinedButton(onClick = onSignOut, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Sign out")
                }
            }
        }
    }
}
