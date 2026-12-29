-dontwarn okio.**
-dontwarn com.android.apksig.**
-keep class com.android.apksig.** { *; }

-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class rikka.sui.** { *; }
-dontwarn rikka.sui.**

-dontwarn org.apache.commons.compress.**
-dontwarn org.tukaani.xz.**
-dontwarn com.github.junrar.**
-dontwarn org.slf4j.**
-dontwarn org.brotli.**
-dontwarn com.github.luben.**
-dontwarn org.objectweb.asm.**

# Klinker MMS library (Messages attachments): its HTTP path needs okhttp 2.x, which is left out on purpose; the system MMS stack is used, so these classes are never called
-dontwarn com.squareup.okhttp.**

# android-smsmms ships its own copies of android.net.LinkProperties and friends; R8 renamed them and inlined their private fields into Hw.kt (VerifyError). Keep the names so the platform classes are used.
-keep class android.net.LinkAddress { *; }
-keep class android.net.LinkProperties { *; }
-keep class android.net.LinkProperties$1 { *; }
-keep class android.net.RouteInfo { *; }
-keep class android.net.ProxyProperties { *; }

# BlackOut (extras/blackout): the Xposed entry and the status object are found by name from outside; the Xposed API itself comes from the framework
-keep class com.umutk.pulse.extras.blackout.XposedInit { *; }
-keep class com.umutk.pulse.extras.blackout.Status { *; }
-keep class com.umutk.pulse.extras.blackout.AppWatch { *; }
-dontwarn de.robv.android.xposed.**

# Relay (extras/relay): kotlinx.serialization serializers of the protocol, and the optional classes BouncyCastle only touches when present
-keepclassmembers class com.vythera.relay.** { *** Companion; }
-keepclasseswithmembers class com.vythera.relay.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.vythera.relay.**$$serializer { *; }
-dontwarn org.bouncycastle.**
-dontwarn javax.naming.**

# pdfbox-android (the book reader's PDF text) names optional libraries it never uses in Pulse: their classes are not in the app
-dontwarn org.bouncycastle.**
-dontwarn com.gemalto.**
-dontwarn com.github.jaiimageio.**

# the Google Mobil Reklamlar SDK refers to an Android 14 class (loudness control) that the build's SDK does not have; the ads do not use it
-dontwarn android.media.LoudnessCodecController**

-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken
-keepattributes Signature
-keepattributes *Annotation*


# the torrent engine: JNI (swig) classes are called from native code
-keep class org.libtorrent4j.** { *; }
-dontwarn org.libtorrent4j.**
# Pulse AI (LiteRT-LM): its native library finds LiteRtLmJni's functions by the class name (Java_com_google_ai_edge_litertlm_LiteRtLmJni_*)
# and looks up its Java classes, fields and callbacks by name; renamed, the engine never loads ("NoClassDefFoundError: ...LiteRtLmJni" on every model)
-keep class com.google.ai.edge.litertlm.** { *; }
-keep interface com.google.ai.edge.litertlm.** { *; }
-dontwarn com.google.ai.edge.litertlm.**
# TensorFlow Lite (the gallery search): its optional GPU delegate is not used
-dontwarn org.tensorflow.lite.gpu.GpuDelegateFactory$Options
-dontwarn org.tensorflow.lite.gpu.**

# YTXTube (extras/ytx): NewPipeExtractor runs YouTube's player JavaScript in Rhino, and reads its JSON by reflection
-keep class org.mozilla.javascript.** { *; }
-keep class org.mozilla.classfile.ClassFileWriter
-dontwarn org.mozilla.javascript.tools.**
-dontwarn javax.script.**
-dontwarn java.beans.**
-dontwarn org.ietf.jgss.**
-dontwarn javax.annotation.**
-dontwarn jdk.dynalink.**
-keep class org.schabi.newpipe.extractor.** { *; }
-keep class com.grack.nanojson.** { *; }
-keep class org.jsoup.** { *; }
-dontwarn org.jsoup.**

# watch manager: libadb-android and its SPAKE2 pairing (native, found by name)
-keep class io.github.muntashirakon.** { *; }
-dontwarn io.github.muntashirakon.**

# the keyboard model in Rust: its JNI functions are found by the class and method names
-keep class com.umutk.pulse.extras.keyboard.CharLmNative { native <methods>; }

# the native shelf (Rust, wgpu): JNI functions are found by the class and method names
-keep class com.umutk.pulse.extras.gamehub.NativeShelf { native <methods>; }
-keep class com.umutk.pulse.features.FileSearchNative { native <methods>; }
-keep class com.umutk.pulse.extras.ytx.YtFeedNative { native <methods>; }
-keep class com.umutk.pulse.extras.camera.FlowNet { native <methods>; }

