plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val ciVersionCode = providers.gradleProperty("versionCode").orNull?.toIntOrNull()
val ciVersionName = providers.gradleProperty("versionName").orNull
val fixedKeystore = file("tmteclas-fixed.jks")

// Endpoints configuráveis sem alterar o código Kotlin:
// ./gradlew assembleRelease -PupdateManifestUrl=https://... -PupdateReleaseApiUrl=https://...
val updateManifestUrl = providers.gradleProperty("updateManifestUrl").orNull
    ?: "https://github.com/Tiagoimpo/TMTeclas/releases/latest/download/update.json"
val updateReleaseApiUrl = providers.gradleProperty("updateReleaseApiUrl").orNull
    ?: "https://api.github.com/repos/Tiagoimpo/TMTeclas/releases/latest"
fun quotedBuildConfig(value: String): String =
    "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""


android {
    namespace = "com.tmteclas.app"
    compileSdk = 35

    signingConfigs {
        create("tmFixed") {
            if (fixedKeystore.exists()) {
                storeFile = fixedKeystore
                storePassword = "tmteclas123"
                keyAlias = "tmteclas"
                keyPassword = "tmteclas123"
            }
        }
    }

    defaultConfig {
        applicationId = "com.tmteclas.app"
        minSdk = 24
        targetSdk = 35
        versionCode = ciVersionCode ?: System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = ciVersionName ?: "1.0.1"

        buildConfigField("String", "UPDATE_MANIFEST_URL", quotedBuildConfig(updateManifestUrl))
        buildConfigField("String", "UPDATE_RELEASE_API_URL", quotedBuildConfig(updateReleaseApiUrl))

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17", "-fexceptions", "-frtti")
                arguments += listOf("-DANDROID_STL=c++_shared")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (fixedKeystore.exists()) signingConfig = signingConfigs.getByName("tmFixed")
        }
        getByName("release") {
            isMinifyEnabled = false
            if (fixedKeystore.exists()) signingConfig = signingConfigs.getByName("tmFixed")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
        prefab = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("com.google.oboe:oboe:1.9.3")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
