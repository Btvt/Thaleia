plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

room {
    schemaDirectory("$projectDir/schemas")
}

val appVersionName = providers.gradleProperty("appVersionName")
    .orNull
    ?.trim()
    ?.takeIf { it.isNotEmpty() }
    ?: "0.4.0"

fun versionCodeFor(versionName: String): Int {
    val parts = versionName.substringBefore('-').substringBefore('+').split('.')
    val major = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0
    val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0
    return major * 10_000 + minor * 100 + patch
}

val resolvedVersionCode = providers.gradleProperty("appVersionCode")
    .orNull
    ?.toIntOrNull()
    ?: versionCodeFor(appVersionName)

val releaseKeystorePath = System.getenv("THALEIA_KEYSTORE_PATH")
val releaseKeystorePassword = System.getenv("THALEIA_KEYSTORE_PASSWORD")
val releaseKeyAlias = System.getenv("THALEIA_KEY_ALIAS")
val releaseKeyPassword = System.getenv("THALEIA_KEY_PASSWORD")
val hasReleaseSigning = !releaseKeystorePath.isNullOrBlank() &&
    !releaseKeystorePassword.isNullOrBlank() &&
    !releaseKeyAlias.isNullOrBlank() &&
    !releaseKeyPassword.isNullOrBlank()

android {
    namespace = "com.paper.thaleia"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.paper.thaleia"
        minSdk = 26
        targetSdk = 37
        versionCode = resolvedVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storePassword = releaseKeystorePassword!!
                keyAlias = releaseKeyAlias!!
                keyPassword = releaseKeyPassword!!
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }
    flavorDimensions += "store"
    productFlavors {
        // GitHub releases: keeps the optional GitHub update check.
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "UPDATE_CHECK_ENABLED", "true")
        }
        // Google Play: Play handles updates. No update check and no network permission.
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "UPDATE_CHECK_ENABLED", "false")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.sqlcipher.android)
    implementation(libs.androidx.security.crypto)
    implementation(libs.androidx.webkit)
    implementation(libs.zxing.core)
    implementation(libs.zxing.android.embedded)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}