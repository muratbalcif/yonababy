plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.yonababy.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.yonababy.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        val apiBaseUrl = providers.gradleProperty("yonababy.apiBaseUrl").get()
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        val admobAppId = optionalAdId("yonababy.admobAndroidAppId")
        manifestPlaceholders["admobAppId"] = admobAppId.ifBlank { "ca-app-pub-3940256099942544~3347511713" }
        buildConfigField("String", "ADMOB_BANNER", quoted(optionalAdId("yonababy.admobAndroidBannerId")))
        buildConfigField("String", "ADMOB_INTERSTITIAL", quoted(optionalAdId("yonababy.admobAndroidInterstitialId")))
        buildConfigField("String", "ADMOB_REWARDED", quoted(optionalAdId("yonababy.admobAndroidRewardedId")))
        buildConfigField("String", "ADMOB_NATIVE", quoted(optionalAdId("yonababy.admobAndroidNativeId")))
        buildConfigField("boolean", "ADMOB_TEST", "false")
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "ADMOB_TEST", "true")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.androidx.security.crypto)
    implementation(libs.okhttp)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.gson)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.play.services.ads)
    implementation(libs.user.messaging.platform)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}

fun optionalAdId(name: String): String = providers.gradleProperty(name).orNull?.trim().orEmpty()

fun quoted(value: String): String = "\"$value\""
