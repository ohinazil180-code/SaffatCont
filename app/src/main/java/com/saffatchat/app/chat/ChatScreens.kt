package com.saffatchat.app.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import io.getstream.chat.android.client.ChatClient
import io.getstream.chat.android.compose.ui.channels.ChannelsScreen
import io.getstream.chat.android.compose.ui.messages.MessagesScreen
import io.getstream.chat.android.compose.viewmodel.messages.MessagesViewModelFactory

@Composable
fun ChatListScreen(onOpen: (String) -> Unit) {
    var showNew by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Box(Modifier.fillMaxSize()) {
        ChannelsScreen(
            title = "SaFFAtChAt",
            onChannelClick = { channel -> onOpen(channel.cid) }
        )
        FloatingActionButton(
            onClick = { showNew = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
        ) { Icon(Icons.Default.Add, contentDescription = "New chat") }
    }

    if (showNew) {
        NewChatDialog(
            error = error,
            onDismiss = {
                showNew = false
                error = null
            },
            onCreate = { friendId ->
                createDirectChat(
                    friendId,
                    onSuccess = { cid ->
                        showNew = false
                        error = null
                        onOpen(cid)
                    },
                    onError = { error = it }
                )
            }
        )
    }
}

/** A stable channel id for two users, so both people open the same chat. */
fun directChannelId(a: String, b: String): String = "dm-" + listOf(a, b).sorted().joinToString("_")

fun createDirectChat(friendId: String, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
    val me = FirebaseAuth.getInstance().currentUser?.uid ?: return onError("Not signed in")
    val target = friendId.trim()
    if (target.isEmpty() || target == me) return onError("Enter a friend's user ID")
    val channelId = directChannelId(me, target)
    ChatClient.instance()
        .createChannel(
            channelType = "messaging",
            channelId = channelId,
            memberIds = listOf(me, target),
            extraData = emptyMap()
        )
        .enqueue { result ->
            if (result.isSuccess) onSuccess("messaging:$channelId")
            else onError("Could not create chat. Check the friend's user ID.")
        }
}

@Composable
private fun NewChatDialog(error: String?, onDismiss: () -> Unit, onCreate: (String) -> Unit) {
    var friendId by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start a chat") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Paste your friend's user ID from their Settings screen.")
                OutlinedTextField(
                    value = friendId,
                    onValueChange = { friendId = it },
                    label = { Text("Friend's user ID") },
                    singleLine = true
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onCreate(friendId) }) { Text("Start") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ChatRoom(cid: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    MessagesScreen(
        viewModelFactory = MessagesViewModelFactory(context = ctx, channelId = cid),
        onBackPressed = onBack
    )
}
