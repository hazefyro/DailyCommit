import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    jvm()
    android {
        namespace = "dev.fyro.dailycommit.sync"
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
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(libs.ktor.clientCore)
        }
        jvmMain.dependencies {
            api(libs.ktor.serverCore)
        }
        jvmTest.dependencies {
            implementation(project(":data"))
            implementation(libs.kotlin.testJunit)
            implementation(libs.ktor.clientCio)
            implementation(libs.ktor.serverNetty)
        }
    }
}
