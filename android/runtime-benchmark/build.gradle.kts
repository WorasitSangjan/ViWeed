plugins {
    alias(libs.plugins.android.application)
}

val runtimeVersion = providers.gradleProperty("liteRtBenchmarkVersion").getOrElse("2.3.0")

android {
    namespace = "com.paperweed.runtimebenchmark"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.paperweed.runtimebenchmark"
        minSdk = 26
        targetSdk = 37
        buildConfigField("String", "RUNTIME_VERSION", "\"$runtimeVersion\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures { buildConfig = true }
}

dependencies {
    implementation("com.google.ai.edge.litert:litert:$runtimeVersion")
    implementation("com.google.ai.edge.litert:litert-gpu:$runtimeVersion")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation("androidx.test:runner:1.5.2")
}
