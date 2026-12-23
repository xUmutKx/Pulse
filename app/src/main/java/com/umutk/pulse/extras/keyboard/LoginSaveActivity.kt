package com.umutk.pulse.extras.keyboard

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.umutk.pulse.PButton
import com.umutk.pulse.PCard
import com.umutk.pulse.R
import com.umutk.pulse.T
import com.umutk.pulse.extras.ucuzbul.PkField
import com.umutk.pulse.extras.ucuzbul.PkIcon
import com.umutk.pulse.features.AuthPrefs
import com.umutk.pulse.features.askSystemLock
import com.umutk.pulse.tr

/** "Save this login?" as a small window over the app, for when the keyboard has closed with the page (its own bar asks while it is open). */
class LoginSaveActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val id = intent.getIntExtra("id", 0)
        val p = LoginSaver.live()?.takeIf { it.id == id } ?: return finish()
        com.umutk.pulse.Cfg.load(this); com.umutk.pulse.Opt.load(this)
        val look = com.umutk.pulse.ExtraToolLook.get(this)
        setContent { com.umutk.pulse.LookHost(lookId = look) { Sheet(p, LoginSaver.browser(id)) } }
    }

    override fun onStop() { super.onStop(); com.umutk.pulse.AppLookGuard.leave(this) }

    @Composable
    private fun Sheet(p: LoginSaver.Pending, browser: Boolean) {
        var user by remember { mutableStateOf(p.user) }
        var site by remember { mutableStateOf(LoginSaver.site(p.id)) }
        val save = {
            val go = { LoginSaver.save(this, p.id, user, site); finish() }
            if (p.update && AuthPrefs.biometric(this)) askSystemLock(this, go, { finish() }) else go()
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .4f)).clickable(remember { MutableInteractionSource() }, null) { finish() }.navigationBarsPadding().imePadding().padding(16.dp), contentAlignment = Alignment.Center) {
            PCard(Modifier.widthIn(max = 420.dp).fillMaxWidth().clickable(remember { MutableInteractionSource() }, null) {}) {
                Column(Modifier.fillMaxWidth().padding(6.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PkIcon(R.drawable.vault_ic_key, T.text, 26.dp)
                        Column(Modifier.weight(1f)) {
                            Text(if (p.update) tr("Update password", "Şifreyi güncelle") else tr("Save password", "Şifreyi kaydet"), color = T.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            Text(p.label, color = T.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        // where it goes: the vault opens from here
                        Row(Modifier.clickable { com.umutk.pulse.features.ToolkitCatalog.pop(this@LoginSaveActivity, "vault") }.padding(6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.umutk.pulse.PIcon("lock", T.sub, 16.dp); Text(tr("Passwords", "Şifreler"), color = T.sub, fontSize = 12.sp)
                        }
                    }
                    PkField(user, { user = it }, tr("User name", "Kullanıcı adı"), Modifier.fillMaxWidth(), KeyboardType.Email, enabled = !p.update)
                    // a keyboard cannot read a page's address: the site can be named here
                    if (browser) PkField(site, { site = it }, tr("Site", "Site"), Modifier.fillMaxWidth(), KeyboardType.Uri, ime = ImeAction.Done)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PButton(tr("No", "Hayır"), Modifier.weight(1f)) { LoginSaver.resolve(this@LoginSaveActivity, false); finish() }
                        PButton(if (p.update) tr("Update", "Güncelle") else tr("Save", "Kaydet"), Modifier.weight(1f)) { save() }
                    }
                }
            }
        }
    }
}
