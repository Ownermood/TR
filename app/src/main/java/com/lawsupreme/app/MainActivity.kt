package com.lawsupreme.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.lawsupreme.app.auth.AuthRepository
import com.lawsupreme.app.data.SupabaseClientProvider
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    LawSupremeApp()
                }
            }
        }
    }
}

private sealed interface AppScreen {
    data object Loading : AppScreen
    data object Auth : AppScreen
    data class Home(val role: String, val userId: String) : AppScreen
}

@Composable
private fun LawSupremeApp() {
    val repository = remember { AuthRepository() }
    val scope = rememberCoroutineScope()
    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Loading) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (!SupabaseClientProvider.isConfigured) {
            screen = AppScreen.Auth
        } else {
            runCatching { repository.restoreSession() }
                .onSuccess { userId ->
                    screen = if (userId == null) AppScreen.Auth else {
                        runCatching { AppScreen.Home(repository.roleFor(userId), userId) }
                            .getOrElse { error = it.message; AppScreen.Auth }
                    }
                }
                .onFailure { error = it.message; screen = AppScreen.Auth }
        }
    }

    when (val current = screen) {
        AppScreen.Loading -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { CircularProgressIndicator() }
        AppScreen.Auth -> AuthScreen(
            busy = busy, error = error, info = info,
            onSubmit = { email, password, createAccount ->
                scope.launch {
                    busy = true; error = null; info = null
                    runCatching {
                        if (createAccount) repository.signUp(email, password) else repository.signIn(email, password)
                    }.onSuccess { userId ->
                        if (userId == null) info = "Check your email to confirm your account, then sign in."
                        else screen = AppScreen.Home(repository.roleFor(userId), userId)
                    }.onFailure { error = it.message ?: "Authentication failed." }
                    busy = false
                }
            }
        )
        is AppScreen.Home -> HomeScreen(current.role, current.userId) {
            scope.launch {
                busy = true
                runCatching { repository.signOut() }.onSuccess { screen = AppScreen.Auth }.onFailure { error = it.message }
                busy = false
            }
        }
    }
}

@Composable
private fun AuthScreen(
    busy: Boolean,
    error: String?,
    info: String?,
    onSubmit: (String, String, Boolean) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var createAccount by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 36.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        LawSupremeHero()
        Spacer(Modifier.height(24.dp))
        Text(if (createAccount) "Create your student account" else "Welcome back", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(24.dp))
        OutlinedTextField(email, { email = it }, Modifier.fillMaxWidth(), label = { Text("Email") }, singleLine = true)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
        Spacer(Modifier.height(20.dp))
        Button(onClick = { onSubmit(email, password, createAccount) }, Modifier.fillMaxWidth(), enabled = !busy && email.isNotBlank() && password.length >= 6) {
            Text(if (busy) "Please wait…" else if (createAccount) "Sign up" else "Sign in")
        }
        TextButton(onClick = { createAccount = !createAccount }) {
            Text(if (createAccount) "Already registered? Sign in" else "New student? Create an account")
        }
        if (!SupabaseClientProvider.isConfigured) {
            Spacer(Modifier.height(12.dp))
            Text("Backend setup required: add the Supabase project URL and publishable key to local.properties.", style = MaterialTheme.typography.bodyMedium)
        }
        info?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp)) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
    }
}

@Composable
private fun HomeScreen(role: String, userId: String, onSignOut: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
        LawSupremeHero()
        Spacer(Modifier.height(20.dp))
        Text(if (role == "owner") "Owner account" else "Student account", style = MaterialTheme.typography.titleMedium)
        Text("Role is loaded from the protected account profile.", style = MaterialTheme.typography.bodyMedium)
        Text("Account: ${userId.take(8)}…", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(24.dp))
        Text("Your courses and lessons will appear here in Phase 2.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onSignOut) { Text("Sign out") }
    }
}

@Composable
private fun LawSupremeHero() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(184.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        Image(
            painter = painterResource(R.drawable.law_supreme_hero),
            contentDescription = "Golden scales of justice resting on law books",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(listOf(Color(0xC9071429), Color(0x00071429))))
        )
        Column(
            Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text("LAW SUPREME", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.height(4.dp))
            Text(
                "CLAT  •  AILET  •  LAW ENTRANCE",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFF3CC7A)
            )
            Spacer(Modifier.height(8.dp))
            Text("Your future in law starts here.", style = MaterialTheme.typography.bodyMedium, color = Color.White)
        }
    }
}
