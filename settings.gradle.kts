pluginManagement {
    repositories {
        maven { url = uri("https://airbot.moe/maven") }
        mavenCentral()
        google()
    }
}

rootProject.name = "IPTVPlayer"
include(":Plugin")
