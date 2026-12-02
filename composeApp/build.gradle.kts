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
            implementation(libs.androidx.activity.compose)
            implementation(libs.koin.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.json)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.koin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        commonMain.dependencies {
            implementation(projects.sharedui)
            implementation(projects.sharedRemote)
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

            implementation(libs.bundletool)
            implementation(libs.kotlin.multiplatform.appdirs)

            implementation(libs.filekit.core)
            implementation(libs.filekit.dialogs)
            implementation(libs.filekit.dialogs.compose)
        }

        named("desktopMain") {
            dependencies {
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
