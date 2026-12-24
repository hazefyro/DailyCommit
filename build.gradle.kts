import dev.detekt.gradle.extensions.DetektExtension
import org.jlleitschuh.gradle.ktlint.KtlintExtension
import org.jlleitschuh.gradle.ktlint.tasks.BaseKtLintCheckTask

plugins {
    // Avoid loading plugins multiple times in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.androidTest) apply false
    alias(libs.plugins.baselineProfile) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.ktor) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.kover)
}

kover {
    merge {
        projects(":core", ":server")
        createVariant("jvmOnly") {
            add("jvm", optional = true)
        }
    }
}

val ktlintPluginId = libs.plugins.ktlint.get().pluginId
val ktlintEngineVersion = libs.versions.ktlint.engine.get()
val detektPluginId = libs.plugins.detekt.get().pluginId
val detektConfigFile = layout.projectDirectory.file("config/detekt/detekt.yml")

subprojects {
    // Only apply quality plugins to actual leaf modules (skip empty container projects like :app)
    if (childProjects.isEmpty()) {
        apply(plugin = ktlintPluginId)
        apply(plugin = detektPluginId)

        extensions.configure<KtlintExtension> {
            version.set(ktlintEngineVersion)
            android.set(project.path == ":app:androidApp")
            filter {
                exclude("**/generated/**")
                exclude("**/build/**")
            }
        }

        tasks.withType<BaseKtLintCheckTask>().configureEach {
            exclude { element ->
                element.file.invariantSeparatorsPath.contains("/build/generated/")
            }
        }

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig.set(true)
            allRules.set(false)
            parallel.set(true)
            source.setFrom(files("src"))
            config.setFrom(detektConfigFile)
        }
    }
}
