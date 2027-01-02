package com.umutk.pulse.extras.gamehub

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.extras.store.ExtraModule
import com.umutk.pulse.extras.store.HdWalls
import com.umutk.pulse.extras.store.StoreInstaller
import com.umutk.pulse.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Every game of Game Hub stands on one shelf (the phone's own, the built-in ones, the small web games and the card and tile games), and a kind can be picked from it beside "All". */
internal object WebRacks {
    const val ALL = 0; const val PHONE = 1; const val TABLE = 2; const val ACTION = 3; const val ARCADE = 4; const val PUZZLE = 5; const val SPORT = 6; const val STRATEGY = 7; const val ADVENTURE = 8; const val WORDS = 9; const val KIDS = 10; const val CALM = 11; const val OWN = 12
    fun name(k: Int) = when (k) { ALL -> tr("All", "Tümü"); PHONE -> tr("Installed", "Yüklü"); OWN -> tr("Built-in", "Yerleşik"); TABLE -> tr("Table", "Masa"); ACTION -> tr("Action", "Aksiyon"); ARCADE -> tr("Arcade", "Atari"); PUZZLE -> tr("Puzzle", "Bulmaca")
        SPORT -> tr("Sport and racing", "Spor ve yarış"); STRATEGY -> tr("Strategy and building", "Strateji ve kurma"); ADVENTURE -> tr("Adventure", "Macera"); WORDS -> tr("Words and quiz", "Kelime ve bilgi"); KIDS -> tr("Kids", "Çocuk"); else -> tr("Calm", "Sakin") }

    private fun ids(s: String) = s.trim().split(' ').toSet()
    /** The arcade pack's games by kind (their folders); one that is not named here is an arcade game. */
    private val WEB: Map<Int, Set<String>> = mapOf(
        TABLE to ids("kibrit ilmek mumpayi gamenight dicebag"),
        ACTION to ids("ismarlama sonada kose tuzbiber acikisik nar damdan moloz kutualay komurkemik heybe ocak erlik sonperde kovanalti incehava alleyknights blackout blindfire broadside buccaneer bughunt emberwatch doorbusters ghostshift prismswarm ridiculouswars salvagerun shatter splatcraft woolrampage flockfortress tranqsafari turkeyescape ashgrove hookline cartastrophe lawnchairaces shadowcabinet"),
        PUZZLE to ids("pijama dizgi yuzyil gecit dosyalar dailybrain kindredcrossing pourpuzzle nailit spareme deckvolution chimeracounter"),
        SPORT to ids("nightrush ridgerun dustwake cotacero patika backyardopen dustrally redline skymarble sleighrun hooked spearfish"),
        STRATEGY to ids("kirinti parsel leke tenekeay sahte zemheri kirkgece hatta brinewell gecegunduz kirkyama avuc aksamcani sayim dikentepe buyurun aktarma hileli tabya karakoc castledefense emberpass empirerush gridkeeper guildmaster merlin permitpending reddome tidelands understone stafftraining brambleandbrew goodhelp mytharium"),
        ADVENTURE to ids("kilim tuzbulteni kabukada sisalti yedikat koztac blockvale bramblebear deeplantern deeprail firstlight hollowkeep lanternsea leaffetch mittenmountain pigeon floodwaterrun"),
        WORDS to ids("tricktype mathtricks stitchandscript"),
        KIDS to ids("barncount critterpuzzles glowtrace minipainters paintgarage pizzashop popquiz unicornmeadow"),
        CALM to ids("hane adres pelte maya bardak koliler lufer sogutlu aquarium saltaquarium dusk heron handscroll sunwake quilthill appalachianeagle peregrine"))
    private val WEB_OF: Map<String, Int> = WEB.flatMap { (k, l) -> l.map { it to k } }.toMap()
    /** The built-in games that carry no kind of their own. */
    private val BUILT: Map<String, Int> = mapOf(
        ACTION to ids("blade nebula fighter horde p4fps asteroid invaders"), ADVENTURE to ids("lostpath voxel calradia spellmerge dungeon"), TABLE to ids("checkers othello connect4 battleship mancala blackjack ttt shutbox p13_bj_classic"),
        PUZZLE to ids("2048 tetris sudoku minesweeper sokoban bubble samegame pipes"), SPORT to ids("drift3d hillclimb golf pool bowling racing p4marble sim_drive sim_hpipe sim_hoops sim_glide"),
        STRATEGY to ids("bastion td village p3empire p3roads idle p14_idle_cookie farm factory siege tinyrts endzone")).flatMap { (k, l) -> l.map { it to k } }.toMap()
    private val CAT: Map<String, Int> by lazy { MegaGames.LIST.associate { m -> m.id to (BUILT[m.id] ?: when (m.cat) { "ACTION" -> ACTION; "PUZZLE" -> PUZZLE; "SPORT", "SPORTS", "RACING" -> SPORT; "STRATEGY", "SIMULATION" -> STRATEGY; "RPG", "3D" -> ADVENTURE; "WORD", "WORDS", "QUIZ" -> WORDS; "CARDS" -> TABLE; "STRESS" -> CALM; else -> ARCADE }) } }

    /** The kind of the game [pkg]. */
    fun of(pkg: String): Int = when {
        MegaGames.isMega(pkg) -> CAT[pkg.removePrefix(MegaGames.PREFIX)] ?: ARCADE
        HtmlGames.isHtml(pkg) -> HtmlGames.idOf(pkg).let { id -> if (ArcadePack.table(id)) TABLE else if (ArcadePack.owns(id)) WEB_OF[id.removePrefix("arc")] ?: ARCADE else if (HtmlGames.Online.owns(id)) ADVENTURE else ARCADE }
        else -> PHONE }

    /** Everything that is not an app of the phone: our card and tile games, the big built-in ones, the web games, the small built-in ones. */
    private fun games(c: Context): List<GameRow> { fun row(m: MegaGames.Item) = GameRow(MegaGames.PREFIX + m.id, m.name)
        val built = runCatching { if (MegaGames.enabled(c)) MegaGames.LIST.filter { it.id !in MegaGames.removed(c) } else emptyList() }.getOrDefault(emptyList())
        val (table, web) = runCatching { HtmlGames.list(c) }.getOrDefault(emptyList()).partition { ArcadePack.table(it.id) }; fun row(m: HtmlGames.Item) = GameRow(HtmlGames.PREFIX + m.id, m.name)
        return (table.map { row(it) } + built.filter { it.big }.map { row(it) } + web.map { row(it) } + built.filter { !it.big }.map { row(it) }).distinctBy { it.pkg } }

    /** Those games, read again when a pack has come in; a pack that is missing is asked for until it is there. */
    @Composable fun extras(): State<List<GameRow>> { val ctx = LocalContext.current; val rev by StoreInstaller.rev.collectAsState()
        LaunchedEffect(Unit) { while (true) { val miss = withContext(Dispatchers.IO) { listOf(ArcadePack.TABLE, ArcadePack.ID).filter { !ArcadePack.current(ctx, it) } }; if (miss.isEmpty()) break; miss.forEach { ArcadePack.ensure(ctx, it) }; delay(5_000) } }
        return produceState(kept, rev, ShelfSync.rev.intValue) { value = withContext(Dispatchers.IO) { games(ctx) }; kept = value } }
    /** What was read last: a shelf opened again is full at once. */
    private var kept: List<GameRow> = emptyList()

    /** The games of kind [k]. */
    @Composable fun pick(k: Int, own: List<GameRow>, extras: List<GameRow>): List<GameRow> = remember(k, own, extras) { when (k) { ALL -> own + extras; PHONE -> own; OWN -> extras; else -> extras.filter { of(it.pkg) == k } } }

    /** Which games are shown: the choice made last, all of them the first time. With nothing installed on the phone the built-in ones take the place of an empty shelf. */
    @Composable fun chosen(own: List<GameRow>): androidx.compose.runtime.MutableIntState { val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("gamehub_rack", Context.MODE_PRIVATE) }
        val s = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(sp.getInt("last", ALL).coerceIn(ALL, OWN)) }
        LaunchedEffect(s.intValue) { sp.edit().putInt("last", s.intValue).apply() }
        LaunchedEffect(s.intValue, own.isEmpty()) { if (s.intValue == PHONE && own.isEmpty()) { delay(4_000); s.intValue = OWN } }
        return s }

    /** All, the installed ones and the built-in ones beside each other; the kinds stand together behind one button. */
    @Composable fun Switch(now: Int, modifier: Modifier = Modifier, pick: (Int) -> Unit) = Row(modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x22FFFFFF)).horizontalScroll(rememberScrollState())) {
        GameUpdates.Pill()
        for (k in listOf(ALL, PHONE, OWN)) Text(name(k), maxLines = 1, color = if (now == k) Color.Black else Color.White, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (now == k) Color.White else Color.Transparent).clickable { pick(k) }.padding(horizontal = 14.dp, vertical = 8.dp))
        val kind = now in TABLE..CALM; val ink = if (kind) Color.Black else Color.White; val open = remember { androidx.compose.runtime.mutableStateOf(false) }
        // what is installed on the phone has no kinds: the button folds away
        androidx.compose.animation.AnimatedVisibility(now != PHONE, enter = androidx.compose.animation.expandHorizontally() + androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.shrinkHorizontally() + androidx.compose.animation.fadeOut()) { androidx.compose.foundation.layout.Box { Row(Modifier.clip(RoundedCornerShape(20.dp)).background(if (kind) Color.White else Color.Transparent).clickable { open.value = true }.padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(if (kind) name(now) else tr("Kinds", "Türler"), maxLines = 1, color = ink, fontSize = 13.sp); androidx.compose.foundation.layout.Spacer(Modifier.padding(start = 6.dp)); FluentIcon("chevron", ink, 14.dp) }
            com.umutk.pulse.ThemedMenu(open.value, { open.value = false }) { for (k in TABLE..CALM) com.umutk.pulse.ThemedMenuItem(name(k), { open.value = false; pick(k) }, checked = k == now) } } } }

    /** What Game Hub fetches: shown in its settings with how far it is. */
    val packs: List<ExtraModule> get() = listOf(ArcadePack.TABLE, ArcadePack.ID, "megagames", "voxelcraft").mapNotNull { HdWalls.fallback(it) }
    /** All of them at once and by themselves, when Game Hub opens. */
    fun fetch(c: Context) { for (m in packs) if (m.id != VoxelPack.ID || "voxel" !in MegaGames.removed(c)) ArcadePack.ensure(c, m.id) }
}
