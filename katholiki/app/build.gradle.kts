import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing. Put your key details in keystore.properties (never commit it). Without that file
// the release APK is built unsigned, which is what F-Droid expects (it signs the app itself).
val keystore = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasReleaseKey = keystore.getProperty("storeFile")?.let { rootProject.file(it).exists() } == true

android {
    namespace = "com.nsp.katholiki"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nsp.katholiki"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (hasReleaseKey) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseKey) signingConfig = signingConfigs.getByName("release")
            vcsInfo.include = false
        }
    }

    // F-Droid does not allow the encrypted Google dependency block in the APK.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "DebugProbesKt.bin", "kotlin-tooling-metadata.json", "/META-INF/*.version")
        }
    }
    // Bible and commentary text compresses well; keep it compressed inside the APK.
    androidResources {
        noCompress += listOf<String>()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        buildConfig = true
    }
    lint {
        // The app is deliberately framework-only (no AndroidX) to stay small and run on Android 5.
        disable += setOf("GradleDependency", "OldTargetApi", "SetTextI18n", "HardcodedText")
        abortOnError = false
    }
}

dependencies {
    // XZ decoder for the bundled text packs (public domain / 0BSD, pure Java, ~60 KB after shrinking)
    implementation("org.tukaani:xz:1.10")
    testImplementation("junit:junit:4.13.2")
}
