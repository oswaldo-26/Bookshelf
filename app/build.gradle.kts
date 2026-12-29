import java.net.URI
import java.util.Base64
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
val signingBundle = providers.environmentVariable("BOOKSHELF_SIGNING_BUNDLE").orNull?.takeIf { it.isNotBlank() }
val signingProperties = signingBundle?.let { encoded ->
    Properties().apply {
        load(Base64.getMimeDecoder().decode(encoded).inputStream())
    }
}
val stableReleaseKeystore = signingProperties?.let { properties ->
    val destination = layout.buildDirectory.file("signing/bookshelf-release.jks").get().asFile
    destination.parentFile.mkdirs()
    destination.writeBytes(Base64.getMimeDecoder().decode(properties.getProperty("keystoreBase64")))
    destination
}
android {
    namespace = "com.example.bookshelf"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.example.bookshelf"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.gradleProperty("releaseVersionCode").orNull?.toIntOrNull() ?: 1
        versionName = providers.gradleProperty("releaseVersion").orNull ?: "1.0"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    lint { disable += "NullSafeMutableLiveData" }
    if (signingProperties != null && stableReleaseKeystore != null) {
        signingConfigs {
            create("bookshelfRelease") {
                storeFile = stableReleaseKeystore
                storePassword = signingProperties.getProperty("storePassword")
                keyAlias = signingProperties.getProperty("keyAlias")
                keyPassword = signingProperties.getProperty("keyPassword")
            }
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("bookshelfRelease")
    }
}

android.applicationVariants.all {
    outputs.all {
        (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName = "Bookshelf.apk"
    }
}

val sherpaOnnxAar = layout.buildDirectory.file("libs/sherpa-onnx-2.0.4.aar").get().asFile
if (!sherpaOnnxAar.exists() || sherpaOnnxAar.length() < 1_000_000L) {
    sherpaOnnxAar.parentFile.mkdirs()
    val url = URI("https://huggingface.co/csukuangfj2/sherpa-onnx-libs/resolve/main/android/aar/sherpa-onnx-2.0.4.aar").toURL()
    url.openStream().use { input ->
        sherpaOnnxAar.outputStream().use { output -> input.copyTo(output) }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("dev.chrisbanes.haze:haze:1.3.1")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation(files(sherpaOnnxAar))
}
