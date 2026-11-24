package com.example.animap.data.remote

import com.example.animap.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import kotlinx.coroutines.tasks.await

object SupabaseProvider {
    val client: SupabaseClient = createSupabaseClient(
        supabaseUrl = BuildConfig.SUPABASE_URL,
        supabaseKey = BuildConfig.SUPABASE_ANON_KEY
    ) {
        install(Storage)
        accessToken = {
            Firebase.auth.currentUser?.getIdToken(false)?.await()?.token
        }
    }
}