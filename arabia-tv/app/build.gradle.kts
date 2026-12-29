plugins { id("com.android.application") }
// Permanent signing key, supplied by CI secrets. Without it the build falls back to a throwaway debug key.
val keystorePath: String? = System.getenv("ARABIA_KEYSTORE_FILE")?.takeIf { it.isNotBlank() }
android {
    namespace = "it.mourad.arabiatv"
    compileSdk = 36
    defaultConfig {
        applicationId = "it.mourad.arabiatvradio"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "1.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    signingConfigs {
        if (keystorePath != null) create("permanent") {
            storeFile = file(keystorePath)
            storePassword = System.getenv("ARABIA_KEYSTORE_PASSWORD")
            keyAlias = "arabiatv"
            keyPassword = System.getenv("ARABIA_KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName(if (keystorePath != null) "permanent" else "debug")
        }
    }
    lint { abortOnError = true }
}
dependencies {
    implementation("androidx.activity:activity:1.10.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.1")
    implementation("androidx.media3:media3-ui:1.11.1")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
