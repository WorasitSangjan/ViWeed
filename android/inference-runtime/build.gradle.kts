plugins {
    id("com.android.library")
}

android {
    namespace = "com.paperweed.inference"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // Keep the runtime's newer Kotlin metadata off the application's compile classpath.
    implementation(libs.litert)
    implementation(libs.litert.gpu)
}