# the code editor (Sora Editor and its TextMate engine): grammars are read by name and tm4e / joni use reflection
-keep class io.github.rosemoe.sora.** { *; }
-keep class org.eclipse.tm4e.** { *; }
-keep class org.joni.** { *; }
-keep class org.jcodings.** { *; }
-dontwarn org.eclipse.jdt.annotation.**
-dontwarn io.github.rosemoe.sora.**
-dontwarn org.eclipse.tm4e.**
-dontwarn org.snakeyaml.**
-dontwarn org.joni.**
-keep class com.umutk.pulse.ai.MlKitOcr { <init>(); *; }

# Circle to Search language packs: ML Kit Translate and language id are reached by reflection (extras/cts/ui/CtsLocalTr.kt)
-keep class com.google.mlkit.nl.** { *; }
-keep class com.google.mlkit.common.model.** { *; }
-keep class com.google.android.gms.tasks.Tasks { *; }
-keep class com.google.android.gms.tasks.Task { *; }
-dontwarn com.google.mlkit.nl.**

# the floating keyboard's key server, started by name through app_process as the shell user
-keep class com.umutk.pulse.extras.keyboard.KeyServer { public static void main(java.lang.String[]); }
-keep class com.umutk.pulse.extras.launcher.AppWinServer { public static void main(java.lang.String[]); }
-keep class com.umutk.pulse.extras.ai.AiScreenServer { public static void main(java.lang.String[]); }

# Punk Store (extras/punk): the Play library's models (AuthData is saved with kotlinx.serialization, App and PlayFile are Parcelable) stay whole;
# protobuf-lite reads a message's fields by name, so every message keeps its fields. The rest of the library and of protobuf is shrunk like any code:
# keeping all of com.aurora.gplayapi and com.google.protobuf put their unused proto builders and getters (megabytes of code) into every APK of Pulse, the apps on their own too
-keep class com.aurora.gplayapi.data.** { *; }
-keepclassmembers class * extends com.google.protobuf.GeneratedMessageLite { <fields>; }
-dontwarn org.slf4j.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-dontwarn org.jspecify.annotations.**
-dontwarn com.google.re2j.**

# The ahead-of-time profile (src/main/baseline-prof.txt) names its code by package (com/umutk/pulse/extras/ytx/** and the like). With the package names
# shortened by the shrinker those rules matched nothing, and the code they name (YTXTube, the keyboard, the looks) ran interpreted after every update.
-keeppackagenames com.umutk.pulse.**
-keeppackagenames androidx.media3.**
-keeppackagenames androidx.compose.foundation.lazy.**
-keeppackagenames coil.**
-keeppackagenames okhttp3.**
-keeppackagenames okio.**

# Files' Connect (files/remote): JSch loads its ciphers, key exchanges and signatures by class name from its own config; smbj builds its packets
# and its message bus (mbassador) by reflection. Only their names and constructors are kept, the rest is shrunk.
-keepnames class com.jcraft.jsch.**
-keep class com.jcraft.jsch.** { <init>(...); }
-dontwarn com.jcraft.jsch.**
-keep class com.hierynomus.** { <init>(...); }
-keepnames class com.hierynomus.**
-keep class net.engio.mbassy.** { *; }
-keepclassmembers class com.hierynomus.** { @net.engio.mbassy.listener.Handler *; }
-dontwarn com.hierynomus.**
-dontwarn net.engio.mbassy.**
-dontwarn javax.el.**

# the YubiKey library names its annotations' packages, which are not in the app
-dontwarn edu.umd.cs.findbugs.annotations.**
-dontwarn javax.annotation.**
-keep class com.yubico.yubikit.fido.** { *; }


# Kotlin's own null checks on every parameter (a call and a name for each): the compiler has already made sure of them, and together they are a large part of the code
-assumenosideeffects class kotlin.jvm.internal.Intrinsics {
    static void checkNotNullParameter(java.lang.Object, java.lang.String);
    static void checkParameterIsNotNull(java.lang.Object, java.lang.String);
    static void checkNotNullExpressionValue(java.lang.Object, java.lang.String);
    static void checkExpressionValueIsNotNull(java.lang.Object, java.lang.String);
}

# small updates of the code (Live.kt): Android makes it by its name; one name for all source files, or every build would change every class
-keep class com.umutk.pulse.LiveFactory { *; }
-keep class com.umutk.pulse.PulseApp { <init>(); }
-renamesourcefileattribute SourceFile
