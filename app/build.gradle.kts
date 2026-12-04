plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// شماره‌ی نسخه روی گیت‌هاب با هر بیلد خودکار بالا می‌ره تا نسخه‌ی جدید روی قبلی نصب (آپدیت) بشه
val buildNo = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
// شماره‌ی نسخه بر اساس زمان: هر بیلد جدید همیشه از قبلی بزرگ‌تره و روی نصب قبلی آپدیت می‌شه
val stamp = (System.currentTimeMillis() / 60000L).toInt()

android {
    namespace = "com.example.studystreak"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.konkooryar.app"
        minSdk = 26
        targetSdk = 34
        versionCode = stamp
        versionName = "2.$buildNo"
    }
    signingConfigs {
        create("fixed") {
            storeFile = rootProject.file("keystore/konkooryar.jks")
            storePassword = "konkooryar123"
            keyAlias = "konkooryar"
            keyPassword = "konkooryar123"
        }
    }
    buildTypes {
        getByName("release") { signingConfig = signingConfigs.getByName("fixed"); isMinifyEnabled = false }
        getByName("debug") { signingConfig = signingConfigs.getByName("fixed") }
    }
    lint { abortOnError = false; checkReleaseBuilds = false }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.work:work-runtime-ktx:2.9.0")
    implementation("androidx.core:core-ktx:1.13.1")
}
