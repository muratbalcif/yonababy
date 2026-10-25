plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.yonababy.core.watchface"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    sourceSets.getByName("test").resources.srcDirs(
        "src/main/res/values",
        "../../app/src/main/res/values"
    )

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
}
