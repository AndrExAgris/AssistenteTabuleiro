// O Kotlin vem embutido no Android Gradle Plugin 9 (built-in Kotlin): não se aplica org.jetbrains.kotlin.android.
// Os plugins do compilador do Compose e da serialização continuam separados.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
