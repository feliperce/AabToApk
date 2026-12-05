import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinBrowserBundler

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
}

val workerResourcesDir = layout.buildDirectory.dir("generated/localExtractorWorkerResources")

val syncLocalExtractorWorker = tasks.register<Sync>("syncLocalExtractorWorker") {
    dependsOn(":localExtractor:wasmJsBrowserDistribution")
    from(project(":localExtractor").layout.buildDirectory.dir("dist/wasmJs/productionExecutable")) {
        include(
            "localExtractorWorker.mjs",
            "localExtractorWorker.wasm",
            "localExtractorWorker.import-object.mjs",
            "localExtractorWorker.js-builtins.mjs"
        )
    }
    into(workerResourcesDir.map { it.dir("worker") })
}

kotlin {
    wasmJs {
        outputModuleName.set("webApp")
        @OptIn(ExperimentalWasmDsl::class)
        browser(KotlinBrowserBundler.NONE)
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.sharedui)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
            implementation(libs.filekit.dialogs.compose)
        }
        wasmJsMain {
            resources.srcDir(workerResourcesDir)
        }
    }
}

tasks.named("wasmJsProcessResources") {
    dependsOn(syncLocalExtractorWorker)
}
