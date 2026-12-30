import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.targets.wasm.binaryen.BinaryenExec

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    js {
        browser()
        binaries.executable()
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":app:shared"))

            implementation(libs.compose.ui)
        }
    }
}

// One light pass instead of the five full ones that Kotlin asks for. The app gets larger, but it goes through the same
// steps.
if (providers.gradleProperty("app.quickWasmOpt").orNull.toBoolean()) {
    tasks.withType<BinaryenExec>().configureEach {
        val quickArguments = binaryenArguments.get().filterNot { it.startsWith("-O") } + "-O1"
        binaryenArguments.set(quickArguments)
    }
}

// wasm-opt takes over a minute, and Kotlin does not cache its output. The arguments and the path of wasm-opt, which
// contains its version, are inputs of the task, so a change to either of them runs it again.
tasks.withType<BinaryenExec>().configureEach {
    outputs.cacheIf("wasm-opt writes the same output for the same input") { true }
}
