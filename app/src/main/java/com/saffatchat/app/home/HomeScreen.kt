package com.saffatchat.app.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.messaging.FirebaseMessaging
import com.saffatchat.app.call.CallsScreen
import com.saffatchat.app.chat.ChatListScreen
import com.saffatchat.app.chat.ChatRoom
import com.saffatchat.app.ui.theme.ThemeMode
import io.getstream.chat.android.client.ChatClient
import io.getstream.chat.android.models.Device
import io.getstream.chat.android.models.PushProvider
import kotlinx.coroutines.tasks.await

private enum class Tab(val label: String) { CHATS("Chats"), CALLS("Calls"), SETTINGS("Settings") }

@Composable
fun HomeScreen(themeMode: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.CHATS) }
    var openChannel by rememberSaveable { mutableStateOf<String?>(null) }

    // Register this phone for push notifications with Stream (Firebase Messaging).
    LaunchedEffect(Unit) {
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            ChatClient.instance()
                .addDevice(Device(token = token, pushProvider = PushProvider.FIREBASE, providerName = null))
                .enqueue()
        }
    }

    Scaffold(
        bottomBar = {
            if (openChannel == null) {
                NavigationBar {
                    Tab.values().forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = {
                                Icon(
                                    when (t) {
                                        Tab.CHATS -> Icons.Default.Chat
                                        Tab.CALLS -> Icons.Default.Call
                                        Tab.SETTINGS -> Icons.Default.Settings
                                    },
                                    contentDescription = t.label
                                )
                            },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                Tab.CHATS -> {
                    val cid = openChannel
                    if (cid == null) {
                        ChatListScreen(onOpen = { openChannel = it })
                    } else {
                        BackHandler { openChannel = null }
                        ChatRoom(cid = cid, onBack = { openChannel = null })
                    }
                }
                Tab.CALLS -> CallsScreen()
                Tab.SETTINGS -> SettingsScreen(themeMode, onThemeChange)
            }
        }
    }
}

@Composable
fun SettingsScreen(themeMode: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Theme", style = MaterialTheme.typography.titleMedium)
        ThemeMode.values().forEach { m ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { onThemeChange(m) },
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = themeMode == m, onClick = { onThemeChange(m) })
                Text(
                    when (m) {
                        ThemeMode.SYSTEM -> "System default"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    }
                )
            }
        }

        Text(
            "Your user ID (share with friends to chat or call)",
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(uid, style = MaterialTheme.typography.bodySmall)

        Button(
            onClick = {
                FirebaseAuth.getInstance().signOut()
                ChatClient.instance().disconnect(flushPersistence = true)
            },
            modifier = Modifier.padding(top = 24.dp)
        ) { Text("Sign out") }
    }
}
