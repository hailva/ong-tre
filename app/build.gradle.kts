import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
}

// Without the Firebase configuration the app can compile, but remains locked.
if (file("google-services.json").isFile) apply(plugin = "com.google.gms.google-services")
// Keep local Android SDK settings separate from the Firebase provider's server-only App Secret.
val metaSettings = Properties().apply {
    providers.fileContents(rootProject.layout.projectDirectory.file("facebook.properties"))
        .asText.orNull?.reader()?.use { load(it) }
}
fun metaSetting(name: String) = providers.gradleProperty(name).orNull?.takeIf { it.isNotBlank() }
    ?.trim() ?: metaSettings.getProperty(name, "").trim()
val metaId = metaSetting("ONGTRE_FACEBOOK_APP_ID")
val metaClient = metaSetting("ONGTRE_FACEBOOK_CLIENT_TOKEN")
val metaReady = metaId.matches(Regex("[0-9]+")) && metaClient.matches(Regex("[a-zA-Z0-9_-]+"))
if (!metaReady && (metaId.isNotEmpty() || metaClient.isNotEmpty())) {
    logger.warn("Facebook Login requires a numeric App ID and a Client Token. Check facebook.properties.")
}

android {
    namespace = "com.example.ongtre"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.ongtre"
        minSdk = 24
        targetSdk = 37
        versionCode = 7
        versionName = "2.4"
        resValue("string", "facebook_app_id", if (metaReady) metaId else "")
        resValue("string", "facebook_client_token", if (metaReady) metaClient else "")
        resValue("string", "fb_login_protocol_scheme", if (metaReady) "fb$metaId" else "ongtre-facebook-disabled")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures { resValues = true }
    testOptions { unitTests.isIncludeAndroidResources = true }
    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation(platform("com.google.firebase:firebase-bom:35.3.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("com.facebook.android:facebook-login:18.1.3")
    implementation("com.google.code.gson:gson:2.13.2")
    implementation(libs.appcompat)
    implementation(libs.material)
    testImplementation(libs.junit)
    testImplementation("org.robolectric:robolectric:4.16.1")
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
