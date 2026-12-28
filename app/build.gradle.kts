plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val standaloneVersionName = (project.findProperty("standaloneVersionName") as String?)
    ?.trim()?.takeIf { it.isNotEmpty() }
val standaloneVersionCode = (project.findProperty("standaloneVersionCode") as String?)
    ?.toIntOrNull()

android {
    namespace = "com.umutk.pulse"
    compileSdk = 36
    ndkVersion = "29.0.13113456" // the NDK the CI installs: AGP strips the native libraries with it
    defaultConfig {
        applicationId = "com.umutk.pulse"
        minSdk = (project.findProperty("pulseMinSdk") as String?)?.toIntOrNull() ?: 21 // -PpulseMinSdk=31 builds the Android 12+ flavour of the same code
        targetSdk = 34
        versionCode = standaloneVersionCode ?: 1027
        versionName = standaloneVersionName ?: "2.8.51"
        // the Spotify app of Pulse (developer.spotify.com, redirect pulse-spotify://callback): its Client ID is public (PKCE sign-in has no secret); given with -PspotifyClientId=... or the SPOTIFY_CLIENT_ID variable of the build, so the person only presses Log in
        buildConfigField("String", "SPOTIFY_CLIENT_ID", "\"" + (((project.findProperty("spotifyClientId") as String?) ?: System.getenv("SPOTIFY_CLIENT_ID"))?.trim()?.filter { it.isLetterOrDigit() }.orEmpty().ifEmpty { "YOUR_SPOTIFY_CLIENT_ID" }) + "\"")
        // the processors in the APK: 64-bit only by default (a 32-bit phone gets its own APK, -PpulseAbi=armeabi-v7a, built as the "32bit" variant of the workflow;
        // the Play bundle holds both, Play hands each phone its own half; a standalone app (-PpulseApp) holds both too, one APK for 64-bit and 32-bit phones). x86_64 is left out: it is for emulators and Chromebooks, and was 4 MB of the APK
        ndk { abiFilters += ((project.findProperty("pulseAbi") as String?)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: if (project.findProperty("pulseApp") != null) listOf("arm64-v8a", "armeabi-v7a") else listOf("arm64-v8a")) }
        // English and Turkish everywhere; the other five are the languages of the clock (extras/lucid)
        resourceConfigurations += listOf("en", "tr", "ar", "de", "es", "fr", "it")
        // where the downloaded packs of this very build are: the commit on GitHub Actions, main anywhere else
        buildConfigField("String", "PACK_REF", "\"" + (System.getenv("GITHUB_SHA")?.takeIf { s -> s.length == 40 && s.all { it.isLetterOrDigit() } } ?: "main") + "\"")
        // the 32-bit APK knows it is one: its update takes the next 32-bit APK, whatever the phone's processor reports
        buildConfigField("boolean", "ABI32", if ((project.findProperty("pulseAbi") as String?)?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }?.all { it == "armeabi-v7a" || it == "x86" } == true) "true" else "false")
    }
    // release key: private, kept in GitHub Actions secrets (see ci/README.md); the workflow writes it to a file and passes its path
    signingConfigs {
        create("pulse") {
            storeFile = file(System.getenv("PULSE_KEYSTORE") ?: "pulse-missing.keystore")
            storePassword = System.getenv("PULSE_STORE_PASSWORD"); keyAlias = "pulse"; keyPassword = System.getenv("PULSE_KEY_PASSWORD")
        }
    }
    // foss: the full app, no ads and no Google SDK; play: the same app with the AdMob ads (src/play)
    flavorDimensions += listOf("store", "ai")
    productFlavors {
        // APK_INSTALL: the app may install APK files itself (REQUEST_INSTALL_PACKAGES). Off in the play build: Play declares that permission separately
        create("foss") { dimension = "store"; buildConfigField("boolean", "APK_INSTALL", "true"); buildConfigField("boolean", "YT_SIGNIN", "true") }
        create("play") { dimension = "store"; targetSdk = 36; buildConfigField("boolean", "APK_INSTALL", "false"); buildConfigField("boolean", "YT_SIGNIN", "false") } // Google Play requires API 36 for new uploads; the foss flavor keeps 34
        // ai: "full" has Pulse AI inside (LiteRT-LM: chat, pictures and speech in one engine); "lite" has neither (the same app, the AI pages say it is not in this build; src/lite has the empty stand-ins)
        create("full") { dimension = "ai"; buildConfigField("boolean", "LOCAL_AI", "true"); buildConfigField("boolean", "SAFE", "false"); buildConfigField("boolean", "ROOT_ALLOWED", "true") }
        create("lite") { dimension = "ai"; buildConfigField("boolean", "LOCAL_AI", "false"); buildConfigField("boolean", "SAFE", "false"); buildConfigField("boolean", "ROOT_ALLOWED", "true") }
        // mini: lite without what banking apps take for malware: accessibility, device admin, SMS, overlay, installing APKs, root and Shizuku (src/mini/AndroidManifest.xml).
        create("mini") { dimension = "ai"; buildConfigField("boolean", "LOCAL_AI", "false"); buildConfigField("boolean", "SAFE", "true"); buildConfigField("boolean", "ROOT_ALLOWED", "false") }
    }
    // -PnoSms: the lite app without any SMS/MMS permission or receiver (src/nosms overlays the lite manifest)
    if (project.hasProperty("noSms")) sourceSets.getByName("lite").manifest.srcFile("src/nosms/AndroidManifest.xml")
    // -PpulseApp=<id>: one of Pulse's apps on its own (keyboard, music, video, ytx, code, books, gamehub, clock, office; see scripts/standalone_apps.txt): the lite build with
    // its own package name (com.umutk.pulse.<id>), its own name, and only that app's icon in the launcher (src/standalone/<id>)
    val cjkMaps = listOf("UniCNS-UCS2-H", "UniCNS-UTF16-H", "UniGB-UCS2-H", "UniGB-UTF16-H", "UniJIS-UTF16-H", "UniJIS-UCS2-H", "UniKS-UCS2-H", "UniKS-UTF16-H", "Adobe-Japan1-UCS2", "Adobe-CNS1-UCS2", "Adobe-GB1-UCS2", "Adobe-Korea1-UCS2", "GBK2K-H", "GBK-EUC-H", "GBKp-EUC-H")
    val pulseApp = (project.findProperty("pulseApp") as String?)?.trim()?.takeIf { it.isNotEmpty() }
    // the app's launcher entry, from scripts/standalone_apps.txt (id|alias|name|repository|code)
    val pulseAlias = pulseApp?.let { id -> rootProject.file("scripts/standalone_apps.txt").readLines().map { it.split("|") }.firstOrNull { it.size > 1 && it[0] == id }?.get(1) } ?: ""
    defaultConfig.buildConfigField("String", "STANDALONE", "\"" + (pulseApp ?: "") + "\"")
    // the full Pulse has one notification listener for everything (IslandListenerService); an app on its own has its own small one
    defaultConfig.resValue("bool", "own_listeners", if (pulseApp != null) "true" else "false")
    defaultConfig.buildConfigField("String", "STANDALONE_ALIAS", "\"" + pulseAlias + "\"")
    // an app on its own (not Pulse Core): a constant, so the shrinker removes the code of Pulse Core's background work from it (PulseApp)
    defaultConfig.buildConfigField("boolean", "SOLO", if (pulseApp != null && pulseApp !in setOf("core", "widgets", "toolkit")) "true" else "false")
    // Widgets and Toolkit are pages of the main app: their builds are Core's build (every page, the background work) under their own name and launcher entry
    val coreLike = pulseApp == "core" || pulseApp == "widgets" || pulseApp == "toolkit"
    // one constant for each app and for Pulse Core's own pages: true in Pulse and in Pulse Core's build, true only for its own app in an app on its own
    // (the screen router in Tools.kt and the main screen read them, so the shrinker drops every other app's screens from an app on its own)
    run {
        val soloOf = if (coreLike) null else pulseApp
        val ids = rootProject.file("scripts/standalone_apps.txt").readLines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.substringBefore("|") }.filter { it != "core" }
        for (id in ids) defaultConfig.buildConfigField("boolean", "APP_" + id.uppercase(), if (soloOf == null || soloOf == id) "true" else "false")
        defaultConfig.buildConfigField("boolean", "APP_CORE", if (soloOf == null) "true" else "false")
    }
    if (pulseApp != null) {
        defaultConfig.applicationIdSuffix = ".$pulseApp"
        // Widgets and Toolkit take what Core takes
        val assetId = if (coreLike) "core" else pulseApp
        // what an app does not use stays out of its APK: the assets and the native libraries of the other apps (the packs a look or an app needs are downloaded when it is used)
        val assetOwners = mapOf("boxshelf" to listOf<String>(), "cases" to listOf("gamehub"), "mega" to listOf("gamehub"), "megacovers" to listOf("gamehub"), "kb" to listOf("keyboard"), "kbd" to listOf("keyboard"),
            "artcraft" to listOf<String>(), "textmate" to listOf("code", "files"), "wmskins" to listOf("music"), "skins" to listOf("music"), "photoai" to listOf("photos"),
            "notes" to listOf("notes", "core", "launcher"), "debloat" to listOf("core", "launcher"), "guide" to listOf("core", "launcher"), "map3d" to listOf("maps", "core"))
        // (tom_roush: PDFBox's fonts and character maps, 4.6 MB, only for the apps that read PDFs)
        val skipAssets = assetOwners.filter { assetId !in it.value }.keys + (if (assetId in setOf("ebook", "office", "files", "core", "launcher")) emptySet() else setOf("tom_roush"))
            // BlackOut's LSPosed / Vector entry: only Pulse itself and the BlackOut app are modules (the xposed meta-data is removed in src/standalone/<id>, see scripts/gen_standalone.py)
            .plus(if (assetId == "blackout") emptySet() else setOf("xposed_init"))
        if (skipAssets.isNotEmpty()) android.androidResources.ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~" + cjkMaps.joinToString("") { ":!$it" } + skipAssets.joinToString("") { ":!$it" }
        // the code editor's regular expressions (joni's character tables, 3 MB of Java resources) only in Pulse Code
        if (assetId !in setOf("code", "files")) packaging.resources.excludes += "tables/**"
        val libOwners = mapOf("libpulse_shelf.so" to listOf("gamehub"), "libtensorflowlite_jni.so" to listOf("photos"), "libpulse_lm.so" to listOf("keyboard"), "libpulse_search.so" to listOf("files", "launcher"), "libpulse_ytfeed.so" to listOf("ytx"), "libmaplibre.so" to listOf("maps", "core"))  // Pulse Core opens Maps too (issue #146)
        libOwners.filter { assetId !in it.value }.keys.forEach { packaging.jniLibs.excludes += "**/$it" }
        // lite for every app; Pulse AI is built from the full flavour (it needs the AI engines)
        for (fl in listOf("lite", "full")) {
            sourceSets.getByName(fl).manifest.srcFile("src/standalone/$pulseApp/AndroidManifest.xml")
            sourceSets.getByName(fl).res.srcDir("src/standalone/$pulseApp/res")
            // the stock wallpapers that have a full-size pack hold only a small picture (360 px) here: the pack comes on the first start (PackAuto.firstRun)
            // and is used in their place; Pulse Core and the launcher keep the pictures inside
            if (assetId !in setOf("core", "launcher")) sourceSets.getByName(fl).res.srcDir("src/standalone_walls/res")
            // the screen covers' clock fonts in full only where the covers are (Core, the launcher, the clock, Game hub); the other apps keep a small static Latin copy of each
            if (assetId !in setOf("core", "launcher", "clock", "gamehub")) sourceSets.getByName(fl).res.srcDir("src/standalone_fonts/res")
            // small copies of the pictures an app on its own does not show at full size (widget previews, wallpapers, login and splash pictures, launcher icons,
            // clock dials, Winamp skin previews): made by scripts/gen_slim_res.py; the app that owns a group keeps the originals
            val slimOwners = mapOf("widgets" to listOf<String>(), "walls" to listOf<String>(), "launch" to listOf<String>(), "clock" to listOf("clock", "gamehub"),
                "skins" to listOf("music"), "cts" to listOf<String>())
            if (assetId !in setOf("core", "launcher")) for ((g, owners) in slimOwners) if (assetId !in owners) sourceSets.getByName(fl).res.srcDir("src/standalone_slim/$g/res")
        }
    }
    // Pulse itself (full, lite, mini, 32-bit): the stock wallpapers that have a full-size pack hold only a small picture too; the pack comes on the first start
    if (pulseApp == null) for (fl in listOf("full", "lite", "mini")) sourceSets.getByName(fl).res.srcDir("src/standalone_walls/res")
    // the mini app runs on lite's code (the AI stand-ins), with a manifest of its own
    sourceSets.getByName("mini").java.srcDir("src/lite/java")
    buildTypes {
        release {
            ndk { debugSymbolLevel = "SYMBOL_TABLE" } // native symbols in the bundle: no "missing symbols" warning in Play
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("pulse")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
    lint { checkOnly += setOf("NewApi"); abortOnError = false; textReport = true; textOutput = file("lint-newapi.txt") }
    testOptions { unitTests { isIncludeAndroidResources = true; all { it.testLogging { showStandardStreams = true; events("passed", "failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }; it.maxHeapSize = "3g"; it.jvmArgs("--add-opens=java.base/java.nio=ALL-UNNAMED", "--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED", "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED", "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED") } } }
    buildFeatures { compose = true; aidl = true; buildConfig = true }
    // Pulse AI: ggml loads its CPU back ends from the library folder at run time, so the native libraries are extracted on install
    // (the "armv8.2_1" build of Pulse AI's maths is left out: every phone that can run it also runs the fuller "armv8.2_2" one, which is the one chosen;
    // older processors still have the "armv8.0" build)
    // the ML Kit text library's native part (10 MB) is not in the APK: Pulse downloads it from its own release (ocr-lib-17) on first use, see MlKitOcr
    // (a "pick first" rule for liblitertlm_jni.so stood before the leaving out and won: 4.7 MB of it went into every APK for nothing)
    // joni's tables for turning one old Chinese, Japanese or Korean encoding into another: the code editor reads text that is Unicode already
    packaging { resources { excludes += "tables/Transcoder_*" } }
    packaging { jniLibs { useLegacyPackaging = true; excludes += listOf("**/liblitertlm_jni.so", "**/libLiteRt.so", "**/arm64-v8a/libmaplibre.so", "**/libggml-cpu-android_armv8.2_1.so", "**/libmlkit_google_ocr_pipeline.so", "**/libonnxruntime.so", "**/libonnxruntime4j_jni.so") } }
    // ML Kit Translate's native part (6.8 MB packed) is left out of the free builds and downloaded on first use from Pulse's release (CtsLocalTr.Native);
    // the Google Play build keeps it inside (Play does not allow downloaded code)
    // mini carries no PRoot (a user-space root, which banking scanners look for)
    androidComponents { onVariants { v -> if (v.productFlavors.any { it.second == "mini" }) listOf("libproot.so", "libproot_loader.so", "libtalloc.so", "libandroid-shmem.so").forEach { v.packaging.jniLibs.excludes.add("**/$it") } } }
    androidComponents { onVariants { v -> if (v.productFlavors.any { it.second == "foss" }) v.packaging.jniLibs.excludes.add("**/libtranslate_jni.so") } }
    // PDFBox's character maps for Chinese, Japanese and Korean fonts (about 2.5 MB): a PDF that uses one of those fonts shows no text from that font in the book reader; every other PDF reads as before.
    // They are assets of pdfbox-android (not Java resources), so they are left out by name with the assets pattern
    // Boxshelf's web pages are a downloaded pack (extras/packs/boxshelf-web.zip): Game Hub's native shelf is the default
    if (pulseApp == null) android.androidResources.ignoreAssetsPattern = "!.svn:!.git:!.ds_store:!*.scc:.*:!CVS:!thumbs.db:!picasa.ini:!*~" + cjkMaps.joinToString("") { ":!$it" } + ":!boxshelf"
    packaging { resources.excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "META-INF/versions/9/OSGI-INF/MANIFEST.MF", "META-INF/versions/*/OSGI-INF/MANIFEST.MF", "META-INF/versions/9/module-info.class", "org/bouncycastle/pqc/crypto/picnic/**") } // (Picnic: a post-quantum signature never used here, 1 MB of tables) // the last two: BouncyCastle ships them in several jars
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.0.4") // java.time, Iterable.forEach ... on Android 5 to 7
    implementation("com.tom-roush:pdfbox-android:2.0.27.0") { // reads the text of a PDF for the book reader (text PDFs are reflowed)
        exclude(group = "org.bouncycastle") // the app already ships bcprov 1.79 (bcpkix below); the 1.72 copy clashes with it
    }
    // Supernova (the Material / AMOLED home screen): in Pulse itself and the launcher app (not in the other single apps)
    (project.findProperty("pulseApp") as String?)?.trim()?.takeIf { it.isNotEmpty() }.let { app -> if (app == null || app == "launcher") implementation(project(":supernova")) }
    "fullImplementation"(project(":aistt")) // voice typing without any speech engine: whisper.cpp (arm64)
    // the torrent engine of the download manager (magnet links): libtorrent for 64-bit phones only (about 7 MB), in the free-software full build only (src/fossFull);
    // the lite and the Google Play builds have the empty stand-in (src/lite, src/playFull)
    // (the foss+full configuration is created by the Android plugin after this block, so it is filled in when it appears)
    configurations.matching { it.name == "fossFullImplementation" }.configureEach {
        project.dependencies.add(name, "org.libtorrent4j:libtorrent4j:2.1.0-38")
        // Circle to Search's instant words (and every "read the text" of the app): ML Kit's bundled Latin model, the fast reader TextGrab uses, on the phone
        // Circle to Search's instant words (and every "read the text" of the app): ML Kit's bundled Latin model, no Play services needed;
        // its native library is left out of the APK and downloaded from Pulse's own release on first use (the models, 1.5 MB, stay in)
        project.dependencies.add(name, "com.google.mlkit:text-recognition:16.0.1")
        // Circle to Search's translation on the phone: language packs downloaded once (extras/cts/ui/CtsLocalTr.kt, reached by reflection)
        project.dependencies.add(name, "com.google.mlkit:translate:17.0.3")
        project.dependencies.add(name, "com.google.mlkit:language-id:17.0.6")
        // (its native part, libtorrent4j-android-arm64, is not built in: the engine fetches it on first use, see TorrentEngine.ensureLib)
    }
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.19.2") // (its native part is left out of the APK and downloaded with the model) the handwriting line reader of Circle to Search (PaddleOCR PP-OCRv5, extras/cts/utils/HandwritingOcr.kt)
    "fullImplementation"("com.google.ai.edge.litertlm:litertlm-android:0.20.1") { // Pulse AI: LiteRT-LM, the engine of Google AI Edge Gallery (Gemma 4 E2B/E4B .litertlm, GPU/CPU/NPU), Apache 2.0; full builds only
        // LiteRT 2.x carries the same org.tensorflow.lite classes as tensorflow-lite below (the gallery's picture search): two copies fail the build, so the one already here is kept
        exclude(group = "com.google.ai.edge.litert", module = "litert"); exclude(group = "com.google.ai.edge.litert", module = "litert-api")
        // (the excluded litert AAR also carried libLiteRt.so, which liblitertlm_jni.so needs: it is kept by hand in src/full/jniLibs, from litert 2.4.1; without it every model failed with "LiteRtLmJni")
    }
    implementation("org.tensorflow:tensorflow-lite:2.16.1") // the gallery search names what is in a picture (EfficientNet-Lite0, assets/photoai), on the phone; Apache 2.0
    implementation("org.maplibre.gl:android-sdk-opengl:13.8.0") // Maps (extras/maps): vector 3D map and saved areas, BSD-2; the OpenGL build (the default one needs Vulkan), about 4 MB in the APK
    implementation("androidx.car.app:app:1.4.0") // Maps on Android Auto (extras/maps/MapCar.kt): turn-by-turn on the car screen, Apache-2.0
    implementation("androidx.heifwriter:heifwriter:1.0.0") // the camera saves HEIF pictures (extras/camera/CameraStore.kt), Apache-2.0
    implementation("com.google.zxing:core:3.5.3") // reads the QR code of an authenticator from a picture
    // Punk Store (extras/punk, GPL-3.0, tools/port_punkstore.py): Google Play through Aurora's gplayapi (Apache-2.0, it needs its protobuf classes on the compile path),
    // the APK sites read as HTML with jsoup (MIT)
    implementation("com.gitlab.AuroraOSS:gplayapi:3.6.3")
    implementation("com.google.protobuf:protobuf-javalite:4.34.1")
    implementation("org.jsoup:jsoup:1.18.1")
    add("playImplementation", "com.google.mlkit:translate:17.0.3") // Circle to Search: translation on the phone with downloadable language packs
    add("playImplementation", "com.google.mlkit:language-id:17.0.6")
    add("playImplementation", "com.google.android.gms:play-services-mlkit-text-recognition:19.0.1") // reads the text of a photo on the phone (calculator, keyboard scan); the play build only
    add("playImplementation", "com.android.billingclient:billing:8.0.0") // Google Play one-time purchase (Premium), the play build only
    add("playImplementation", "com.google.android.gms:play-services-ads:23.6.0") // AdMob: banner and rewarded ads, the play build only
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.autofill:autofill:1.1.0") // the password manager's suggestions inside the keyboard bar (inline autofill, Android 11+)
    implementation("androidx.credentials:credentials:1.3.0") // Pulse as a password and passkey provider of Android 14+ (features/PasskeyService.kt)
    implementation("com.yubico.yubikit:android:2.9.0") // a YubiKey over NFC and USB (features/SecurityKey.kt), Apache-2.0
    implementation("com.yubico.yubikit:fido:2.9.0") // passkeys on the YubiKey (CTAP2)
    implementation("androidx.webkit:webkit:1.12.1") // Browser (extras/browser): force-dark on the phone's own WebView, no bundled engine
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.fragment:fragment:1.5.4") // 1.3.0+ needed by ActivityResult APIs (lint InvalidFragmentVersionForActivityResult)
    implementation("androidx.biometric:biometric:1.1.0") // App Lock: fingerprint prompt (applock/LockService.kt)
    implementation(platform("androidx.compose:compose-bom:2024.09.02"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlin:kotlin-stdlib:2.3.21")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.9.20")
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.9.20")
    implementation("com.squareup.okio:okio:3.9.0")
    implementation("org.apache.commons:commons-compress:1.21") // 7z and tar.bz2 / tar.xz in the file manager (features/ExplorerArchive.kt)
    implementation("org.tukaani:xz:1.9") // LZMA / XZ for commons-compress
    implementation("net.lingala.zip4j:zip4j:2.11.5") // password-protected zip (AES), written and read in the file manager (features/ExplorerZip.kt, ExplorerArchive.kt)
    implementation("com.github.junrar:junrar:7.5.5") // rar in the file manager
    implementation("org.slf4j:slf4j-api:1.7.36") // junrar logs through it
    implementation("com.android.tools.build:apksig:8.5.2") // signs the font pack APK on the phone (features/FontChanger.kt)
    implementation("androidx.media3:media3-exoplayer:1.4.1") // Apache-2.0; music player (extras/music), 1.4.1 is the last with minCompileSdk 34
    implementation("androidx.media3:media3-session:1.4.1") // MediaSessionService: background playback and media notification
    implementation("androidx.media3:media3-transformer:1.4.1") // Media tools: shrinking and converting video and music
    implementation("androidx.media3:media3-effect:1.4.1")
    implementation("androidx.media3:media3-ui:1.4.1") // PlayerView in extras/video
    // YTXTube (extras/ytx, GPL-3.0): YouTube streams (NewPipeExtractor, GPL-3.0), DASH/HLS, an OkHttp data source, the download cache, Coil for the thumbnails
    implementation("androidx.media3:media3-exoplayer-dash:1.4.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.4.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.4.1")
    implementation("androidx.media3:media3-database:1.4.1")
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.27.1") // 0.27.2 needs Kotlin 2.4 or newer to compile against
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // Files' Connect (files/remote): SFTP and the SSH terminal (JSch, the maintained fork, BSD-3-Clause) and Windows shares (smbj, Apache-2.0).
    // FTP, WebDAV, Telegram (Bot API) and Google Photos are Pulse's own code over sockets and OkHttp; the remote desktop reuses the Linux X screen's VNC viewer
    implementation("com.github.mwiede:jsch:0.2.24")
    implementation("com.hierynomus:smbj:0.14.0") { exclude(group = "org.slf4j"); exclude(group = "org.bouncycastle") } // slf4j-api 1.7.36 and bcprov 1.79 are already here
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("io.coil-kt:coil-gif:2.7.0")
    // The code editor (Files and Notes, extras/code): Sora Editor (LGPL-2.1) with TextMate grammars (the VS Code ones, as in Xed-Editor, GPL-3.0): highlighting for about forty languages
    implementation("io.github.rosemoe:editor:0.24.4")
    implementation("io.github.rosemoe:language-textmate:0.24.4")
    compileOnly(files("libs/xposed-stub.jar")) // BlackOut (extras/blackout): the Xposed API classes come from LSPosed / Vector at run time
    implementation("androidx.datastore:datastore-preferences:1.1.1") // Lucid clock (extras/lucid): its settings
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3") // Lucid clock: viewModel() in Compose
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3") // Relay (extras/relay, Apache-2.0): its protocol messages
    // the watch manager's ADB client (GPL-3.0-or-later OR Apache-2.0); its bcprov-jdk15to18 is left out, bcprov-jdk18on 1.79 is already here
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1") { exclude(group = "org.bouncycastle") }
    implementation("org.bouncycastle:bcpkix-jdk18on:1.79") // Relay: the self-signed certificate of this device (mutual TLS)
    implementation("androidx.palette:palette-ktx:1.0.0") // Palette (extras/palette): the colours of a wallpaper
    implementation("androidx.work:work-runtime-ktx:2.9.1") // ServiceWatchdog: periodic CheckWorker (extras/watchdog); 2.10 needs compileSdk 35
    // Apache-2.0; builds the MMS PDU for attachments in Messages (Messages.kt). okhttp 2.x is left out: the system MMS stack sends it, and okio 3 is already in use
    implementation("com.klinkerapps:android-smsmms:5.2.6") { exclude(group = "com.squareup.okhttp") }
    testImplementation("junit:junit:4.13.2") // JVM tests for extras/music (M3uParserTest)
    testImplementation("org.robolectric:robolectric:4.14.1"); testImplementation(platform("androidx.compose:compose-bom:2024.09.02")); testImplementation("androidx.compose.ui:ui-test-junit4"); testImplementation("androidx.test:monitor:1.6.1"); implementation("androidx.compose.ui:ui-test-manifest")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
}

composeCompiler { includeComposeMappingFile.set(false) }
