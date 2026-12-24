plugins {
    alias(libs.plugins.android.application)
}

// Without the Firebase configuration the app can compile, but remains locked.
if (file("google-services.json").isFile) apply(plugin = "com.google.gms.google-services")
val metaId = providers.gradleProperty("ONGTRE_FACEBOOK_APP_ID").orNull.orEmpty()
val metaClient = providers.gradleProperty("ONGTRE_FACEBOOK_CLIENT_TOKEN").orNull.orEmpty()

android {
    namespace = "com.example.ongtre"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.ongtre"
        minSdk = 24
        targetSdk = 37
        versionCode = 4
        versionName = "2.1.1"
        resValue("string", "facebook_app_id", metaId)
        resValue("string", "facebook_client_token", metaClient)
        resValue("string", "fb_login_protocol_scheme", "fb" + metaId)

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
