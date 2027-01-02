import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask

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

// Installers accept only numbers, so 0.2.0-rc.1 becomes 0.2.0.
val installerVersion =
    providers
        .gradleProperty("app.versionName")
        .get()
        .trim()
        .substringBefore('-')

compose.desktop {
    application {
        mainClass = "dev.fyro.dailycommit.MainKt"
        // The database loads its native SQLite library. Later Java versions block this without the flag.
        jvmArgs("--enable-native-access=ALL-UNNAMED")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "DailyCommit"
            packageVersion = installerVersion

            macOS {
                // The packaging tool refuses a version that starts with 0. The task below writes the real one.
                packageVersion = "1.0.0"
                iconFile = project.file("icons/icon.icns")
            }
            windows {
                // Installs without an administrator.
                perUserInstall = true
                menu = true
                shortcut = true
                // Never change it: a newer installer finds the app to replace by this ID.
                upgradeUuid = "995a4985-5a00-4348-9e1f-999c74f9e237"
                iconFile = project.file("icons/icon.ico")
            }
            linux {
                shortcut = true
                appCategory = "utils"
                menuGroup = "Utility"
                iconFile = project.file("src/main/composeResources/drawable/app_icon.png")
            }
        }
    }
}

interface ProcessRunner {
    @get:Inject
    val exec: ExecOperations
}

// Apps without a paid certificate are still signed, and changing Info.plist breaks that signature.
tasks.withType<AbstractJPackageTask>().matching { it.name == "createDistributableImpl" }.configureEach {
    val version = installerVersion
    val isMac = providers.systemProperty("os.name").get().startsWith("Mac")
    val runner = objects.newInstance<ProcessRunner>()
    val app = destinationDir.dir(packageName.map { "$it.app" })
    inputs.property("installerVersion", version)
    doLast {
        if (!isMac) return@doLast
        val path = app.get().asFile.path
        for (key in listOf("CFBundleShortVersionString", "CFBundleVersion")) {
            runner.exec.exec { commandLine("plutil", "-replace", key, "-string", version, "$path/Contents/Info.plist") }
        }
        runner.exec.exec {
            commandLine("codesign", "--force", "--sign", "-", "--preserve-metadata=entitlements,flags,identifier", path)
        }
    }
}
