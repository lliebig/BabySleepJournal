@file:OptIn(org.jetbrains.kotlin.gradle.swiftexport.ExperimentalSwiftExportDsl::class)

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

group = "de.leoliebig.babysleepjournal"

kotlin {
    android {
        namespace = "de.leoliebig.babysleepjournal.shared"
        compileSdk = 37
        minSdk = 29
    }

    iosArm64()
    iosSimulatorArm64()

    // Swift Export: the iOS app imports this module as native Swift (no Objective-C layer).
    // Xcode builds it with `./gradlew :kmp:embedSwiftExportForXcode`.
    export {
        swift {
            moduleName = "Shared"
            rootPackage = "de.leoliebig.babysleepjournal.shared"
            xcodeIntegration {}
        }
    }

    // Plain JVM target so the shared logic and Room storage can be tested quickly without a device.
    jvm()

    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.datetime)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    add("kspAndroid", libs.room.compiler)
    add("kspIosArm64", libs.room.compiler)
    add("kspIosSimulatorArm64", libs.room.compiler)
    add("kspJvm", libs.room.compiler)
}
