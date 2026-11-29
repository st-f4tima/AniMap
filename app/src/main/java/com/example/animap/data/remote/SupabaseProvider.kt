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
    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        requestTimeout = 30.seconds
        install(Storage)
        accessToken = {
            withTimeoutOrNull(5_000L) {
                Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
            }
        }
    }
}