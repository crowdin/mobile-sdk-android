// Builds a small Compose library with the Crowdin Gradle plugin and checks that the compiler
// plugin rewrites stringResource calls. It uses the SDK and plugins of this repository, published
// to ../build/compat-repo first. CI runs it once per supported Kotlin version: see the
// compiler-plugin-compat job in .github/workflows/basic.yml for the commands.

pluginManagement {
    repositories {
        maven(file("../build/compat-repo"))
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    // The same mapping as in website/docs/advanced-features/jetpack-compose.mdx.
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "com.crowdin.platform.gradle") {
                useModule("com.github.crowdin.mobile-sdk-android:crowdin-gradle-plugin:${requested.version}")
            }
        }
    }
}

val crowdinVersion: String = java.util.Properties()
    .apply { file("../gradle.properties").inputStream().use { load(it) } }
    .getProperty("crowdinVersion")

dependencyResolutionManagement {
    repositories {
        maven(file("../build/compat-repo"))
        google()
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
            version("kotlin", providers.gradleProperty("kotlinVersion").get())
            plugin("kotlinAndroid", "org.jetbrains.kotlin.android").versionRef("kotlin")
            plugin("crowdin", "com.crowdin.platform.gradle").version(crowdinVersion)
            library("localSdk", "com.github.crowdin.mobile-sdk-android", "sdk").version(crowdinVersion)
        }
    }
}

rootProject.name = "compiler-plugin-compat-test"
include(":lib")
