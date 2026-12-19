package com.umutk.pulse.extras.punk

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Repo Radar: the projects the store follows on GitHub, GitLab, Codeberg (and Obtainium sources) that are on this phone, with the newest release
 * beside the installed version; the ones with something newer come first. A project is added in "GitHub sources" (owner/repo, a Git URL, an Obtainium JSON).
 */
@Composable
internal fun RepoRadarPage(s: Store, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { s.loadGithubSources() }
    class Row3(val a: AppItem, val installed: String, val newer: Boolean)
    val rows = s.ghMap.values.mapNotNull { a ->
        val real = s.ghReal(a.pkg)
        val have = runCatching { ctx.packageManager.getPackageInfo(real, 0).versionName }.getOrNull() ?: return@mapNotNull null
        Row3(a, have.orEmpty(), a.versionName.isNotBlank() && Updater.isNewer(a.versionName, have.orEmpty()))
    }.sortedWith(compareByDescending<Row3> { it.newer }.thenBy { it.a.name.lowercase() })
    LazyColumn(contentPadding = PaddingValues(bottom = 40.dp)) {
        item { Text(if (rows.isEmpty()) t("Kurulu GitHub / GitLab / Codeberg projesi yok. 'GitHub kaynakları'ndan ekleyip kur.", "No installed GitHub / GitLab / Codeberg project yet. Add one in 'GitHub sources' and install it.")
            else t("${rows.count { it.newer }} güncelleme var · ${rows.size} proje izleniyor", "${rows.count { it.newer }} updates · ${rows.size} projects followed"), Modifier.padding(16.dp, 12.dp), color = Steam.btn, fontSize = 13.sp, letterSpacing = 1.sp) }
        items(rows, key = { it.a.pkg }) { r ->
            Row(Modifier.fillMaxWidth().clickable { onOpen(r.a.pkg) }.padding(16.dp, 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(r.a.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(when (r.a.source) { "GITLAB" -> "GitLab"; "CODEBERG" -> "Codeberg"; "OBTAINIUM" -> "Obtainium"; else -> "GitHub" } + " · " + r.installed, color = Steam.dim, fontSize = 12.sp)
                }
                Text(if (r.newer) "↑ ${r.a.versionName}" else "✓ ${r.a.versionName}", color = if (r.newer) Steam.greenA else Steam.dim, fontSize = 13.sp)
            }
        }
    }
}
