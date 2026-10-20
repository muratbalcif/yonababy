import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
    alias(libs.plugins.google.firebase.crashlytics)
}

val keystoreProperties = Properties()
val keystorePropertiesFile = rootProject.file("keystore.properties")
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}

fun releaseSecret(property: String, env: String): String? {
    val fromEnv = System.getenv(env)?.trim()?.takeIf { it.isNotEmpty() }
    val fromFile = keystoreProperties.getProperty(property)?.trim()?.takeIf { it.isNotEmpty() }
    return fromEnv ?: fromFile
}

android {
    namespace = "com.yonababy.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.yonababy.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 14
        versionName = "1.1.0"
        val apiBaseUrl = providers.gradleProperty("yonababy.apiBaseUrl").get()
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "PRIVACY_POLICY_URL", quoted(optionalAdId("yonababy.privacyPolicyUrl")))
        val admobAppId = optionalAdId("yonababy.admobAndroidAppId")
        manifestPlaceholders["admobAppId"] = admobAppId.ifBlank { "ca-app-pub-9057596586284356~5263982619" }
        buildConfigField("String", "ADMOB_BANNER", quoted(optionalAdId("yonababy.admobAndroidBannerId")))
        buildConfigField("String", "ADMOB_INTERSTITIAL", quoted(optionalAdId("yonababy.admobAndroidInterstitialId")))
        buildConfigField("String", "ADMOB_APP_OPEN", quoted(optionalAdId("yonababy.admobAndroidOpenApp")))
        buildConfigField("String", "ADMOB_REWARDED", quoted(optionalAdId("yonababy.admobAndroidRewardedId")))
        buildConfigField("String", "ADMOB_NATIVE", quoted(optionalAdId("yonababy.admobAndroidNativeId")))
        buildConfigField("boolean", "ADMOB_TEST", "false")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", quoted(optionalAdId("yonababy.googleWebClientId")))
    }

    signingConfigs {
        create("release") {
            val storePath = releaseSecret("storeFile", "YONABABY_STORE_FILE")
            if (!storePath.isNullOrBlank()) {
                storeFile = file(storePath)
                storePassword = releaseSecret("storePassword", "YONABABY_STORE_PASSWORD")
                keyAlias = releaseSecret("keyAlias", "YONABABY_KEY_ALIAS")
                keyPassword = releaseSecret("keyPassword", "YONABABY_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "ADMOB_TEST", "true")
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = false
            }
        }
        release {
            val configured = signingConfigs.getByName("release")
            if (configured.storeFile != null) {
                signingConfig = configured
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            ndk {
                debugSymbolLevel = "FULL"
            }
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = true
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":core:watchface"))
    implementation(libs.play.services.wearable)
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
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.crashlytics)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.play.services.ads)
    implementation(libs.billing)
    implementation(libs.user.messaging.platform)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
    implementation(libs.androidx.work.runtime)
}

fun optionalAdId(name: String): String = providers.gradleProperty(name).orNull?.trim().orEmpty()

fun quoted(value: String): String = "\"$value\""
