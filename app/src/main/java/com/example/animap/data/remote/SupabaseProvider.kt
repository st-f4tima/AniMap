package com.example.animap.data.remote

import com.example.animap.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

object SupabaseProvider {
    @Volatile
    var forceRefreshNextToken: Boolean = false

    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        requestTimeout = 35.seconds
        install(Storage)
        accessToken = {
            val force = forceRefreshNextToken
            if (force) forceRefreshNextToken = false
            withTimeoutOrNull(8_000L) {
                Firebase.auth.currentUser?.getIdToken(force)?.await()?.token
            }
        }
    }
}