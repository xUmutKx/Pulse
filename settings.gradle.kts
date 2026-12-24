pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    // jitpack: NewPipeExtractor (YTXTube); duck-sdk: Duck Detector's SDK, made by the build workflow (absent in other builds)
    repositories { google(); mavenCentral(); maven { url = uri("https://jitpack.io") }; maven { url = uri("duck-sdk/repository") } }
}
rootProject.name = "Pulse"
include(":app")
// Supernova Launcher (AGPL-3.0): the home screen of the Material and AMOLED launcher looks
include(":supernova")


// Speech to text on the phone (whisper.cpp, arm64), the last engine of voice typing: the workflow fetches its source into localai/vendor first
include(":aistt")

// the lean apps of Pulse (a few MB each, see lean/apps.txt)
include(":lean")
