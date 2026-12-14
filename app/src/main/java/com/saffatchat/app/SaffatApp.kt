package com.saffatchat.app

import android.app.Application
import com.google.firebase.FirebaseApp
import io.getstream.chat.android.client.ChatClient
import io.getstream.chat.android.client.logger.ChatLogLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class SaffatApp : Application() {
    companion object {
        /** Lives as long as the app, so auth work is not cancelled when a screen changes. */
        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

        /** Name from the sign-up form. Used once, right after account creation. */
        @Volatile
        var pendingName: String? = null
    }

    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        // Only the public API key lives on the phone. The secret stays on the server.
        ChatClient.Builder(BuildConfig.STREAM_API_KEY, this)
            .logLevel(ChatLogLevel.ERROR)
            .build()
    }
}
