import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.compose")
}

kotlin {
    androidTarget {
        compilations.all {
            kotlinOptions.jvmTarget = "17"
        }
    }
    jvm("desktop")

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")
                implementation("com.squareup.okhttp3:okhttp:4.12.0")
            }
        }
        val androidMain by getting {
            dependencies {
                implementation("androidx.core:core-ktx:1.13.1")
                implementation("androidx.activity:activity-compose:1.9.0")
                implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
                implementation(platform("com.google.firebase:firebase-bom:25.0.0"))
                implementation("com.google.firebase:firebase-firestore")
                implementation("com.google.firebase:firebase-storage")
                implementation("com.google.mlkit:text-recognition:16.0.0")
                implementation("com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava")
            }
        }
        val desktopMain by getting {
            dependencies {
                implementation(compose.desktop.currentOs)
            }
        }
    }
}

configurations.all {
    exclude(group = "com.google.guava", module = "listenablefuture")
}

android {
    namespace = "com.mistral.studentcompanion"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.mistral.studentcompanion"
        minSdk = 26
        targetSdk = 34
        versionCode = 44
        versionName = "2.2.2"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.desktop {
    application {
        mainClass = "com.mistral.studentcompanion.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            packageName = "ALTEGO"
            packageVersion = "2.2.2"
            description = "ALTEGO — centralisation des cours, emploi du temps et projets"
            vendor = "ALTEGO"
            windows {
                menu = true
                shortcut = true
                upgradeUuid = "6f9a2c4e-8b3d-4f7a-9c21-0a1b2c3d4e5f"
                menuGroup = "ALTEGO"
                iconFile.set(project.file("icons/altego.ico"))
            }
        }
    }
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
} else {
    logger.lifecycle("google-services.json absent : construction sans plugin Google Services (backend local utilisé).")
}
