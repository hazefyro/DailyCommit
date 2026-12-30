import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":app:shared"))
    implementation(project(":data"))
    implementation(project(":sync"))

    implementation(libs.compose.ui)
    implementation(libs.compose.components.resources)
    implementation(libs.kotlinx.coroutinesSwing)
    implementation(libs.ktor.networkTlsCertificates)
    implementation(libs.ktor.serverNetty)

    implementation(libs.compose.uiToolingPreview)

    testImplementation(libs.kotlin.test)
    testImplementation(libs.ktor.clientCio)
}

compose.resources {
    packageOfResClass = "dev.fyro.dailycommit.desktop.resources"
}

compose.desktop {
    application {
        mainClass = "dev.fyro.dailycommit.MainKt"
        // The database loads its native SQLite library. Later Java versions block this without the flag.
        jvmArgs("--enable-native-access=ALL-UNNAMED")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "DailyCommit"
            packageVersion = "1.0.0"

            macOS {
                iconFile = project.file("icons/icon.icns")
            }
            windows {
                iconFile = project.file("icons/icon.ico")
            }
            linux {
                iconFile = project.file("src/main/composeResources/drawable/app_icon.png")
            }
        }
    }
}
