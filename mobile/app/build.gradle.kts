import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val localConfig = Properties().apply {
    val configFile = rootProject.file("local.properties")
    if (configFile.isFile) configFile.inputStream().use(::load)
}

fun buildConfigString(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

android {
    namespace = "com.tecsup.atelier"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.tecsup.atelier"
        minSdk = 24
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"

        buildConfigField("String", "SUPABASE_URL", buildConfigString(localConfig.getProperty("SUPABASE_URL", "https://nyhnchmjptviwvdxgror.supabase.co")))
        buildConfigField("String", "SUPABASE_STORAGE_BUCKET", buildConfigString(localConfig.getProperty("SUPABASE_STORAGE_BUCKET", "atelier-media")))
        buildConfigField("String", "ATELIER_API_BASE_URL", buildConfigString(localConfig.getProperty("ATELIER_API_BASE_URL", "http://10.0.2.2:8080/")))
        buildConfigField("String", "ATELIER_API_USER", buildConfigString(localConfig.getProperty("ATELIER_API_USER", "atelier")))
        buildConfigField("String", "ATELIER_API_PASSWORD", buildConfigString(localConfig.getProperty("ATELIER_API_PASSWORD", "atelier-dev")))
        buildConfigField("String", "GEMINI_API_KEY", buildConfigString(localConfig.getProperty("GEMINI_API_KEY", "")))
        buildConfigField("String", "POLLINATIONS_API_KEY", buildConfigString(localConfig.getProperty("POLLINATIONS_API_KEY", localConfig.getProperty("IMAGE_GENERATION_API_KEY", ""))))
        buildConfigField("String", "IMAGE_GENERATION_API_KEY", buildConfigString(localConfig.getProperty("IMAGE_GENERATION_API_KEY", "")))
        buildConfigField(
            "String",
            "SUPABASE_PUBLISHABLE_KEY",
            buildConfigString(localConfig.getProperty("SUPABASE_PUBLISHABLE_KEY", ""))
        )

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            manifestPlaceholders["allowCleartextTraffic"] = "true"
        }
        release {
            manifestPlaceholders["allowCleartextTraffic"] = "false"
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(platform(libs.androidx.compose.bom))
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.storage)
    implementation(libs.supabase.postgrest)
    implementation(libs.ktor.client.android)
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Hilt Dependency Injection
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)

    // Retrofit & Networking para conexion API IA
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
