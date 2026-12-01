package com.tecsup.atelier.data.remote.api

import com.tecsup.atelier.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import com.google.android.gms.tasks.Task
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object SupabaseClientProvider {
    val client by lazy {
        val url = BuildConfig.SUPABASE_URL.trim()
        val key = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()

        require(url.startsWith("https://")) {
            "Configura SUPABASE_URL en local.properties con la URL del proyecto."
        }
        require(key.startsWith("sb_publishable_")) {
            "Configura SUPABASE_PUBLISHABLE_KEY en local.properties con la clave publicable."
        }

        createSupabaseClient(supabaseUrl = url, supabaseKey = key) {
            accessToken = {
                FirebaseAuth.getInstance().currentUser
                    ?.getIdToken(false)
                    ?.awaitResult()
                    ?.token
            }
            install(Postgrest)
        }
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (!continuation.isActive) return@addOnCompleteListener
        if (task.isSuccessful) continuation.resume(task.result)
        else continuation.resumeWithException(task.exception ?: IllegalStateException("Firebase no pudo emitir el token."))
    }
}
