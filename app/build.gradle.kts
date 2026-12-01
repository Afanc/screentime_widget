plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val ciRunNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0
val signingKeystore = System.getenv("SCREEN_TIME_SIGNING_KEYSTORE")
val signingPassword = System.getenv("SCREEN_TIME_SIGNING_PASSWORD")

android {
    namespace = "com.example.screentimerbar"
    compileSdk = 35
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    defaultConfig {
        applicationId = "com.example.screentimerbar"
        minSdk = 26
        targetSdk = 35
        versionCode = 5 + ciRunNumber
        versionName = if (ciRunNumber > 0) "1.4.$ciRunNumber" else "1.4"
    }
    signingConfigs {
        if (signingKeystore != null && signingPassword != null) {
            create("release") {
                storeFile = file(signingKeystore)
                storePassword = signingPassword
                keyAlias = "screentime"
                keyPassword = signingPassword
            }
        }
    }
    buildTypes {
        getByName("release") {
            if (signingKeystore != null && signingPassword != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}
dependencies {
    testImplementation("junit:junit:4.13.2")
}
