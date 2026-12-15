plugins {
    alias(libs.plugins.androidLibrary) apply false
    // Puts the requested Kotlin Gradle plugin, and with it the compiler, on the build classpath.
    // AGP's built-in Kotlin support uses it.
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.kotlinCompose) apply false
    alias(libs.plugins.crowdin) apply false
}
