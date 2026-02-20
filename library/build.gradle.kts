import com.android.build.api.dsl.androidLibrary
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.vanniktech.mavenPublish)
}

group = "pro.dailycode"
version = "1.1.0"

kotlin {
    targets.configureEach {
        compilations.configureEach {
            if (name == "main") {
                compileTaskProvider.configure {
                    compilerOptions {
                        freeCompilerArgs.add("-Xexplicit-api=strict")
                    }
                }
            }
        }
    }

    jvm()
    androidLibrary {
        namespace = "pro.dailycode.konnex"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilations.configureEach {
            compileTaskProvider.configure {
                compilerOptions {
                    jvmTarget.set(JvmTarget.JVM_11)
                }
            }
        }
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.ktor.client.core)
            implementation(libs.compose.runtime)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.compose.ui)
            implementation(libs.lifecycle.runtime)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.lifecycle.common)
        }

        jvmMain.dependencies {
            implementation(libs.ktor.client.okhttp)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()

    coordinates(group.toString(), "konnex", version.toString())

    pom {
        name.set("KonneX")
        description.set("Kotlin Multiplatform internet connectivity checking library")
        inceptionYear.set("2025")
        url.set("https://github.com/FireWookie/konnex")

        licenses {
            license {
                name.set("Apache-2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0")
                distribution.set("repo")
            }
        }

        scm {
            url.set("https://github.com/FireWookie/konnex")
            connection.set("scm:git:https://github.com/FireWookie/konnex.git")
            developerConnection.set("scm:git:ssh://github.com/FireWookie/konnex.git")
        }

        developers {
            developer {
                id.set("dailycode")
                name.set("DailyCode")
                url.set("https://dailycode.pro")
            }
        }
    }
}
