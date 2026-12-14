package com.saffatchat.app.auth

import android.app.Activity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.saffatchat.app.R
import com.saffatchat.app.SaffatApp
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private enum class AuthMode { SIGN_IN, SIGN_UP, FORGOT }

@Composable
fun AuthScreen() {
    val ctx = LocalContext.current
    val activity = ctx as Activity
    val auth = FirebaseAuth.getInstance()

    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    // Work runs in the app scope, so it finishes even after this screen is replaced.
    fun launchAuth(block: suspend () -> Unit) {
        busy = true
        message = null
        isError = true
        SaffatApp.appScope.launch {
            try {
                block()
            } catch (e: Exception) {
                message = e.localizedMessage ?: "Something went wrong"
            } finally {
                busy = false
            }
        }
    }

    val title = when (mode) {
        AuthMode.SIGN_IN -> "Sign in"
        AuthMode.SIGN_UP -> "Create account"
        AuthMode.FORGOT -> "Reset password"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "SaFFAtChAt",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(title, style = MaterialTheme.typography.titleMedium)

        if (mode == AuthMode.SIGN_UP) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            modifier = Modifier.fillMaxWidth()
        )
        if (mode != AuthMode.FORGOT) {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password (min 6 characters)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            enabled = !busy && email.isNotBlank() &&
                (mode == AuthMode.FORGOT || password.length >= 6) &&
                (mode != AuthMode.SIGN_UP || name.isNotBlank()),
            onClick = {
                when (mode) {
                    AuthMode.SIGN_IN -> launchAuth {
                        auth.signInWithEmailAndPassword(email.trim(), password).await()
                    }
                    AuthMode.SIGN_UP -> launchAuth {
                        SaffatApp.pendingName = name.trim()
                        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
                        result.user?.updateProfile(
                            UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()
                        )?.await()
                        result.user?.sendEmailVerification()?.await()
                    }
                    AuthMode.FORGOT -> launchAuth {
                        auth.sendPasswordResetEmail(email.trim()).await()
                        isError = false
                        message = "Password reset link sent to your email."
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                when (mode) {
                    AuthMode.SIGN_IN -> "Sign in"
                    AuthMode.SIGN_UP -> "Create account"
                    AuthMode.FORGOT -> "Send reset link"
                }
            )
        }

        when (mode) {
            AuthMode.SIGN_IN -> {
                TextButton(onClick = { mode = AuthMode.FORGOT }) { Text("Forgot password?") }
                TextButton(onClick = { mode = AuthMode.SIGN_UP }) { Text("New here? Create account") }
            }
            AuthMode.SIGN_UP -> TextButton(onClick = { mode = AuthMode.SIGN_IN }) {
                Text("Already have an account? Sign in")
            }
            AuthMode.FORGOT -> TextButton(onClick = { mode = AuthMode.SIGN_IN }) {
                Text("Back to sign in")
            }
        }

        if (mode != AuthMode.FORGOT) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            OutlinedButton(
                enabled = !busy,
                onClick = {
                    launchAuth {
                        val webClientId = ctx.getString(R.string.default_web_client_id)
                        val option = GetGoogleIdOption.Builder()
                            .setFilterByAuthorizedAccounts(false)
                            .setServerClientId(webClientId)
                            .build()
                        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
                        val result = CredentialManager.create(ctx).getCredential(ctx, request)
                        val googleCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                        val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                        auth.signInWithCredential(firebaseCred).await()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Continue with Google") }

            OutlinedButton(
                enabled = !busy,
                onClick = {
                    launchAuth {
                        val provider = OAuthProvider.newBuilder("github.com").build()
                        auth.startActivityForSignInWithProvider(activity, provider).await()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Continue with GitHub") }
        }

        if (busy) Text("Please wait...", style = MaterialTheme.typography.bodySmall)
        message?.let {
            Text(
                it,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        }
    }
}
