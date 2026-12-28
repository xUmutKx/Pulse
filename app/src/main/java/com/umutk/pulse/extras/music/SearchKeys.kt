package com.umutk.pulse.extras.music

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.delay

/** A search box and the keyboard: the whole box (its icon and its edges too, not only the line of text) brings the keyboard up. */
internal class SearchKeys(private val focus: FocusRequester, private val source: MutableInteractionSource, private val ask: () -> Unit) {
    /** For the box around the text field. */
    val box: Modifier get() = Modifier.clickable(source, null) { ask() }
    /** For the text field. */
    val field: Modifier get() = Modifier.focusRequester(focus)
}

/** [open]: the keyboard comes up by itself when the box appears. It is asked for until it is there: one call is lost when the page is still being laid out. */
@Composable
internal fun rememberSearchKeys(open: Boolean = false): SearchKeys {
    val focus = remember { FocusRequester() }
    val source = remember { MutableInteractionSource() }
    val keyboard = LocalSoftwareKeyboardController.current
    val view = LocalView.current
    var asked by remember { mutableIntStateOf(if (open) 1 else 0) }
    LaunchedEffect(asked) {
        if (asked == 0) return@LaunchedEffect
        for (i in 0 until 6) {
            if (i > 0 || asked == 1 && open) delay(120)
            if (i > 0 && ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true) break
            if (!view.hasWindowFocus()) continue
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
    }
    return remember(focus) { SearchKeys(focus, source) { asked++ } }
}
