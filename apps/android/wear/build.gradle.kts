plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.yonababy.wear"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.yonababy.app"
        minSdk = 30
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.0"
    }

    sourceSets.getByName("test").resources.srcDirs(
        "src/main/res/values",
        "../core/watchface/src/main/res/values"
    )

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:watchface"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.wear.compose.foundation)
    implementation(libs.androidx.wear.compose.material)
    implementation(libs.play.services.wearable)
    implementation(libs.androidx.wear.tiles)
    implementation("com.google.guava:guava:33.4.8-android")
    implementation(libs.androidx.wear.protolayout)
    implementation(libs.androidx.wear.protolayout.material)
    implementation(libs.androidx.wear.complications)
    testImplementation(libs.junit)
    testImplementation("org.json:json:20240303")
}
