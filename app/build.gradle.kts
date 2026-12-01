import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Release signing is read from keystore.properties (git-ignored) or environment
// variables, so no key material ever lives in the repository.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun signingValue(key: String, env: String): String? = keystoreProps.getProperty(key) ?: System.getenv(env)

android {
    namespace = "com.mobitech.lexivandrawordcrossword"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mobitech.lexivandrawordcrossword"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
        vectorDrawables { useSupportLibrary = true }

        // Google's public AdMob test IDs: debug builds never request live ads,
        // so testing cannot generate invalid traffic on the AdMob account.
        manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
        // -Plexivandra.disableAds=true builds an ad-free copy (used to record store videos).
        val adsEnabled = project.findProperty("lexivandra.disableAds")?.toString() != "true"
        buildConfigField("boolean", "ADS_ENABLED", adsEnabled.toString())
        buildConfigField("String", "BANNER_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
    }

    signingConfigs {
        create("release") {
            val storePath = signingValue("storeFile", "LEXIVANDRA_STORE_FILE")
            if (storePath != null) {
                storeFile = rootProject.file(storePath)
                storePassword = signingValue("storePassword", "LEXIVANDRA_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "LEXIVANDRA_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "LEXIVANDRA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // Live Lexivandra AdMob IDs.
            manifestPlaceholders["admobAppId"] = "ca-app-pub-8306955081407788~2853801452"
            buildConfigField("String", "BANNER_AD_UNIT_ID", "\"ca-app-pub-8306955081407788/7914556445\"")
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-8306955081407788/4695377066\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val release = signingConfigs.getByName("release")
            if (release.storeFile != null) signingConfig = release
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
    androidResources {
        // Keep the word list uncompressed for fast reads.
        noCompress += "txt"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.services.ads)
    implementation(libs.ump)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
