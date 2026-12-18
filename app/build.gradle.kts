plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

/**
 * Releases are built from a tag such as v1.4.2: CI passes "1.4.2" in RELEASE_VERSION. Each part
 * gets three digits in the version code, so 1.4.2 is 1004002 and every release counts higher.
 */
val releaseVersion: String? = providers.environmentVariable("RELEASE_VERSION").orNull
fun versionCodeOf(version: String): Int {
    val (major, minor, patch) = (version.substringBefore('-').split('.').map { it.toIntOrNull() ?: 0 } + listOf(0, 0, 0)).take(3)
    return major * 1_000_000 + minor * 1_000 + patch
}

android {
    namespace = "io.github.prop4n.relauncher"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.prop4n.relauncher"
        minSdk = 26
        targetSdk = 35
        versionCode = releaseVersion?.let(::versionCodeOf) ?: 1
        versionName = releaseVersion ?: "0.0.0-dev"
    }

    // The release key lives only in CI secrets; without them, release builds are left unsigned.
    val keystore = providers.environmentVariable("RELEASE_KEYSTORE").orNull
    signingConfigs {
        if (keystore != null) {
            create("release") {
                storeFile = file(keystore)
                storePassword = providers.environmentVariable("RELEASE_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("RELEASE_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("RELEASE_KEYSTORE_PASSWORD").get()
            }
        }
    }

    buildFeatures {
        buildConfig = true
    }

    // The languages offered to the system come from the translated resources: adding a
    // values-xx folder is enough for a new one to appear in the phone's per-app language list.
    androidResources {
        generateLocaleConfig = true
    }

    buildTypes {
        // Builds made while developing install next to the released app instead of over it.
        debug {
            applicationIdSuffix = ".dev"
            resValue("string", "app_name", "reLauncher Dev")
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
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

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.recyclerview)

    testImplementation(libs.junit)
}
