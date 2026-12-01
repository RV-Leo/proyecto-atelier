package com.tecsup.atelier.data.remote.api

import com.tecsup.atelier.BuildConfig
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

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
            install(Auth)
            install(Postgrest)
            install(Storage)
        }
    }
}
