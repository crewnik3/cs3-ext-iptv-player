/*
 * CloudStream 3 Extension: IPTVPlayer BYOP
 * Borrows from: https://github.com/Cold yalnızsoft/cs3-ext-TheMovieDB
 * License: Apache License, Version 2.0
 */

pluginManagement {
    repositories {
        maven {
            url = uri("https://airbot.moe/maven")
            isContentRedirect = false
        }
        mavenCentral()
        google()
    }
}

rootProject.name = "IPTVPlayer"

include(":Plugin")
