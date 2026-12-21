plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    // Captures d'écran des composants Compose, générées sans téléphone (tests JVM).
    id("app.cash.paparazzi") version "1.3.5" apply false
}
