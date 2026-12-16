plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.eva.evaai"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.eva.evaai"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        val evaUrl = System.getenv("EVA_URL")?.takeIf { it.isNotBlank() }
            ?: (project.findProperty("EVA_URL") as String?)
            ?: "https://example.com"
        buildConfigField("String", "EVA_URL", "\"$evaUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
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
}
