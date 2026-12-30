buildscript {
    dependencies {
        // Keeps the Kotlin version built into AGP in step with the Compose compiler plugin
        classpath(libs.kotlin.gradle.plugin)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
