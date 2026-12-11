import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Release signing: CI passes FREETIA_* env vars; locally an untracked keystore.properties works too. With neither,
// release builds are unsigned (fine for bundleStoreRelease checks; Play needs the bundle signed with the upload key).
val keystoreProps = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
fun signingValue(env: String, prop: String): String? = System.getenv(env) ?: keystoreProps.getProperty(prop)
val releaseKeystore: String? = signingValue("FREETIA_KEYSTORE_PATH", "storeFile")

android {
    namespace = "com.freetia.tv"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.freetia.tv"
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "1.0.4"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "distribution"
    productFlavors {
        // Sideload / GitHub build: pre-adds public community playlists on first run.
        create("foss") {
            dimension = "distribution"
            buildConfigField("String", "DEFAULT_PLAYLIST_NAME", "\"India\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_URL", "\"https://iptv-org.github.io/iptv/countries/in.m3u\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_REGION", "\"IN\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_2_NAME", "\"Telugu\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_2_URL", "\"https://iptv-org.github.io/iptv/languages/te.m3u\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_2_REGION", "\"IN\"")
        }
        // Play Store / Amazon Appstore build: store IPTV policies reject apps that bundle stream sources.
        create("store") {
            dimension = "distribution"
            buildConfigField("String", "DEFAULT_PLAYLIST_NAME", "\"\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_URL", "\"\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_REGION", "\"\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_2_NAME", "\"\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_2_URL", "\"\"")
            buildConfigField("String", "DEFAULT_PLAYLIST_2_REGION", "\"\"")
        }
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = signingValue("FREETIA_KEYSTORE_PASSWORD", "storePassword")
                keyAlias = signingValue("FREETIA_KEY_ALIAS", "keyAlias")
                keyPassword = signingValue("FREETIA_KEY_PASSWORD", "keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    ksp { arg("room.schemaLocation", "$projectDir/schemas") }

    lint {
        abortOnError = true
        warningsAsErrors = false
    }

    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.tv:tv-material:1.0.0")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    implementation("androidx.room:room-paging:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")
    implementation("androidx.paging:paging-compose:3.3.5")

    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    val media3 = "1.5.1"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-exoplayer-dash:$media3")
    implementation("androidx.media3:media3-datasource-okhttp:$media3")
    implementation("androidx.media3:media3-session:$media3")
    implementation("androidx.media3:media3-ui:$media3")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // QR encoder only (Apache-2.0); no camera or ML dependencies.
    implementation("com.google.zxing:core:3.5.3")
    // Play in-app updates for the store flavor only (ENGINEERING_STANDARDS §6 exception). It talks only to the Play Store
    // app on the device and collects nothing. The foss build stays free of proprietary libraries.
    add("storeImplementation", "com.google.android.play:app-update-ktx:2.1.0")

    testImplementation("junit:junit:4.13.2")
    // android.jar stubs org.json in unit tests; backup tests need the real implementation.
    testImplementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.room:room-testing:2.6.1")
    androidTestImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}
