import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(project(":app:shared"))

    implementation(libs.compose.ui)
    implementation(libs.compose.components.resources)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.resources {
    packageOfResClass = "dev.fyro.dailycommit.desktop.resources"
}

compose.desktop {
    application {
        mainClass = "dev.fyro.dailycommit.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "dev.fyro.dailycommit"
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
