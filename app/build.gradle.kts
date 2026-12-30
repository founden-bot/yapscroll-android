plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val languages = listOf("en", "de", "es", "fr", "it", "pt", "nl", "sv", "da", "nb", "pl", "tr", "ja", "ko", "uk", "cs", "fi", "hu", "ro", "el", "vi", "sk", "hr", "in", "ru", "ar", "iw", "th", "zh-rCN", "zh-rTW")

// Which store this edition is for: Google Play, or Amazon's Appstore with -Pstore=amazon. They differ in how Pro is paid, which is src/<store>, and in nothing else.
val store = (findProperty("store") as String?) ?: "play"
val amazon = store == "amazon"

android {
    namespace = "cc.yapcam.yapscroll"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "cc.yapcam.yapscroll"
        minSdk = 29
        targetSdk = 36
        versionCode = (System.getenv("BUILD_NUMBER") ?: "1").toInt()
        versionName = rootProject.file("VERSION").readText().trim()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64") }
    }
    androidResources { localeFilters += languages }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (amazon) proguardFile("proguard-amazon.pro")
            // Signed with the upload key where the release is made, never here (README).
        }
    }
    sourceSets {
        getByName("main") { kotlin.directories.add("src/$store/java") }
        if (amazon) {
            getByName("test") { kotlin.directories.add("src/amazonTest/java") }
            // The build type's files are laid over the app's own: Amazon's receiver in the manifest, and the lines that name the store.
            for (type in listOf("debug", "release")) getByName(type) { res.directories.add("src/amazon/res"); manifest.srcFile("src/amazon/AndroidManifest.xml") }
        } else {
            getByName("test") { kotlin.directories.add("src/playTest/java") }
            for (type in listOf("debug", "release")) getByName(type) { manifest.srcFile("src/play/AndroidManifest.xml") }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true; buildConfig = true }
    bundle { language { enableSplit = false } }
    testOptions { unitTests.all { it.testLogging { events("failed", "standardOut"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } } }
}

dependencies {
    // Fetched by tools/speech-library.sh: the project publishes its Android library as a file, not in a repository.
    implementation(files("libs/sherpa-onnx.aar"))
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.camera:camera-camera2:1.7.0")
    implementation("androidx.camera:camera-video:1.7.0")
    implementation("androidx.camera:camera-view:1.7.0")
    if (amazon) implementation("com.amazon.device:amazon-appstore-sdk:3.0.9")
    else {
        implementation("com.android.billingclient:billing:9.2.1")
        implementation("com.google.android.play:review:2.0.2")
        implementation("com.android.installreferrer:installreferrer:2.2")
    }
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.4.1")
}
