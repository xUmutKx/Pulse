package com.umutk.pulse.extras.aone

import android.app.Notification
import android.content.Intent
import android.content.SharedPreferences
import com.umutk.pulse.extras.blackout.Hooks
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import android.view.View
import android.widget.ImageView
import java.lang.reflect.Proxy
import java.util.concurrent.ConcurrentHashMap

/** Uygulama başına bildirim gruplama, Samsung güç menüsü düzenleme, durum çubuğu ikon sırası. */
internal object ExtraHooks {
    fun systemUi(cl: ClassLoader, prefs: SharedPreferences) {
        prefs.fresh()
        guarded("notif_ungroup") { ungroup(cl, prefs) }
        if (prefs.getBoolean("qs_icons", false)) guarded("qs_icons") { qsIcons(cl, prefs) }
        if (prefs.getBoolean("pm_custom", false)) guarded("pm_custom") { powerMenu(cl, prefs) }
        if (prefs.getBoolean("icon_order_on", false)) guarded("icon_order") { iconOrder(cl, prefs) }
    }

    // ───────── Hızlı panel simgeleri ─────────
    private fun qsIcons(cl: ClassLoader, prefs: SharedPreferences) {
        val rules = prefs.getString("qsi_match", "").orEmpty().split(';').mapNotNull { r ->
            val key = r.substringBefore('=')
            val png = prefs.getString("qsi_$key", null) ?: return@mapNotNull null
            val bytes = android.util.Base64.decode(png, android.util.Base64.NO_WRAP)
            val bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@mapNotNull null
            r.substringAfter('=').split(',') to bmp
        }
        val seen = HashSet<String>()
        val hook = object : AHook() {
            override fun after(p: HP) {
                runCatching {
                    val view = p.args.firstOrNull { it is android.widget.ImageView } as? android.widget.ImageView ?: return
                    val state = p.args.firstOrNull { it != null && it !is android.view.View && it !is Boolean } ?: return
                    val spec = X.get(state, "spec") as? String ?: return
                    // "custom(pkg/.Cls)" kutucuklarında yalnızca sınıf adına bak
                    val name = spec.substringAfterLast('.').substringAfterLast('/').lowercase().filter { it.isLetterOrDigit() }
                    // önce tam ad, sonra uzun parçalar: "data" gibi kısa anahtarlar başka kutucuğu yakalamasın
                    val bmp = (rules.firstOrNull { name in it.first } ?: rules.firstOrNull { r -> r.first.any { it.length >= 4 && it in name } })?.second
                    if (seen.add(spec)) Hooks.log("AOne-hook qsicon $spec -> ${bmp != null}")
                    if (bmp != null) view.setImageDrawable(android.graphics.drawable.BitmapDrawable(view.resources, bmp))
                }
            }
        }
        var n = 0
        listOf("com.android.systemui.qs.tileimpl.QSIconViewImpl", "com.android.systemui.qs.tileimpl.SecQSIconViewImpl").forEach { c ->
            runCatching { n += X.all(X.cls(c, cl), "updateIcon", hook) }
        }
        Hooks.log("AOne-hook qsicons rules=${rules.size} methods=$n")
    }

    // ───────── Bildirim gruplama ─────────
    private fun ungroup(cl: ClassLoader, prefs: SharedPreferences) {
        fun csv(k: String) = (prefs.getString(k, "") ?: "").split(',').filter { it.isNotBlank() }.toSet()
        val all = prefs.getBoolean("sui_no_grouping", false)
        var pkgs = csv("ungroup_pkgs")
        if (!all && pkgs.isEmpty()) return
        var read = SystemClock.uptimeMillis()
        fun wanted(p: String): Boolean {
            val now = SystemClock.uptimeMillis()
            if (now - read > 3000) { read = now; prefs.fresh(); pkgs = csv("ungroup_pkgs") }
            return all || p in pkgs
        }
        // groupKey isGroup()'u kullandığı için ham grup adından kendi anahtarımızı kuruyoruz
        fun key(s: StatusBarNotification): String {
            val g = runCatching { X.call(s, "getOverrideGroupKey") as String? }.getOrNull() ?: s.notification.group
            return "${s.packageName}|${s.user.hashCode()}|$g"
        }
        val hasChild = ConcurrentHashMap.newKeySet<String>()
        X.one(StatusBarNotification::class.java.name, cl, "isGroup", object : AHook() {
            override fun before(p: HP) {
                val s = p.self as StatusBarNotification
                if (!wanted(s.packageName)) return
                if (s.notification.flags and Notification.FLAG_GROUP_SUMMARY == 0) hasChild.add(key(s))
                p.result = false
            }
        })
        // Çocukları ayrı gösterilen grubun özet bildirimi listeden düşülür (yoksa fazladan bir satır kalır)
        val entry = X.cls("com.android.systemui.statusbar.notification.collection.NotificationEntry", cl)
        X.one("com.android.systemui.statusbar.notification.collection.ShadeListBuilder", cl, "applyFilters",
            entry, Long::class.javaPrimitiveType!!, List::class.java, object : AHook() {
                override fun after(p: HP) {
                    runCatching {
                        val s = X.get(p.args[0], "mSbn") as StatusBarNotification
                        if (s.notification.flags and Notification.FLAG_GROUP_SUMMARY != 0 && wanted(s.packageName) && key(s) in hasChild) p.result = true
                    }
                }
            })
    }

