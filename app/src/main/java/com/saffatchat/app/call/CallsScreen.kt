package com.saffatchat.app.call

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.getstream.video.android.compose.ui.components.call.activecall.CallContent
import io.getstream.video.android.core.StreamVideo

/**
 * Start or join a call by room ID. Both friends type the same room ID.
 * Ringing on a locked phone needs the push setup described in the README.
 */
@Composable
fun CallsScreen() {
    var roomId by rememberSaveable { mutableStateOf("") }
    var activeRoom by rememberSaveable { mutableStateOf<String?>(null) }

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { }
    LaunchedEffect(Unit) {
        permissions.launch(
            arrayOf(
                Manifest.permission.CAMERA,
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.BLUETOOTH_CONNECT
            )
        )
    }

    val room = activeRoom
    if (room == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Video or audio call", style = MaterialTheme.typography.titleMedium)
            Text("Type a room ID and share it with your friend. Both of you join the same room.")
            OutlinedTextField(
                value = roomId,
                onValueChange = { roomId = it.filter { c -> c.isLetterOrDigit() || c == '-' || c == '_' } },
                label = { Text("Room ID (letters, digits)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                enabled = roomId.isNotBlank(),
                onClick = { activeRoom = roomId.trim() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Start or join call") }
        }
    } else {
        val call = remember(room) { StreamVideo.instance().call("default", room) }
        LaunchedEffect(room) { call.join(create = true) }
        CallContent(
            call = call,
            onBackPressed = {
                call.leave()
                activeRoom = null
            }
        )
    }
}
