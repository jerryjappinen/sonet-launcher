plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Release versions come from the git tag (see docs/RELEASING.md): the release workflow passes
// -Psonet.versionName=1.2.3 -Psonet.versionCode=1002003. Local builds are "dev" builds.
val sonetVersionName = providers.gradleProperty("sonet.versionName").orElse("dev").get()
val sonetVersionCode = providers.gradleProperty("sonet.versionCode").map(String::toInt).orElse(1).get()

// Release signing key, from the environment so it never touches the repository. Without it,
// release builds are unsigned (fine for checking that they build, not for publishing).
val signingStoreFile = providers.environmentVariable("SONET_KEYSTORE_FILE").orNull
val signingStorePassword = providers.environmentVariable("SONET_KEYSTORE_PASSWORD").orNull
val signingKeyAlias = providers.environmentVariable("SONET_KEY_ALIAS").orNull
val signingKeyPassword = providers.environmentVariable("SONET_KEY_PASSWORD").orNull
val hasReleaseSigning = listOf(signingStoreFile, signingStorePassword, signingKeyAlias, signingKeyPassword)
    .all { !it.isNullOrEmpty() }

android {
    namespace = "com.lateralnord.sonetlauncher"
    compileSdk {
        // 37.1: Compose 1.13 needs it to compile. targetSdk stays at 37.
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.lateralnord.sonetlauncher"
        minSdk = 33
        targetSdk = 37
        versionCode = sonetVersionCode
        versionName = sonetVersionName

    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(signingStoreFile!!)
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            // Shrink and optimize the whole app with R8. (Limiting it to the libraries with
            // packageScope renamed Kotlin classes that the app's code extends, and the release
            // build crashed on start.)
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    androidResources {
        // Lists Sonet's languages in Android's settings, where each app can have its own. They're
        // the ones that have a values folder: see docs/TRANSLATING.md.
        generateLocaleConfig = true
    }
    testOptions {
        // So that tests can give the stores saved files to read: see SavedFiles.kt.
        unitTests.isReturnDefaultValues = true
    }
    lint {
        // Text that's missing in a language fails the build, as it does when it's left over.
        error += listOf("MissingTranslation", "ExtraTranslation", "MissingQuantity", "ImpliedQuantity", "StringFormatMatches", "StringFormatCount")
    }
    dependenciesInfo {
        // The dependency list is encrypted for Google Play only: keep it out of the APK that's
        // published on GitHub, but in the bundle uploaded to Play.
        includeInApk = false
        includeInBundle = true
    }
}

// A library from anyone new, or under another license, also goes in Sonet's list of open-source
// licenses: licensed_libraries in strings.xml.
dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    // Material brings an older one, which can't make a shape from curves.
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    // Gemini Nano, on phones that have it. What it adds to the manifest is taken out again there.
    implementation(libs.mlkit.genai.prompt)
    testImplementation(libs.junit)
    // Only for tests: on a phone, it's part of Android.
    testImplementation(libs.json)
}