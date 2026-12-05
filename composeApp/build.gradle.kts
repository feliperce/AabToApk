import org.jetbrains.compose.desktop.application.dsl.AotMode
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.compose.compiler)
}

val hostOsName = System.getProperty("os.name").orEmpty().lowercase()
val aapt2Classifier = when {
    hostOsName.contains("win") -> "windows"
    hostOsName.contains("mac") -> "osx"
    else -> "linux"
}
val appResourcesOsDir = when (aapt2Classifier) {
    "windows" -> "windows"
    "osx" -> "macos"
    else -> "linux"
}

val embeddedAapt2: Configuration by configurations.creating {
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    embeddedAapt2("com.android.tools.build:aapt2:${libs.versions.aapt2.get()}:$aapt2Classifier")
}

val appResourcesRoot = layout.buildDirectory.dir("generated/appResources")

val prepareEmbeddedAapt2 = tasks.register<Sync>("prepareEmbeddedAapt2") {
    from({ embeddedAapt2.map { zipTree(it) } }) {
        include("aapt2", "aapt2.exe", "NOTICE")
    }
    into(appResourcesRoot.map { it.dir(appResourcesOsDir) })
}

tasks.matching { it.name == "prepareAppResources" }.configureEach {
    dependsOn(prepareEmbeddedAapt2)
}

kotlin {
    android {
        namespace = "io.github.feliperce.aabtoapk.composeapp"
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = 2
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()

        androidResources {
            enable = true
        }

        withHostTest {}

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    jvm("desktop")

    sourceSets {
        androidMain.dependencies {
            implementation(projects.localExtractor)
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.koin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        commonMain.dependencies {
            implementation(projects.sharedui)
            implementation(projects.extractor)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.kotlinx.coroutines.swing)

            implementation(libs.androidx.room.runtime)
            implementation(libs.sqlite.core)
            implementation(libs.sqlite.bundled)

            implementation(libs.datastore.preferences)

            implementation(libs.navigation.compose)

            implementation(libs.kotlin.multiplatform.appdirs)

            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
            implementation(libs.filekit.dialogs.compose)
        }

        named("desktopMain") {
            dependencies {
                implementation(projects.localExtractor)
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.kotlinx.coroutines.core.jvm)
                implementation(libs.kotlinx.coroutines.test)
            }
        }
    }
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspDesktop", libs.androidx.room.compiler)
}

compose.desktop {
    application {
        mainClass = "MainKt"

        buildTypes.release {
            proguard {
                isEnabled.set(false)
            }
            aot {
                mode = AotMode.AppCdsAuto
            }
        }

        nativeDistributions {
            appResourcesRootDir.set(appResourcesRoot)
            modules("jdk.unsupported")

            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "AabToApk"
            description = "Extract .apk from .aab"
            packageVersion = "2.1.1"
            macOS {
                iconFile.set(project.file("icons/ic_aabtoapk.icns"))
            }
            windows {
                dirChooser = true
                upgradeUuid = "9de4a6b7-827d-4328-82a6-650d92aa325a"
                iconFile.set(project.file("icons/ic_aabtoapk.ico"))
            }
            linux {
                menuGroup = "tools"
                appCategory = "tools"
                iconFile.set(project.file("icons/ic_aabtoapk.png"))
                modules("jdk.security.auth")
            }
        }
    }
}

room3 {
    schemaDirectory("$projectDir/schemas")
}
