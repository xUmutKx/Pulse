package com.umutk.pulse.extras.maps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PIcon
import com.umutk.pulse.tr

/** The screen of the street's cash machine: the sum is typed on its keys, then taken out, put in, borrowed or paid back. Only the game's own money. */
internal object StreetTellerUi {
    private val key = Color(0xFF23282F); private val green = Color(0xFF7BE08A); private val soft = Color(0x99FFFFFF)
    private fun lira(n: Int) = "₺%,d".format(n)

    @Composable fun BoxScope.Machine(e: StreetErrands, close: () -> Unit) { var sum by remember { mutableIntStateOf(0) }; var wrong by remember { mutableStateOf(false) }
        fun go(ok: Boolean) { wrong = !ok; if (ok) sum = 0 }
        androidx.activity.compose.BackHandler { close() }
        Box(Modifier.fillMaxSize().background(Color(0x66000000)).clickable(indication = null, interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }) { close() })
        Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(10.dp).widthIn(max = 460.dp).fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(Color(0xF20E1013)).clickable(enabled = false) {}.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("ATM", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f)); Box(Modifier.size(40.dp).clip(RoundedCornerShape(20.dp)).background(key).clickable(onClick = close), contentAlignment = Alignment.Center) { PIcon("close", Color.White, 16.dp) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Told(tr("Cash", "Nakit"), e.money, green); Told(tr("Account", "Hesap"), e.saved, Color.White); Told(tr("Debt", "Borç"), e.owed, if (e.owed > 0) Color(0xFFFF8A80) else soft) }
            Text(lira(sum), color = if (wrong) Color(0xFFFF8A80) else Color.White, fontSize = 32.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 4.dp))
            for (l in listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9), listOf(-1, 0, -2))) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for (n in l) Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(key).clickable { wrong = false; sum = when (n) { -1 -> 0; -2 -> sum / 10; else -> if (sum < 1_000_000) sum * 10 + n else sum } }, contentAlignment = Alignment.Center) {
                when (n) { -1 -> PIcon("close", Color(0xFFFF8A80), 18.dp); -2 -> PIcon("back", Color(0xFFF2D13A), 18.dp); else -> Text("$n", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium) } } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Act(tr("Withdraw", "Çek"), sum in 1..e.saved) { go(e.draw(sum)) }; Act(tr("Deposit", "Yatır"), sum in 1..e.money) { go(e.store(sum)) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Act(tr("Loan", "Kredi") + " ≤ " + lira(e.limit), sum in 1..e.limit) { go(e.borrow(sum)) }; Act(tr("Pay back", "Borç öde"), e.owed > 0 && sum > 0 && minOf(sum, e.owed) <= e.money) { go(e.repay(sum)) } } } }

    @Composable private fun androidx.compose.foundation.layout.RowScope.Told(name: String, n: Int, c: Color) = Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0xFF16191E)).padding(horizontal = 10.dp, vertical = 8.dp)) { Text(name, color = soft, fontSize = 12.sp, maxLines = 1); Text(lira(n), color = c, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
    @Composable private fun androidx.compose.foundation.layout.RowScope.Act(name: String, on: Boolean, f: () -> Unit) = Box(Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (on) Color(0xFF1F6FD0) else key).clickable(enabled = on, onClick = f), contentAlignment = Alignment.Center) { Text(name, color = if (on) Color.White else soft, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}
