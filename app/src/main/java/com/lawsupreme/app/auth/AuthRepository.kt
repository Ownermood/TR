package com.lawsupreme.app.auth

import com.lawsupreme.app.data.SupabaseClientProvider
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class AuthRepository {
    suspend fun restoreSession(): String? {
        if (!SupabaseClientProvider.isConfigured) return null
        val auth = SupabaseClientProvider.client.auth
        return when (auth.sessionStatus.value) {
            is SessionStatus.Authenticated -> auth.currentUserOrNull()?.id
            else -> null
        }
    }

    suspend fun signIn(email: String, password: String): String {
        val client = configuredClient()
        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        return client.auth.currentUserOrNull()?.id ?: error("Login succeeded but no user session was returned.")
    }

    suspend fun signUp(email: String, password: String): String? {
        val client = configuredClient()
        client.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        return client.auth.currentUserOrNull()?.id
    }

    suspend fun roleFor(userId: String): String {
        val profile = configuredClient().from("profiles").select {
            filter { eq("id", userId) }
        }.decodeSingle<kotlinx.serialization.json.JsonObject>()
        return profile["role"]?.jsonPrimitive?.content
            ?: error("The account profile has no role. Apply the Phase 1 database migration.")
    }

    suspend fun signOut() {
        if (SupabaseClientProvider.isConfigured) SupabaseClientProvider.client.auth.signOut()
    }

    private fun configuredClient() = SupabaseClientProvider.client
}
