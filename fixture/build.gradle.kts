plugins { id("com.android.application") }
android {
 namespace = "test.pet.fixture"
 compileSdk = 36
 defaultConfig { minSdk = 30; targetSdk = 36; versionCode = 1; versionName = "1" }
 flavorDimensions += "channel"
 productFlavors {
  create("wa") { dimension = "channel"; applicationId = "com.whatsapp" }
  create("ig") { dimension = "channel"; applicationId = "com.instagram.android" }
 }
}
