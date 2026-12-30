rootProject.name = "kmp"

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs {
        // One version catalog for the whole repository, shared with the Android app.
        create("libs") {
            from(files("../../android/gradle/libs.versions.toml"))
        }
    }
}