    // ───────── Güç menüsü ─────────
    private val SYSTEM_ACTIONS = listOf("power", "data_mode", "restart", "safe_mode", "lock_down_mode", "emergency_call", "medical_info",
        "side_key_settings", "force_restart_message")
    private val CUSTOM_LABELS = mapOf("restart_systemui" to "SystemUI", "restart_recovery" to "Recovery",
        "restart_download" to "Download", "soft_reboot" to "Soft reboot")

    private fun powerMenu(cl: ClassLoader, prefs: SharedPreferences) {
        val pkg = "com.samsung.android.globalactions.presentation"
        val presenter = X.cls("$pkg.SamsungGlobalActionsPresenter", cl)
        val vmClass = X.cls("$pkg.viewmodel.ActionViewModel", cl)
        val infoClass = X.cls("$pkg.viewmodel.ActionInfo", cl)
        @Suppress("UNCHECKED_CAST")
        val viewTypes = X.cls("$pkg.viewmodel.ViewType", cl).enumConstants.map { it as Enum<*> }
        fun viewType(i: Int) = viewTypes.firstOrNull { it.name == "CENTER_ICON_${i + 1}P_VIEW" }
            ?: viewTypes.first { it.name == "CENTER_ICON_CUSTOM_VIEW" }
        val custom = ConcurrentHashMap<Any, String>()

        fun run(name: String) {
            if (name == "restart_systemui") { Process.killProcess(Process.myPid()); return }
            val ctx = currentApp() ?: return
            ctx.startActivity(Intent(name).setClassName(PKG, "$CLS.AOneRebootActivity")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }

        fun customAction(global: Any, name: String): Any {
            val info = X.new(infoClass)
            X.call(info, "setName", name)
            X.call(info, "setLabel", CUSTOM_LABELS[name]!!)
            X.call(info, "setIcon", 0)
            val vm = Proxy.newProxyInstance(cl, arrayOf(vmClass)) { self, m, args ->
                when (m.name) {
                    "getActionInfo" -> info
                    "onPress" -> {
                        if (X.call(global, "isActionConfirming") != true) X.call(global, "confirmAction", self)
                        else {
                            X.call(global, "dismissDialog", false)
                            Handler(Looper.getMainLooper()).postDelayed({ run(name) }, 100)
                        }
                        null
                    }
                    "getLongPressTime" -> 500
                    "isAvailableShow" -> true
                    "showBeforeProvisioning" -> false
                    "getState" -> m.returnType.enumConstants?.firstOrNull { (it as Enum<*>).name == "off" }
                    "hashCode" -> System.identityHashCode(self)
                    "equals" -> self === args?.get(0)
                    "toString" -> "AOne:$name"
                    else -> null
                }
            }
            custom[vm] = name
            return vm
        }

        X.all(presenter, "createActions", object : AHook() {
            override fun after(p: HP) {
                guarded("pm_custom.create") {
                    prefs.fresh()
                    if (!prefs.getBoolean("pm_custom", false)) return
                    val order = (prefs.getString("pm_order", "") ?: "").split(',').filter { it.isNotBlank() }
                    if (order.isEmpty()) return
                    val g = p.self
                    val factory = X.get(g, "mViewModelFactory")
                    // önce hepsini üret; hiçbiri üretilemezse menüye dokunma
                    val built = order.mapNotNull { name ->
                        runCatching {
                            if (name in CUSTOM_LABELS) customAction(g, name)
                            else X.call(factory, "createActionViewModel", g, name)
                        }.getOrNull()
                    }
                    if (built.isEmpty()) return
                    (SYSTEM_ACTIONS + CUSTOM_LABELS.keys).forEach { X.call(g, "clearActions", it) }
                    built.forEachIndexed { i, vm ->
                        runCatching {
                            val info = X.call(vm, "getActionInfo")
                            X.call(info, "setViewType", viewType(i))
                            X.call(g, "addAction", vm)
                        }
                    }
                }
            }
        })

        // Özel düğmelerin simgesi
        guarded("pm_custom.icon") {
            val item = X.cls("$pkg.view.GlobalActionsContentItemView", cl)
            val resType = X.cls("$pkg.view.ResourceType", cl)
            val idIcon = X.getStatic(resType, "ID_ICON")
            X.all(item, "setViewAttrs", object : AHook() {
                override fun after(p: HP) {
                    runCatching {
                        val vm = X.get(p.self, "mViewModel") ?: return
                        if (!custom.containsKey(vm)) return
                        val f = X.get(p.self, "mResourceFactory")
                        val id = X.call(f, "get", idIcon) as Int
                        val res = when (custom[vm]) {
                            "restart_recovery" -> android.R.drawable.ic_menu_manage
                            "restart_download" -> android.R.drawable.stat_sys_download_done
                            "soft_reboot" -> android.R.drawable.ic_menu_rotate
                            else -> android.R.drawable.ic_popup_sync
                        }
                        (p.args[0] as View).findViewById<ImageView>(id)?.setImageResource(res)
                    }
                }
            })
        }
    }

    // ───────── Durum çubuğu ikon sırası ─────────
    private fun iconOrder(cl: ClassLoader, prefs: SharedPreferences) {
        val order = (prefs.getString("icon_order", "") ?: "").split(',').filter { it.isNotBlank() }
        if (order.isEmpty()) return
        val list = X.cls("com.android.systemui.statusbar.phone.ui.StatusBarIconList", cl)
        X.ctors(list, object : AHook() {
            override fun before(p: HP) {
                val i = p.args.indexOfFirst { it is Array<*> }
                if (i < 0) return
                @Suppress("UNCHECKED_CAST") val slots = p.args[i] as Array<String>
                val known = order.filter { it in slots }
                p.args[i] = (slots.filter { it !in known } + known).toTypedArray()
            }
        })
    }

}
