import org.jetbrains.kotlin.gradle.plugin.getKotlinPluginVersion

plugins {
    // The Crowdin plugin must be applied before the Compose plugin.
    alias(libs.plugins.crowdin)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinCompose)
}

android {
    namespace = "com.crowdin.compat"
    compileSdk = 36
    defaultConfig {
        minSdk = 24
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.localSdk)
}

// Checks the compiled classes: the plugin is on in debug builds and off in release builds.
tasks.register("verifyCrowdinTransform") {
    dependsOn("compileDebugKotlin", "compileReleaseKotlin")

    val requestedKotlin = providers.gradleProperty("kotlinVersion").get()
    val usedKotlin = getKotlinPluginVersion()
    val classesDir = layout.buildDirectory.dir("intermediates/built_in_kotlinc")

    doLast {
        check(usedKotlin == requestedKotlin) {
            "Built with Kotlin $usedKotlin, but Kotlin $requestedKotlin was requested"
        }

        // Class files store referenced class and method names as plain strings.
        fun classText(variant: String): String {
            val dir = classesDir.get().dir("$variant/compile${variant.replaceFirstChar(Char::uppercase)}Kotlin/classes").asFile
            val files = dir.walk().filter { it.name.endsWith(".class") }.toList()
            check(files.isNotEmpty()) { "No class files in $dir" }
            return files.joinToString("\n") { it.readText(Charsets.ISO_8859_1) }
        }

        val composeStrings = "androidx/compose/ui/res/StringResources_androidKt"
        val crowdinCompose = "com/crowdin/platform/compose/"

        val debug = classText("debug")
        check(crowdinCompose in debug && "crowdinString" in debug && "crowdinPluralString" in debug) {
            "Debug build: stringResource calls were not replaced with Crowdin calls"
        }
        check(composeStrings !in debug) {
            "Debug build: some stringResource calls were not replaced"
        }

        val release = classText("release")
        check(crowdinCompose !in release && composeStrings in release) {
            "Release build: the Crowdin plugin changed the code, but it is off for release builds"
        }

        println("Crowdin compiler plugin works with Kotlin $usedKotlin")
    }
}
