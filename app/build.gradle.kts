plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
}
android {
 namespace = "com.aivishu.pet"
 compileSdk = 36
 val sideBySide = providers.gradleProperty("petSideBySide").orNull == "true"
 defaultConfig {
  applicationId = if (sideBySide) "com.aivishu.pet.next" else "com.aivishu.pet"
  minSdk = 30
  targetSdk = 36
  versionCode = 3
  versionName = "1.2.0"
  manifestPlaceholders["petLabel"] = if (sideBySide) "Vishu Pet 1.2" else "Vishu Pet"
 }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation("androidx.compose.runtime:runtime:1.7.8")
 implementation("androidx.compose.ui:ui-graphics:1.7.8")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
