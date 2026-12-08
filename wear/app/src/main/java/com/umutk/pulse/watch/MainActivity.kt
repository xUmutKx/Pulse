package com.umutk.pulse.watch

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.umutk.pulse.watch.apps.Apps
import com.umutk.pulse.watch.apps.Prefs

/** Pulse Watch: the home (time in the middle, quick controls to the left, the apps to the right) and every app; a swipe to the right goes back. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.load(this)
        // the extra apps (Music, Video, YouTube, Toolkit, Phone) are launcher icons of their own: an alias of this activity names the page to open
        // a tile opens a page directly ("route" in the intent)
        val start = intent?.getStringExtra("route")?.takeIf { r -> (Apps.all + Apps.inner).any { it.route == r } }
            ?: runCatching { packageManager.getActivityInfo(componentName, android.content.pm.PackageManager.GET_META_DATA).metaData?.getString("route") }.getOrNull() ?: "home"
        setContent { WatchApp(start) }
    }
}

@Composable
private fun WatchApp(start: String) {
    val nav = rememberSwipeDismissableNavController()
    Apps.open = { route -> nav.navigate(route) }
    SwipeDismissableNavHost(navController = nav, startDestination = start) {
        composable("home") { HomeScreen(onOpen = { route -> nav.navigate(route) }) }
        (Apps.all + Apps.inner).forEach { app -> composable(app.route) { app.screen() } }
    }
}
