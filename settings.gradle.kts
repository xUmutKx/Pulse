pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral(); maven { url = uri("https://jitpack.io") } } // jitpack: NewPipeExtractor (YTXTube)
}
rootProject.name = "Pulse"
include(":app")
// Supernova Launcher (AGPL-3.0): the home screen of the Material and AMOLED launcher looks
include(":supernova")

// Pulse AI's speech to text (whisper.cpp, arm64): the workflow fetches its source into localai/vendor first (chat runs on LiteRT-LM)
include(":aistt")

// the lean apps of Pulse (a few MB each, see lean/apps.txt)
include(":lean")
