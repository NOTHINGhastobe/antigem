import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm") version libs.versions.kotlin.get()
    alias(libs.plugins.compose.compiler)
    id("org.jetbrains.compose") version "1.12.2"
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:${libs.versions.coroutines.get()}")
}

compose.desktop {
    application {
        mainClass = "ai.antigem.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "AntiGem"
            // Development packaging only. Desktop releases will have their own version policy.
            packageVersion = "1.0.0"
            macOS {
                bundleID = "ai.antigem.desktop"
            }
        }
    }
}
