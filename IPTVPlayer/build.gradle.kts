plugins {
    id('com.android.application')
}
android {
    namespace = "com.test"
    compileSdk = 34
    defaultConfig {
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }
}

val pluginName: String? by project
val pluginVersion: String? by project

if (pluginName != null && pluginVersion != null) {
   _cs3PluginInfo.name = pluginName!!
   _cs3PluginInfo.version = pluginVersion!!
   _cs3PluginInfo.description = "BYOP IPTV Player - M3U playlist parser with ClearKey DRM support for MPEG-DASH streams"
   _cs3PluginInfo.tvTypes = setOf(com.lagradost.cloudstream3.model.TvType.Live)
   _cs3PluginInfo.iconUrl = "https://cdn.jsdelivr.net/gh/cold.yamlsoft/cs3-assets@master/icon/IPTVPlayer.png"
   _cs3PluginInfo.homepage = "https://github.com/YOUR_USERNAME/YOUR_REPO_URL_HERE"
}

android {
    namespace = "com.lagradost.cloudstream3"
    compileSdk = 34

    defaultConfig {
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        optIn += "androidx.compose.runtime.snapshots.SnapshotStateClass.AndroidOnlyOptIn"
        optIn += "androidx.compose.runtime.snapshots.SnapshotStateClass.Kotlin"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/**"
            excludes += "/META-INF/MANIFEST.MF"
        }
    }

    tasks.register("clean", Delete::class) {
        delete(rootProject.layout.buildDirectory.dir("."))
    }
}
