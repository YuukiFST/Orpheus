// Standalone JVM bench for the YouTube download transfer; not part of the app build.
rootProject.name = "download-bench"

pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven("https://jitpack.io")
    }
}
