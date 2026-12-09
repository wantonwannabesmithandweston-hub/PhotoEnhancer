plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing values are supplied only by a trusted local build or a
// protected GitHub Actions run. Never store passwords or keystores in Git.
val releaseSigningStoreFile = System.getenv("ANDROID_SIGNING_STORE_FILE")
val releaseSigningStorePassword = System.getenv("ANDROID_SIGNING_STORE_PASSWORD")
val releaseSigningKeyAlias = System.getenv("ANDROID_SIGNING_KEY_ALIAS")
val releaseSigningKeyPassword = System.getenv("ANDROID_SIGNING_KEY_PASSWORD")
val releaseSigningConfigured = listOf(
    releaseSigningStoreFile,
    releaseSigningStorePassword,
    releaseSigningKeyAlias,
    releaseSigningKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.privatephoto.enhancer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.privatephoto.enhancer"
        minSdk = 26
        targetSdk = 35
        versionCode = 13
        versionName = "1.12"

        // This personal-use build targets the user's modern 64-bit Android phone.
        // Avoid bundling unused x86 and 32-bit native runtimes in the APK.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        if (releaseSigningConfigured) {
            create("release") {
                storeFile = file(releaseSigningStoreFile!!)
                storeType = "JKS"
                storePassword = releaseSigningStorePassword
                keyAlias = releaseSigningKeyAlias
                keyPassword = releaseSigningKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            // Keep the first stable personal release straightforward to debug.
            isMinifyEnabled = false
            if (releaseSigningConfigured) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(
            org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        )
    }
}

dependencies {
    // Persistent, on-device enhancement work
    implementation("androidx.work:work-runtime-ktx:2.12.0")

    // Local prompt parser unit tests (not packaged in the APK)
    testImplementation("junit:junit:4.13.2")

    // Existing Real-ESRGAN support
    implementation("com.google.android.gms:play-services-litert:17.0.0")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.31.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
}
