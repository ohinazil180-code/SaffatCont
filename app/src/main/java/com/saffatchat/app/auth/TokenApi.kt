package com.saffatchat.app.auth

import com.saffatchat.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object TokenApi {
    /** Sends the Firebase ID token to our server and gets a Stream token back. */
    suspend fun fetchStreamToken(idToken: String, name: String): String =
        withContext(Dispatchers.IO) {
            val conn = URL("${BuildConfig.TOKEN_SERVER_URL}/token").openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Authorization", "Bearer $idToken")
                conn.doOutput = true
                conn.connectTimeout = 60_000
                conn.readTimeout = 60_000
                conn.outputStream.use { it.write(JSONObject().put("name", name).toString().toByteArray()) }
                if (conn.responseCode !in 200..299) error("Token server error ${conn.responseCode}")
                JSONObject(conn.inputStream.bufferedReader().readText()).getString("token")
            } finally {
                conn.disconnect()
            }
        }
}
