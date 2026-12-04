plugins {
    kotlin("jvm") version "2.4.10"
    application
}

kotlin {
    jvmToolchain(17)
    sourceSets.main {
        // The bench compiles the app's own transfer engine, not a copy of it.
        kotlin.srcDir("../../../app/src/main/java/com/yuukifst/orpheus/data/youtube/download")
    }
}

dependencies {
    implementation("com.github.teamnewpipe:NewPipeExtractor:v0.26.4")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
}

application {
    mainClass.set("DownloadBenchKt")
}
