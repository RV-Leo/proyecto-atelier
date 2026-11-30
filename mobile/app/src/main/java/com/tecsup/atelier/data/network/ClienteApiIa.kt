package com.tecsup.atelier.data.network

import com.tecsup.atelier.BuildConfig
import com.tecsup.atelier.data.remote.api.ServicioApiIa
import okhttp3.Credentials
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Cliente móvil del backend Atelier. Las claves de Gemini/Pollinations viven solo en el servidor. */
object ClienteApiIa {
    private val interceptorAutenticacion = Interceptor { chain ->
        val request = chain.request().newBuilder()
        .header("Content-Type", "application/json")
        .apply {
            if (BuildConfig.ATELIER_API_USER.isNotBlank() && BuildConfig.ATELIER_API_PASSWORD.isNotBlank()) {
                header(
                "Authorization",
                Credentials.basic(BuildConfig.ATELIER_API_USER, BuildConfig.ATELIER_API_PASSWORD)
                )
            }
        }
        .build()
        chain.proceed(request)
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
        .addInterceptor(interceptorAutenticacion)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    }

    val servicio: ServicioApiIa by lazy {
        Retrofit.Builder()
        .baseUrl(BuildConfig.ATELIER_API_BASE_URL)
        .client(httpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(ServicioApiIa::class.java)
    }
}
