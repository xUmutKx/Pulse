#!/bin/sh
# Copies Pulse's Circle to Search (extras/cts) to a folder for the original CircleToSearch repo, without Pulse AI:
# CtsPulseAi.kt becomes an empty stub, the "pulse" answer source is removed from the menus. Usage: scripts/cts_export.sh <target-dir>
set -e
T="${1:?target dir}"
S=app/src/main/java/com/umutk/pulse/extras/cts
rm -rf "$T"; mkdir -p "$T"; cp -r "$S" "$T/cts"
cat > "$T/cts/ui/CtsPulseAi.kt" <<'K'
package com.umutk.pulse.extras.cts.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable

/** Pulse AI is not part of this app: the answer source does not exist here. */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun rememberPulseAiAnswer(on: Boolean, prompt: String, bmp: Bitmap?, found: String, links: List<Pair<String, String>>, retry: Int): CtsAnswer =
    CtsAnswer("", false, emptyList(), false, "pulse")
K
K="$T/cts/ui/CtsKit.kt"
sed -i 's/fun srcOk(id: String) = id == "google" || id == "pulse" || aiOn(id)/fun srcOk(id: String) = id == "google" || aiOn(id)/; s/fun pulseAi() = aiSource == "pulse"/fun pulseAi() = false/; s/listOf("google" to CtsWebAi.title("google"), "pulse" to CtsWebAi.title("pulse"))/listOf("google" to CtsWebAi.title("google"))/' "$K"
sed -i 's/if (src == "pulse") "Pulse AI" else //' "$T/cts/ui/CtsWebAi.kt"
echo "exported to $T (no Pulse AI). Still imports com.umutk.pulse.* helpers (tr, T, icons): bring those or replace them in the target repo."
grep -rn "extras\.ai" "$T" | head || true
