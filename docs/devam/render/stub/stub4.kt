package androidx.lifecycle.compose
val LocalLifecycleOwner = androidx.compose.runtime.staticCompositionLocalOf<androidx.lifecycle.LifecycleOwner> { error("") }
