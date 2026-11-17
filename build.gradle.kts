// Ownly — root build file
// AGP 9.x uses built-in Kotlin, so no org.jetbrains.kotlin.android plugin here.
// We pin KGP via the buildscript classpath so the Compose compiler plugin version matches exactly.
buildscript {
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.21")
    }
}

plugins {
    id("com.android.application") version "9.5.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("com.google.gms.google-services") version "4.6.0" apply false
}
