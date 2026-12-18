plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
}
android {
 namespace = "com.aivishu.pet"
 compileSdk = 36
 defaultConfig { applicationId = "com.aivishu.pet"; minSdk = 30; targetSdk = 36; versionCode = 1; versionName = "1.0.0" }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation("androidx.compose.runtime:runtime:1.7.8")
 implementation("androidx.compose.ui:ui-graphics:1.7.8")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
