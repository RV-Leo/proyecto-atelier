// Workaround for AGP AndroidLocationsException when both ANDROID_PREFS_ROOT and ANDROID_USER_HOME are set in environment
try {
    val processEnvClass = Class.forName("java.lang.ProcessEnvironment")
    val field = processEnvClass.getDeclaredField("theCaseInsensitiveEnvironment")
    field.isAccessible = true
    @Suppress("UNCHECKED_CAST")
    val map = field[null] as MutableMap<Any, Any>
    map.keys.removeIf { it.toString().equals("ANDROID_PREFS_ROOT", ignoreCase = true) }
} catch (_: Throwable) {
    // ignore
}

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Atelier"
include(":app")
 