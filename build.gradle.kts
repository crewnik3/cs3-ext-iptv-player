/*
 * CloudStream 3 Extension: IPTVPlayer BYOP
 * Borrows from: https://github.com/Cold yalnızsoft/cs3-ext-TheMovieDB
 * License: Apache License, Version 2.0
 */

plugins {
    id("com.android.application") apply false
    id("com.lagradost.cloudstream3.gradle") apply false
    kotlin("android") apply false
}

subprojects {
    repositories {
        mavenCentral()
        google()
        maven { url = uri("https://jitpack.io") }
        maven { url = uri("https://845756229-chrome-developer-tools.storage.googleapis.com/nexus/release") }
    }
}

allprojects {
    repositories {
        mavenCentral()
        google()
        maven { url = uri("https://jitpack.io") }
        maven { url = uri("https://845756229-chrome-developer-tools.storage.googleapis.com/nexus/release") }
    }
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}
