import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.baselineProfile)
}

val appVersionCode =
    providers
        .gradleProperty("app.versionCode")
        .map(String::toInt)
        .get()
val appVersionName =
    providers
        .gradleProperty("app.versionName")
        .get()
        .trim()

require(appVersionCode > 0) {
    "app.versionCode must be a positive integer, got $appVersionCode"
}
require(appVersionName.isNotEmpty()) {
    "app.versionName must not be empty"
}

val signingEnvVars =
    mapOf(
        "ANDROID_KEYSTORE_PATH" to providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull?.trim(),
        "ANDROID_KEYSTORE_PASSWORD" to providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull,
        "ANDROID_KEY_ALIAS" to providers.environmentVariable("ANDROID_KEY_ALIAS").orNull?.trim(),
        "ANDROID_KEY_PASSWORD" to providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull,
    )
val presentSigningVars = signingEnvVars.filterValues { !it.isNullOrEmpty() }
val missingSigningVars = signingEnvVars.filterValues { it.isNullOrEmpty() }.keys
val hasCompleteSigningConfig = missingSigningVars.isEmpty()
val releaseKeystoreFile =
    if (hasCompleteSigningConfig) {
        rootDir.resolve(signingEnvVars.getValue("ANDROID_KEYSTORE_PATH")!!)
    } else {
        null
    }

val validateReleaseSigningConfig =
    tasks.register("validateReleaseSigningConfig") {
        val hasPartialConfig = presentSigningVars.isNotEmpty() && missingSigningVars.isNotEmpty()
        val missingNames = missingSigningVars.joinToString(", ")
        val keystorePath = releaseKeystoreFile?.path

        doLast {
            if (hasPartialConfig) {
                throw GradleException(
                    "Incomplete Android release signing configuration. Missing environment variable(s): $missingNames",
                )
            }
            if (keystorePath != null && !File(keystorePath).isFile) {
                throw GradleException(
                    "ANDROID_KEYSTORE_PATH does not point to an existing file: $keystorePath",
                )
            }
        }
    }

tasks
    .matching {
        it.name in setOf("assembleRelease", "packageRelease", "bundleRelease", "validateSigningRelease")
    }.configureEach {
        dependsOn(validateReleaseSigningConfig)
    }

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":app:shared"))
    implementation(project(":data"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.process)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    baselineProfile(project(":app:benchmark"))
}

android {
    namespace = "dev.fyro.dailycommit"
    compileSdk {
        version =
            release(
                libs.versions.android.compileSdk
                    .get()
                    .toInt(),
            ) {
                minorApiLevel =
                    libs.versions.android.compileSdkMinor
                        .get()
                        .toInt()
            }
    }

    defaultConfig {
        applicationId = "dev.fyro.dailycommit"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode = appVersionCode
        versionName = appVersionName
    }
    signingConfigs {
        if (releaseKeystoreFile != null) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = signingEnvVars.getValue("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = signingEnvVars.getValue("ANDROID_KEY_ALIAS")
                keyPassword = signingEnvVars.getValue("ANDROID_KEY_PASSWORD")
            }
        }
    }
    splits {
        abi {
            // Releases also get a smaller APK for the processor type of almost every phone.
            isEnable = providers.gradleProperty("app.splitApk").orNull.toBoolean()
            reset()
            include("arm64-v8a")
            isUniversalApk = true
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    androidResources {
        // The text of the interface. Each text is read on its own, which is much faster without compression.
        noCompress += "cvr"
    }
    buildFeatures {
        compose = true
    }
}

androidComponents {
    // The Baseline Profile plugin makes these build types from the release build. They are installed next to the real
    // app, so that measuring never touches its data. A suffix on the build type would be overwritten by the plugin.
    listOf("nonMinifiedRelease", "benchmarkRelease").forEach { buildType ->
        onVariants(selector().withBuildType(buildType)) { variant ->
            variant.applicationId = "dev.fyro.dailycommit.benchmark"
        }
    }
}
