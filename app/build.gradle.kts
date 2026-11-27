plugins { id("com.android.application") }

android {
    namespace = "com.blackfox.nokiaoptimizer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.blackfox.nokiaoptimizer"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "1.2"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
