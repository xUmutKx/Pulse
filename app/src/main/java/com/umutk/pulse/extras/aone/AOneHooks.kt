package com.umutk.pulse.extras.aone

import android.content.Context
import android.content.SharedPreferences
import android.view.View
import com.umutk.pulse.extras.blackout.Hooks

/**
 * A's hooks for One UI 5 to 8, run by Pulse's own LSPosed module (XposedInit). Every one is off until its switch on A's LSPosed page is on;
 * with nothing switched on, no process is touched at all. Each hook is guarded by itself, so an update of One UI that breaks one leaves the others working.
 * The switches are in the preference file "aone_hooks", which must be readable from the hooked apps.
 */
object AOneHooks {
    private lateinit var prefs: SharedPreferences
    private fun on(k: String): Boolean = prefs.fresh().getBoolean(k, false)
    private fun int(k: String, d: Int): Int = prefs.fresh().getString(k, null)?.trim()?.toIntOrNull() ?: d

    /** Called for every package the module is loaded into. */
    fun run(pkg: String, loader: ClassLoader?, sp: SharedPreferences) {
        val cl = loader ?: return
        prefs = sp
        if (sp.fresh().all.isEmpty()) return
        when (pkg) {
            "android", "system" -> system(cl)
            "com.android.systemui" -> systemUi(cl)
            "com.android.settings" -> settings(cl)
            "com.samsung.android.da.daagent" -> if (on("app_dual_all")) guarded("app_dual_all") { dualApp(cl) }
            "com.samsung.android.themecenter" -> if (on("app_theme_trial")) guarded("app_theme_trial") {
                X.all(X.cls("com.samsung.android.thememanager.period.PeriodManager", cl), "setAlarm", NOTHING)
                X.one("com.samsung.android.thememanager.period.ThemeNotiUtils", cl, "setTrialExpiredPackage", String::class.java, NOTHING)
            }
            "com.samsung.android.app.notes" -> if (on("app_notes_all")) notes(cl)
            "com.samsung.android.messaging" -> messaging(cl)
            "com.sec.android.app.myfiles" -> if (on("app_myfiles_update")) guarded("app_myfiles_update") { myFiles() }
            "com.android.nfc" -> if (on("app_nfc_filter")) guarded("app_nfc_filter") { nfc(cl) }
            "com.sec.android.daemonapp" -> if (on("app_weather_cn")) guarded("app_weather_cn") { weather(cl) }
            "com.samsung.android.calendar" -> if (on("app_calendar_holiday")) guarded("app_calendar_holiday") { cscString(cl, { it == "CscFeature_Calendar_EnableLocalHolidayDisplay" }) { "CHINA" } }
            "com.samsung.android.mdecservice" -> if (on("app_mdec_cn")) guarded("app_mdec_cn") {
                X.one("com.samsung.android.mdeccommon.utils.SimUtils", cl, "isChinaSIMActive", Context::class.java, fixed(false))
            }
            "com.samsung.android.app.sketchbook" -> if (on("app_sketch_wm")) sketchbook(cl)
            "com.samsung.android.service.airviewdictionary" -> if (on("app_spen_google")) spenTranslate(cl)
            "com.sec.android.gallery3d" -> if (on("app_gallery_all")) gallery(cl)
            "com.sec.android.app.sbrowser" -> browser(cl)
            "com.samsung.android.app.watchmanager" -> watchManager(cl)
            "com.sec.android.app.launcher" -> launcher(cl)
            "com.samsung.android.dialer", "com.samsung.android.incallui", "com.samsung.android.app.telephonyui" -> {
                Hooks.log("AOne[load]: $pkg call_rec=${on("call_rec")}")
                if (on("call_rec")) guarded("call_rec") {
                    cscString(cl, { it == "CscFeature_VoiceCall_ConfigRecording" }) { if (on("call_rec_menu")) "RecordingAllowedByMenu" else "RecordingAllowed" }
                    Hooks.log("AOne[call_rec]: $pkg")
                }
                if (pkg == "com.samsung.android.dialer") {
                    if (on("call_cn_style")) guarded("call_cn_style") { X.one("com.samsung.android.dialtacts.util.CscFeatureUtil", cl, "isOpStyleCHNImpl", fixed(true)) }
                    guarded("dex") { DexHooks.apply(pkg) { on(it) } }
                }
            }
            "com.samsung.android.bixby.agent", "com.samsung.android.bixby.wakeup" -> {
                if (on("bixby_offline") && pkg.endsWith("agent")) guarded("bixby_offline") {
                    X.one("android.app.SharedPreferencesImpl", cl, "getString", String::class.java, String::class.java, object : AHook() {
                        override fun after(p: HP) {
                            if (p.args[0] != "pref_key_on_device_config_cache") return
                            val model = android.os.Build.MODEL.ifBlank { return }
                            val old = (p.result ?: p.args[1]) as? String ?: ""
                            if (model !in old.split(',')) p.result = if (old.isBlank()) model else "$old,$model"
                        }
                    })
                }
                guarded("dex") { DexHooks.apply(pkg) { on(it) } }
            }
            "com.samsung.android.video", "com.sec.android.app.samsungapps" -> guarded("dex") { DexHooks.apply(pkg) { on(it) } }
            "com.sec.android.app.camera", "com.samsung.android.shealthmonitor", "com.sec.android.app.shealth",
            "com.sec.android.mimage.photoretouching", "com.samsung.android.sm_cn" -> guarded("dex") { DexHooks.apply(pkg) { on(it) } }
        }
        if (on("rotation_all")) guarded("rotation_all") {
            X.one("com.android.internal.view.RotationPolicy", cl, "areAllRotationsAllowed",
                Context::class.java, fixed(true))
        }
    }

    // ───────── system_server ─────────
    private fun system(cl: ClassLoader) {
        if (on("no_72h_pin")) guarded("no_72h_pin") {
            X.all(X.cls("com.android.server.locksettings.LockSettingsStrongAuth", cl),
                "rescheduleStrongAuthTimeoutAlarm", NOTHING)
        }
        if (on("keep_open_max")) guarded("keep_open_max") {
            X.setStatic(X.cls("com.android.server.am.DynamicHiddenApp", cl),
                "MAX_NEVERKILLEDAPP_NUM", int("keep_open_num", 10))
        }
        if (on("no_wake_unplug")) guarded("no_wake_unplug") {
            X.all(X.cls("com.android.server.power.PowerManagerService", cl), "wakePowerGroupLocked",
                object : AHook() {
                    override fun before(p: HP) {
                        if (p.args.any { it == "android.server.power:PLUGGED:false" }) p.result = null
                    }
                })
        }
        if (on("fcm_unlimit")) guarded("fcm_unlimit") {
            X.ctors(X.cls("com.android.server.alarm.GmsAlarmManager", cl), object : AHook() {
                override fun after(p: HP) {
                    runCatching { X.set(p.self, "isChinaMode", false) }
                    runCatching { X.set(p.self, "isHongKongMode", false) }
                }
            })
        }
        if (on("flag_secure")) {
            guarded("flag_secure.window") {
                X.one("com.android.server.wm.WindowState", cl, "isSecureLocked", fixed(false))
            }
            guarded("flag_secure.oneui") {
                val c = X.cls("com.android.server.wm.WmScreenshotController", cl)
                X.all(c, "canBeScreenshotTarget", fixed(true))
                X.all(c, "isScreenshotAllowedByPolicy", fixed(true))
            }
        }
        if (on("app_jump_block") && android.os.Build.VERSION.SDK_INT >= 35) guarded("app_jump_block") {
            X.setStatic(X.cls("com.samsung.android.rune.CoreRune", cl), "SUPPORT_APP_JUMP_BLOCK", true)
        }
        if (on("notif_blockable")) guarded("notif_blockable") {
            val c = android.app.NotificationChannel::class.java
            X.ctors(c, object : AHook() {
                override fun after(p: HP) = unlockChannel(p.self)
            })
            X.all(c, "setBlockable", object : AHook() {
                override fun before(p: HP) { p.args[0] = true }
            })
            listOf("setImportanceLockedByOEM", "setImportanceLockedByCriticalDeviceFunction").forEach { m ->
                runCatching { X.all(c, m, object : AHook() { override fun before(p: HP) { p.args[0] = false } }) }
            }
        }
    }

    private fun unlockChannel(o: Any) {
        runCatching { X.set(o, "mBlockableSystem", true) }
        runCatching { X.set(o, "mImportanceLockedByOEM", false) }
        runCatching { X.set(o, "mImportanceLockedDefaultApp", false) }
    }

    // ───────── SystemUI ─────────
    private fun systemUi(cl: ClassLoader) {
        guarded("icon_over") { IconHooks.install(prefs) }
        systemUi2(cl)
        ExtraHooks.systemUi(cl, prefs)
        if (on("sui_no_emergency")) guarded("sui_no_emergency") {
            X.one("com.android.keyguard.EmergencyButtonController", cl, "updateEmergencyCallButton", object : AHook() {
                override fun before(p: HP) { (X.get(p.self, "mView") as? View)?.visibility = View.GONE; p.result = null }
            })
        }
        if (on("sui_no_shot_sound")) guarded("sui_no_shot_sound") {
            val c = runCatching { X.cls("com.android.systemui.screenshot.sep.ScreenshotCaptureSound", cl) }
                .getOrElse { X.cls("com.android.systemui.screenshot.ScreenshotCaptureSound", cl) }
            X.all(c, "play", NOTHING)
        }
        if (on("sui_expand_notif")) guarded("sui_expand_notif") {
            X.all(X.cls("com.android.systemui.statusbar.notification.row.ExpandableNotificationRow", cl),
                "isExpanded", fixed(true))
        }
        if (on("sui_hide_devctl") || on("sui_hide_smartview")) guarded("sui_qs_tiles") {
            X.one("com.android.systemui.qs.QSTileHost", cl, "createTile", String::class.java, object : AHook() {
                override fun before(p: HP) {
                    val spec = p.args[0] as? String ?: return
                    if ((spec == "DeviceControl" && on("sui_hide_devctl")) ||
                        (spec.contains("smartmirroring") && on("sui_hide_smartview"))) p.result = null
                }
            })
        }
        if (on("sui_hide_datausage")) guarded("sui_hide_datausage") {
            X.one("com.android.systemui.qs.bar.DataUsageBar", cl, "isAvailable", fixed(false))
        }
        if (on("sui_no_hbm_dialog")) guarded("sui_no_hbm_dialog") {
            X.one(android.provider.Settings.System::class.java, "getIntForUser", android.content.ContentResolver::class.java,
                String::class.java, Int::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!, object : AHook() {
                    override fun before(p: HP) { if (p.args[1] == "shown_max_brightness_dialog") p.result = 1 }
                })
        }
        if (on("sui_dt2s")) guarded("sui_dt2s") {
            var last = 0L
            X.one("com.android.systemui.statusbar.phone.PhoneStatusBarView", cl, "onTouchEvent", android.view.MotionEvent::class.java,
                object : AHook() {
                    override fun before(p: HP) {
                        val e = p.args[0] as android.view.MotionEvent
                        if (e.action != android.view.MotionEvent.ACTION_DOWN) return
                        val now = System.nanoTime()
                        if (now - last in 40_000_000L..300_000_000L) {
                            last = 0L
                            val pm = (p.self as View).context.getSystemService(Context.POWER_SERVICE)
                            X.call(pm, "goToSleep", android.os.SystemClock.uptimeMillis())
                            p.result = true
                        } else last = now
                    }
                })
        }
        if (on("sui_hide_lock_sb")) guarded("sui_hide_lock_sb") {
            X.one("com.android.systemui.statusbar.phone.KeyguardStatusBarView", cl, "setVisibility", Int::class.javaPrimitiveType!!,
                object : AHook() { override fun before(p: HP) { p.args[0] = View.GONE } })
        }
        if (on("sui_carrier")) guarded("sui_carrier") {
            val info = X.cls("com.android.keyguard.CarrierTextManager\$CarrierTextCallbackInfo", cl)
            X.one("com.android.keyguard.CarrierTextManager", cl, "postToCallback", info, object : AHook() {
                override fun before(p: HP) {
                    prefs.fresh(); val name = prefs.getString("carrier_name", "") ?: ""
                    val o = p.args[0] ?: return
                    runCatching { X.set(o, "carrierText", name) }
                    runCatching { X.set(o, "carrierTextShort", name) }
                }
            })
        }
        if (on("sui_aod_no_sb") && android.os.Build.VERSION.SDK_INT >= 35) guarded("sui_aod_no_sb") {
            X.one("com.android.systemui.battery.BatteryMeterViewController", cl, "onViewAttached", object : AHook() {
                override fun after(p: HP) {
                    val v = X.get(p.self, "mView") as? View ?: return
                    if (v.tag == "PluginFaceWidgetManager") ((v.parent?.parent) as? View)?.visibility = View.GONE
                }
            })
        }
        if (on("sui_aod_bright")) guarded("sui_aod_bright") {
            X.one("com.android.systemui.doze.AODScreenBrightness", cl, "updateDozeBrightness",
                Int::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!, Int::class.javaPrimitiveType!!, object : AHook() {
                    override fun before(p: HP) {
                        val ctx = currentApp() ?: return
                        val cur = android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS, -1)
                        if (cur < 0) return
                        val min = runCatching { X.getInt(p.self, "brightnessMin") }.getOrDefault(1)
                        val max = runCatching { X.getInt(p.self, "brightnessMax") }.getOrDefault(255)
                        p.args[2] = cur.coerceIn(min, max)
                    }
                })
        }
        if (on("sui_flashlight_low")) guarded("sui_flashlight_low") {
            val tile = X.cls("com.android.systemui.qs.tiles.FlashlightTile", cl)
            val recv = tile.getDeclaredField("mReceiver").type
            X.one(recv, "onReceive", Context::class.java, android.content.Intent::class.java, object : AHook() {
                override fun before(p: HP) {
                    val i = p.args[1] as android.content.Intent
                    if (i.action == android.content.Intent.ACTION_BATTERY_CHANGED && i.getIntExtra("level", 0) in 1..5)
                        p.args[1] = android.content.Intent(i).putExtra("level", 6)
                }
            })
        }
    }

    // ───────── Ayarlar ─────────
    private fun settings(cl: ClassLoader) {
        guarded("icon_over") { IconHooks.install(prefs) }
        if (on("set_peak_refresh")) guarded("set_peak_refresh") {
            X.one("com.android.settings.development.ForcePeakRefreshRatePreferenceController", cl, "isAvailable",
                fixed(true))
        }
        if (on("set_any_font")) guarded("set_any_font") {
            X.one("com.samsung.android.settings.display.SecDisplayUtils", cl, "isInvalidFont",
                Context::class.java, String::class.java, fixed(false))
        }
        if (on("set_battery_info")) guarded("set_battery_info") {
            X.one("com.samsung.android.settings.deviceinfo.batteryinfo.BatteryRegulatoryPreferenceController", cl,
                "getAvailabilityStatus", fixed(0))
        }
        if (on("set_outdoor")) {
            guarded("set_outdoor.ctl") {
                X.one("com.samsung.android.settings.display.controller.SecOutDoorModePreferenceController", cl,
                    "isAvailable", fixed(true))
            }
            guarded("set_outdoor.rune") {
                X.one("com.samsung.android.settings.Rune", cl, "supportOutdoorMode", Context::class.java,
                    fixed(true))
            }
        }
        if (on("set_wifi_speed")) guarded("set_wifi_speed") {
            val vh = X.cls("androidx.recyclerview.widget.RecyclerView\$ViewHolder", cl)
            X.one("com.samsung.android.settings.wifi.ConnectedListAdapter", cl, "onBindViewHolder", vh, Int::class.javaPrimitiveType!!,
                object : AHook() {
                    override fun after(p: HP) {
                        runCatching {
                            val entries = X.get(p.self, "mWifiEntries") as List<*>
                            val wi = X.get(entries[p.args[1] as Int], "mWifiInfo") as android.net.wifi.WifiInfo
                            (X.get(p.args[0], "mSummary") as android.widget.TextView).append("  ↑${wi.txLinkSpeedMbps} ↓${wi.rxLinkSpeedMbps} Mbps")
                        }
                    }
                })
        }
        if (on("set_official")) guarded("set_official") {
            val c = X.cls("com.samsung.android.settings.deviceinfo.SecDeviceInfoUtils", cl)
            X.all(c, "isPhoneStatusUnlocked", fixed(false))
            X.all(c, "checkRootingCondition", fixed(false))
        }
    }

    // ───────── SystemUI 2: durum çubuğu, saat, pil, AOD, QS ─────────
    private fun systemUi2(cl: ClassLoader) {
        val sui = "com.android.systemui"
        fun cls(n: String) = X.cls(n, cl)
        fun fstr(k: String, d: String): String { prefs.fresh(); return prefs.getString(k, d) ?: d }

        if (on("sui_sb_top")) guarded("sui_sb_top") {
            X.all(cls("$sui.statusbar.phone.IndicatorBasicGardener"), "updateGarden", object : AHook() {
                override fun after(p: HP) {
                    val v = p.self.let { X.get(it, "gardenName") }
                    val res = currentApp()?.resources ?: return
                    if (res.configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT && v == "PhoneStatusBarViewController")
                        (X.call(p.self, "getCameraTopMarginContainerMarginLayoutParams") as? android.view.ViewGroup.MarginLayoutParams)?.topMargin = 0
                }
            })
        }
        if (on("sui_sb_pad")) guarded("sui_sb_pad") {
            for (n in listOf("IndicatorGardenAlgorithmCenterCutout", "IndicatorGardenAlgorithmNoCutout", "IndicatorGardenAlgorithmSidelingCenterCutout")) runCatching {
                val c = cls("$sui.statusbar.phone.$n")
                for ((m, k) in listOf("calculateLeftPadding" to "sb_pad_l", "calculateRightPadding" to "sb_pad_r")) runCatching {
                    X.all(c, m, object : AHook() {
                        override fun before(p: HP) {
                            val dp = int(k, 10)
                            val density = runCatching { X.get(X.get(p.self, "inputProperties"), "density") as Float }.getOrDefault(1f)
                            p.result = Math.round(dp * density)
                        }
                    })
                }
            }
        }
        if (on("sui_batt_scale")) guarded("sui_batt_scale") {
            val c = cls("$sui.battery.BatteryMeterView")
            X.all(c, "scaleBatteryMeterViewsLegacy", object : AHook() {
                override fun after(p: HP) = runCatching {
                    val iv = X.get(p.self, "mBatteryIconView") as android.widget.ImageView
                    iv.scaleType = android.widget.ImageView.ScaleType.FIT_XY
                    val lp = iv.layoutParams
                    lp.width = (lp.width * int("batt_sx", 100) / 100f).toInt(); lp.height = (lp.height * int("batt_sy", 100) / 100f).toInt()
                    iv.layoutParams = lp
                }.let { }
            })
        }
        if (on("sui_batt_nosign")) guarded("sui_batt_nosign") {
            // there is no app object yet while the package loads: the text is known by its resource name at the first call
            val hit = android.util.SparseBooleanArray()
            X.all(android.content.res.Resources::class.java, "getString", object : AHook() {
                override fun after(p: HP) {
                    val id = p.args[0] as? Int ?: return
                    val match = synchronized(hit) {
                        if (hit.indexOfKey(id) < 0) hit.put(id, runCatching { (p.self as android.content.res.Resources).getResourceEntryName(id).contains("battery_meter_format") }.getOrDefault(false))
                        hit.get(id)
                    }
                    if (match) p.result = ((p.args.getOrNull(1) as? Array<*>)?.firstOrNull())?.toString() ?: "%d"
                }
            })
        }
        if (on("sui_clock_sec")) guarded("sui_clock_sec") {
            runCatching {
                X.all(cls("$sui.statusbar.policy.QSClockQuickStarHelper"), "updateSecondsClockHandler", object : AHook() {
                    override fun after(p: HP) = runCatching {
                        if (X.get(p.self, "mSecondsHandler") == null) {
                            val h = android.os.Handler(android.os.Looper.myLooper()!!)
                            X.set(p.self, "mSecondsHandler", h)
                            h.post(X.get(p.self, "mSecondTick") as Runnable)
                        }
                    }.let { }
                })
            }
            runCatching {
                X.ctors(cls("$sui.statusbar.policy.QSClockBellTower"), object : AHook() {
                    override fun after(p: HP) = runCatching {
                        val h = X.get(p.self, "mHandler") as android.os.Handler
                        val u = X.get(p.self, "mUpdateNotifyNewClockTime") as Runnable
                        h.post(object : Runnable { override fun run() { u.run(); h.postAtTime(this, android.os.SystemClock.uptimeMillis() + 1000 - System.currentTimeMillis() % 1000) } })
                    }.let { }
                })
            }
            runCatching {
                X.all(cls("$sui.statusbar.policy.QSClockIndicatorViewController"), "onViewAttached", object : AHook() {
                    override fun after(p: HP) { (X.get(p.self, "view") as? android.widget.TextView)?.fontFeatureSettings = "tnum" }
                })
            }
        }
        if (on("sui_clock_scale")) guarded("sui_clock_scale") {
            X.all(cls("$sui.statusbar.policy.QSClockIndicatorViewController"), "onDensityOrFontScaleChanged", object : AHook() {
                override fun after(p: HP) = runCatching {
                    val v = X.get(p.self, "view") as android.widget.TextView
                    val sc = int("clock_scale", 100) / 100f
                    v.post { v.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, v.textSize * sc) }
                }.let { }
            })
        }
        if (on("sui_clock_fmt")) guarded("sui_clock_fmt") {
            X.all(cls("$sui.statusbar.policy.QSClockIndicatorView"), "notifyTimeChanged", object : AHook() {
                override fun before(p: HP) {
                    val t = runCatching { java.text.SimpleDateFormat(fstr("clock_fmt", "HH:mm"), java.util.Locale.getDefault()).format(java.util.Date()) }.getOrDefault("--")
                    (p.self as android.widget.TextView).apply { text = t; contentDescription = t }
                    p.result = null
                }
            })
        }
        if (on("sui_hide_secfolder")) guarded("sui_hide_secfolder") {
            X.all(cls("$sui.statusbar.phone.ui.StatusBarIconControllerImpl"), "setIcon", object : AHook() {
                override fun before(p: HP) { if (p.args.firstOrNull() == "secure_folder") p.result = null }
            })
        }
        if (on("sui_bt_icon")) guarded("sui_bt_icon") {
            X.all(cls("$sui.statusbar.phone.ui.StatusBarIconControllerImpl"), "hideBySimplification", object : AHook() {
                override fun before(p: HP) { val s = p.args.getOrNull(1); if (s == "bluetooth" || s == "bluetooth_connected") p.result = false }
            })
        }
        if (on("sui_batt_nobolt")) guarded("sui_batt_nobolt") { hideBatteryMarks(cl) }
        if (on("sui_batt_text")) guarded("sui_batt_text") {
            val c = cls("$sui.battery.BatteryMeterView")
            val vid = View.generateViewId()
            val noSign = on("sui_batt_text_nosign")
            X.all(c, "scaleBatteryMeterViewsLegacy", object : AHook() {
                override fun after(p: HP) = runCatching {
                    val g = p.self as android.view.ViewGroup
                    var t = g.findViewById<android.widget.TextView>(vid)
                    if (t == null) { t = android.widget.TextView(g.context).apply { id = vid; gravity = android.view.Gravity.CENTER }; g.addView(t) }
                    val lvl = X.getInt(g, "mLevel")
                    val chg = runCatching { X.call(g, "isCharging") as Boolean }.getOrDefault(false)
                    t!!.text = (if (noSign) "$lvl" else "$lvl%") + (if (chg && !on("sui_batt_nobolt")) "\u26A1\uFE0E" else "")
                    t.setTextColor(X.getInt(g, "mTextColor"))
                }.let { }
            })
            X.all(c, "updateColors", object : AHook() {
                override fun after(p: HP) = runCatching {
                    (p.self as android.view.ViewGroup).findViewById<android.widget.TextView>(vid)?.setTextColor(X.getInt(p.self, "mTextColor"))
                }.let { }
            })
        }
        if (on("sui_notif_max")) guarded("sui_notif_max") {
            val c = cls("$sui.statusbar.phone.NotificationIconContainer")
            val over = X.all(c, "shouldForceOverflow", object : AHook() {
                // sınır her imzada son Int parametresi
                override fun before(p: HP) { val i = p.args.lastIndex; if (p.args[i] is Int) p.args[i] = int("notif_max", 20) }
            })
            X.all(c, "initResources", object : AHook() {
                override fun after(p: HP) { runCatching { X.set(p.self, "mMaxStaticIcons", Int.MAX_VALUE) } }
            })
            // One UI's own limit of 3 icons: every Max…Icons field is written right before it counts
            val maxFields = c.declaredFields.filter { it.type == Int::class.javaPrimitiveType && Regex("max\\w*icons", RegexOption.IGNORE_CASE).containsMatchIn(it.name) }
            maxFields.forEach { it.isAccessible = true }
            for (n in listOf("calculateIconXTranslations", "onMeasure")) X.all(c, n, object : AHook() {
                override fun before(p: HP) { val v = int("notif_max", 20); maxFields.forEach { runCatching { it.setInt(p.self, v) } } }
            })
            // yeni One UI: simge sayısı konteynerden önce view model'de de kısılıyor
            val vm = runCatching {
                X.ctors(cls("$sui.statusbar.notification.icon.ui.viewmodel.NotificationIconContainerStatusBarViewModel"),
                    object : AHook() {
                        override fun after(p: HP) { runCatching { X.set(p.self, "maxIcons", Int.MAX_VALUE) } }
                    })
            }.getOrDefault(0)
            Hooks.log("AOne-hook sui_notif_max=${int("notif_max", 20)} overflow=$over viewmodel=$vm")
        }
        if (on("sui_notif_color")) guarded("sui_notif_color") {
            whenApp("sui_notif_color") { app ->
            val cid = app.resources.getIdentifier("notificationIcons", "id", sui)
            val sid = app.resources.getIdentifier("status_bar_icon_size", "dimen", sui)
            if (cid != 0 && sid != 0) X.all(cls("$sui.statusbar.StatusBarIconView"), "getIcon", object : AHook() {
                override fun before(p: HP) = runCatching {
                    val v = p.self as android.widget.ImageView
                    if ((v.parent as? View)?.id != cid) return@runCatching
                    val n = X.get(v, "mNotification") as android.service.notification.StatusBarNotification
                    val ctx = X.call(n, "getPackageContext", v.context) as Context
                    val ai = ctx.applicationInfo
                    if (ai.packageName != n.packageName || ai.icon == 0) return@runCatching
                    val d = ctx.packageManager.getDrawable(ai.packageName, ai.icon, ai) ?: return@runCatching
                    val sz = v.resources.getDimensionPixelSize(sid)
                    p.result = object : android.graphics.drawable.DrawableWrapper(d) {
                        override fun getIntrinsicWidth() = sz
                        override fun getIntrinsicHeight() = sz
                        override fun setColorFilter(f: android.graphics.ColorFilter?) {}
                        override fun setTintList(t: android.content.res.ColorStateList?) {}
                        override fun setTintBlendMode(b: android.graphics.BlendMode?) {}
                    }
                }.let { }
            })
            }
        }
        if (on("sui_qs_5g")) guarded("sui_qs_5g") {
            X.all(cls("com.samsung.android.feature.SemCscFeature"), "getString", object : AHook() {
                override fun after(p: HP) {
                    if (p.args.firstOrNull() == "CscFeature_SystemUI_ConfigDefQuickSettingItem") {
                        val q = p.result as? String ?: ""; if (!q.contains("TurnOn5g")) p.result = "$q,TurnOn5g"
                    }
                }
            })
            X.one("$sui.qs.QSTileHost", cl, "isAvailableCustomTile", String::class.java, object : AHook() {
                override fun before(p: HP) { if (p.args[0] == "TurnOn5g") p.result = true }
            })
        }
        if (on("sui_qs_chunk")) guarded("sui_qs_chunk") {
            val c = cls("$sui.qs.bar.TileChunkLayoutBar")
            X.all(c, "setContainerHeight", object : AHook() {
                override fun before(p: HP) { runCatching { p.args[0] = X.getInt(p.self, "mContainerExpandedHeight") } }
            })
            X.all(c, "inflateViews", object : AHook() {
                override fun after(p: HP) { (X.get(p.self, "mScrollIndicatorClickContainer") as? View)?.visibility = View.GONE }
            })
        }
        if (on("sui_qs_eraser")) guarded("sui_qs_eraser") {
            val c = cls("$sui.samsung.quicksetting.ui.banner.TopBannerViewModel\$1\$2")
            X.all(c, "invokeSuspend", object : AHook() {
                override fun before(p: HP) = runCatching {
                    val l = X.get(p.self, "L\$0") as? List<*> ?: return@runCatching
                    val f = l.filterNot { it != null && it.javaClass.name == "$sui.samsung.quicksetting.ui.banner.AudioEraser" }
                    if (f.size != l.size) X.set(p.self, "L\$0", f)
                }.let { }
            })
        }
        if (on("sui_aod_wall")) guarded("sui_aod_wall") {
            val hidden = HashMap<View, Float>()
            val scrim = cls("$sui.scrim.ScrimView"); val reveal = cls("$sui.statusbar.LightRevealScrim")
            X.all(cls("$sui.doze.PluginAODManager"), "setIsDozing", object : AHook() {
                override fun before(p: HP) { hidden.forEach { (v, a) -> v.transitionAlpha = a }; hidden.clear() }
                override fun after(p: HP) = runCatching {
                    if (p.args[0] == true) {
                        val host = X.call(X.get(p.self, "mDozeServiceHostLazy"), "get")
                        val panel = X.call(host, "getNotificationPanelView") as android.view.ViewGroup
                        for (i in 0 until panel.childCount) { val ch = panel.getChildAt(i); if (!scrim.isInstance(ch) && !reveal.isInstance(ch)) { hidden[ch] = ch.transitionAlpha; ch.transitionAlpha = 0f } }
                    }
                }.let { }
            })
        }
        if (on("sui_aod_charge")) guarded("sui_aod_charge") {
            val done = HashSet<Class<*>>()
            X.all(cls("$sui.doze.PluginAODManager"), "setAODPlugin", object : AHook() {
                override fun before(p: HP) = runCatching {
                    val vc = p.args[0]?.javaClass?.classLoader?.loadClass("com.samsung.android.uniform.widget.charginginfo.ChargingInfoView") ?: return@runCatching
                    if (done.add(vc)) X.all(vc, "onFinishInflate", object : AHook() {
                        override fun after(q: HP) { (q.self as View).visibility = View.GONE }
                    })
                }.let { }
            })
        }
        if (on("sui_aod_lunar")) guarded("sui_aod_lunar") {
            cscString(cl, { it == "CscFeature_Calendar_EnableLocalHolidayDisplay" }) { "CHINA" }
        }
        if (on("sui_netspeed")) guarded("sui_netspeed") {
            runCatching { X.setStatic(cls("$sui.BasicRune"), "STATUS_REAL_TIME_NETWORK_SPEED", true) }
            runCatching { X.all(cls("$sui.util.SettingsHelper"), "isShowNetworkSpeedInStatusBar", fixed(true)) }
            runCatching {
                X.all(cls("$sui.statusbar.policy.NetspeedViewController\$SettingObserver"), "updateSettingValues", object : AHook() {
                    override fun after(p: HP) { runCatching { X.set(p.self, "mIsOnSecSettings", true) } }
                })
            }
        }
        if (on("sui_ongoing_media")) guarded("sui_ongoing_media") {
            val pk = fstr("ongoing_pkgs", "").split(',', ' ', '\n').filter { it.isNotBlank() }.toSet()
            if (pk.isNotEmpty()) X.all(cls("$sui.statusbar.phone.ongoingactivity.OngoingActivityController\$mediaPanelVisibilityListener\$1"), "onMediaVisibilityChanged", object : AHook() {
                override fun before(p: HP) = runCatching {
                    if (p.args[0] != true) return@runCatching
                    val ctl = X.get(p.self, "this\$0")
                    val host = X.get(ctl, "mediaHost")
                    val data = runCatching {
                        val repo = X.get(host, "mSecMediaDataRepository")
                        (X.call(repo, "getMediaData") as Map<*, *>).values.firstOrNull { it != null && X.get(it, "packageName") in pk }
                    }.getOrElse { X.get(X.get(host, "mCurrentMediaData"), "data") }
                    val name = data?.let { X.get(it, "packageName") as? String }
                    if (name in pk) {
                        (X.get(ctl, "mContext") as Context).getSystemService(android.app.NotificationManager::class.java).cancel(12030705)
                        p.args[0] = false
                    }
                }.let { }
            })
        }
    }

    // ───────── Uygulama hook'ları (OneUIX hedef sınıf adlarından, kendi kodumuz) ─────────
    private fun messaging(cl: ClassLoader) {
        val feature = "com.samsung.android.messaging.common.configuration.Feature"
        val rcs = "com.samsung.android.messaging.common.configuration.rcs.RcsFeatures"
        fun yes(cls: String, names: Set<String>) = runCatching {
            X.cls(cls, cl).declaredMethods.filter {
                it.name in names && it.returnType == Boolean::class.javaPrimitiveType &&
                    (it.parameterCount == 0 || (it.parameterCount == 1 && it.parameterTypes[0] == Int::class.javaPrimitiveType))
            }.forEach { X.method(it, fixed(true)) }
        }
        if (on("app_msg_rcs")) guarded("app_msg_rcs") {
            yes(feature, setOf("isRcsSupported", "getRcsCscEnabled"))
            yes(rcs, setOf("getRcsEnabled", "isDualRcsSupported"))
            runCatching {
                val d = X.cls("$rcs\$RcsEnableData", cl)
                X.all(d, "isValid", object : AHook() {
                    override fun after(p: HP) {
                        if (p.result != true && !(X.get(p.self, "mRcsProfile") as? String).isNullOrBlank()) p.result = true
                    }
                })
            }
        }
        if (on("app_msg_spam")) guarded("app_msg_spam") {
            val c = X.cls(feature, cl)
            listOf("isSupportBlockNumber", "isSupportBlockPhrase", "isBlockNumberSettingEnable", "isSupportPhishingReport", "enableAlwaysSendSpamReport",
                "getEnableBotSpamReport", "getEnableSpamReport4Kor", "isSupportMaliciousMessageDetection", "isSupportMaliciousMessageDetectionAndSpamBlocker",
                "isSupportBlockSpamByAi", "isSupportMcsAiSpamMessage", "isSupportMcsSpamOrMaliciousMessage", "isSupportSuggestAiSpamFilter",
                "isSupportSuggestMaliciousSpamFilter", "isSupportMcs").forEach { n ->
                c.declaredMethods.filter { it.name == n }.forEach { runCatching { X.method(it, fixed(true)) } }
            }
        }
    }

    private fun myFiles() {
        val c = Class.forName("android.app.SharedPreferencesImpl")
        // read when it is first asked for: the app object does not exist yet while the hook is installed
        val ver by lazy { runCatching { currentApp()!!.let { a -> versionOf(a).toInt() } }.getOrDefault(0) }
        X.one(c, "getInt", String::class.java, Int::class.javaPrimitiveType!!, object : AHook() {
            override fun before(p: HP) { if (p.args[0] == "myfiles_latest_version" && ver != 0) p.result = ver }
        })
        X.one(c, "getBoolean", String::class.java, Boolean::class.javaPrimitiveType!!, object : AHook() {
            override fun before(p: HP) { if (p.args[0] == "avail_app_update") p.result = false }
        })
    }

    /** NFC: kart UID listesine göre okumayı yok say (1 = listedekileri engelle, 2 = sadece listedekilere izin ver). */
    private fun nfc(cl: ClassLoader) {
        val h = X.cls("com.android.nfc.NfcService\$NfcServiceHandler", cl)
        val ep = X.cls("com.android.nfc.DeviceHost\$TagEndpoint", cl)
        val rm = X.cls("com.android.nfc.NfcService\$ReaderModeParams", cl)
        X.one(h, "dispatchTagEndpoint", ep, rm, object : AHook() {
            override fun before(p: HP) {
                if (p.args[1] != null) return
                val uid = (X.call(p.args[0], "getUid") as? ByteArray)?.joinToString("") { "%02X".format(it) } ?: return
                prefs.fresh()
                val list = (prefs.getString("nfc_cards", "") ?: "").uppercase().split(',', ' ', '\n').filter { it.isNotBlank() }
                val mode = int("nfc_mode", 1)
                val listed = uid in list
                if ((mode == 1 && listed) || (mode == 2 && !listed)) p.result = null
            }
        })
    }

    private fun weather(cl: ClassLoader) {
        val c = X.cls("com.samsung.android.weather.domain.WeatherRegion", cl)
        val h = object : AHook() { override fun before(p: HP) { p.args[0] = "CN" } }
        listOf("getActiveCp", "isChina", "isGlobal", "isJapan", "isKorea").forEach { n -> X.all(c, n, h) }
        runCatching {
            X.all(X.cls("com.samsung.android.weather.domain.entity.forecast.ForecastProvider", cl), "dispatchByCountryCode", h)
        }
    }

    /** Pil çizilirken şarj / güç tasarrufu bayraklarını geçici olarak kapatır; çizimden sonra geri koyar. */
    private fun hideBatteryMarks(cl: ClassLoader) {
        val c = runCatching { X.cls("com.android.systemui.battery.SamsungBatteryMeterDrawable", cl) }
            .getOrElse { X.cls("com.android.settingslib.graph.ThemedBatteryDrawable", cl) }
        val mark = Regex("charging|powersav|directpower", RegexOption.IGNORE_CASE)
        fun flags(o: Any) = o.javaClass.declaredFields
            .filter { it.type == Boolean::class.javaPrimitiveType && !java.lang.reflect.Modifier.isStatic(it.modifiers) && mark.containsMatchIn(it.name) }
            .onEach { it.isAccessible = true }.filter { it.getBoolean(o) }.map { it to o }
        val marks = ThreadLocal<List<Pair<java.lang.reflect.Field, Any>>>()
        X.all(c, "draw", object : AHook() {
            override fun before(p: HP) {
                runCatching {
                    val d = p.self
                    val state = listOf("batteryState", "mBatteryState").firstNotNullOfOrNull { n -> runCatching { X.get(d, n) }.getOrNull() }
                    val on = flags(d) + (state?.let { flags(it) } ?: emptyList())
                    on.forEach { (f, o) -> f.setBoolean(o, false) }
                    marks.set(on)
                }
            }
            override fun after(p: HP) {
                marks.get()?.forEach { (f, o) -> runCatching { f.setBoolean(o, true) } }
                marks.remove()
            }
        })
    }

    /** SemCscFeature.getString(key[, def]) sonucunu koşula göre değiştirir. */
    private fun cscString(cl: ClassLoader, match: (String) -> Boolean, value: () -> String) {
        val c = X.cls("com.samsung.android.feature.SemCscFeature", cl)
        val h = object : AHook() {
            override fun after(p: HP) { val k = p.args[0] as? String ?: return; if (match(k)) p.result = value() }
        }
        X.all(c, "getString", h)
    }

    private fun sketchbook(cl: ClassLoader) {
        guarded("app_sketch_wm.combine") {
            X.all(X.cls("com.samsung.android.app.sketchbook.common.utils.watermark.WatermarkUtils", cl), "combineWatermark",
                object : AHook() { override fun before(p: HP) { p.result = p.args[1] } })
        }
        guarded("app_sketch_wm.overlay") {
            X.all(X.cls("com.samsung.android.app.sketchbook.common.utils.watermark.WatermarkOverlayUtils", cl), "setupWatermarkOverlay", NOTHING)
        }
    }

    private fun spenTranslate(cl: ClassLoader) {
        guarded("app_spen_google.validation") {
            val v = X.cls("com.samsung.sdk.clickstreamanalytics.internal.policy.Validation", cl)
            X.all(v, "isChinaModel", fixed(false))
            X.all(v, "getCountryCode", fixed("CN"))
        }
        guarded("app_spen_google.csc") {
            cscString(cl, { it.contains("translate", true) || it.contains("SPen_ConfigDefTranslatorSolution", true) || it == "DefaultCscFeature_Spen_Translation" || it == "CscFeature_Spen_Translation" }) { "GOOGLE" }
        }
    }

    private fun gallery(cl: ClassLoader) {
        guarded("app_gallery_all.features") {
            val f = X.cls("com.samsung.android.gallery.support.utils.Features", cl)
            listOf("SUPPORT_AUTO_CREATE_STORY", "SUPPORT_CMH_PROVIDER_PERMISSION", "SUPPORT_TRASH", "SUPPORT_HEIF_CONVERSION", "SUPPORT_HDR10PLUS_CONVERSION", "SUPPORT_AUDIO_ERASER").forEach { n ->
                runCatching {
                    val inst = X.getStatic(f, n)!!
                    inst.javaClass.declaredMethods.filter { it.name == "getEnabling" }.forEach { X.method(it, fixed(true)) }
                }
            }
        }
        guarded("app_gallery_all.trash") {
            val sp = X.cls("com.samsung.android.gallery.module.settings.SettingPreference", cl)
            val t = X.getStatic(sp, "Trash")!!
            t.javaClass.declaredMethods.filter { it.name == "support" && it.parameterTypes.contentEquals(arrayOf(Context::class.java)) }
                .forEach { X.method(it, fixed(true)) }
        }
        if (on("app_gallery_nostudio")) guarded("app_gallery_nostudio") {
            X.all(X.cls("com.samsung.android.gallery.app.ui.list.viewer.BottomMenuItem\$Studio", cl), "support", fixed(false))
        }
    }

    private fun browser(cl: ClassLoader) {
        val pkg = "com.sec.android.app.sbrowser"
        if (on("app_br_speed")) guarded("app_br_speed") {
            X.one("$pkg.common.device.setting_preference.SettingPreference", cl, "getPlaybackRateViewVisibility", fixed(true))
            X.one("$pkg.media.common.MediaFeatureGlobalConfigUtils\$Companion", cl, "isPlaybackSpeedEnabled", Context::class.java, fixed(true))
            val v = X.cls("$pkg.media.player.fullscreen.view.MPFullScreenPlaybackRateView", cl)
            val rates = doubleArrayOf(0.25, 0.5, 0.75, 1.0, 1.25, 1.5, 1.75, 2.0, 3.0, 4.0)
            X.one(v, "init", android.widget.LinearLayout::class.java, object : AHook() {
                override fun after(p: HP) {
                    runCatching {
                        X.setStatic(v, "sPlaybackRates", rates)
                        val g = X.get(p.self, "mPlaybackSpeedRadioGroup") as android.widget.RadioGroup
                        val t = g.getChildAt(0) as android.widget.RadioButton
                        listOf("3.0", "4.0").forEach { txt ->
                            g.addView(android.widget.RadioButton(t.context).apply {
                                id = View.generateViewId(); text = txt; textSize = 12f; setTextColor(t.currentTextColor)
                                buttonDrawable = t.buttonDrawable; textAlignment = View.TEXT_ALIGNMENT_CENTER; typeface = t.typeface; setPadding(0, 0, 0, 0)
                                layoutParams = android.widget.RadioGroup.LayoutParams(t.layoutParams).apply { weight = 1f; setMargins(0, 0, 0, 0) }
                            })
                        }
                        val rv = X.get(p.self, "mPlaybackRateView") as View
                        rv.layoutParams = rv.layoutParams.apply { width = (380 * rv.resources.displayMetrics.density).toInt() }
                    }
                }
            })
        }
        if (on("app_br_country")) guarded("app_br_country") {
            val code = (prefs.getString("br_country", "US") ?: "US").uppercase().ifBlank { "US" }
            runCatching { X.one("$pkg.common.application.AppInfo", cl, "isCnApk", fixed(code == "CN")) }
            X.one("$pkg.common.device.CountryUtil", cl, "getCountryIsoCode", fixed(code))
            X.one("$pkg.common.device.SystemProperties", cl, "getCountryCodeintoLocaleForGED", fixed(code))
            X.one("$pkg.common.device.SystemProperties", cl, "getCscCountryIsoCode", fixed(code))
        }
        if (on("app_br_customtab")) guarded("app_br_customtab") {
            X.one("$pkg.customtabs.CustomTabActivity", cl, "onCreate", android.os.Bundle::class.java, object : AHook() {
                override fun before(p: HP) {
                    val a = p.self as android.app.Activity
                    val orig = a.intent ?: return
                    val sch = orig.data?.scheme?.lowercase()
                    if (sch != "http" && sch != "https") return
                    val clean = android.content.Intent(orig).apply {
                        component = null; `package` = pkg; addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        extras?.keySet()?.filter { it.startsWith("androidx.browser.customtabs.extra.") || it.startsWith("android.support.customtabs.extra.") || it.startsWith("org.chromium.chrome.browser.customtabs.") }?.forEach { removeExtra(it) }
                        putExtra("com.android.browser.application_id", pkg); putExtra("create_new_tab", true)
                    }
                    a.startActivity(clean); a.finish(); orig.data = null
                }
            })
        }
    }

    private fun watchManager(cl: ClassLoader) {
        val mode = int("watch_mode", 0)
        val a = "com.samsung.android.app"
        if (on("app_watch_region")) {
            guarded("watch.region") { X.all(X.cls("$a.twatchmanager.connectionmanager.util.BluetoothUuidUtil", cl), "checkDeviceRegion", fixed(false)) }
            guarded("watch.csc") { X.all(X.cls("$a.global.utils.PlatformUtils", cl), "isSamsungChinaModel", fixed(false)) }
            guarded("watch.getcsc") { X.all(X.cls("$a.twatchmanager.util.PlatformNetworkUtils", cl), "getCSC", fixed("TGY")) }
            guarded("watch.problem") {
                X.all(X.cls("$a.watchmanager.setupwizard.pairing.PairingProblemChecker", cl), "problemCheckAfterPairing", object : AHook() {
                    override fun after(p: HP) {
                        if (p.result?.toString() == "WEAR_OS_NOT_SUPPORTED_PHONE") p.result = X.getStatic(p.result!!.javaClass, "NO_PROBLEM")
                    }
                })
            }
        }
        if (mode != 0) guarded("watch.edition") {
            X.all(X.cls("$a.global.utils.GoogleRequirementUtils", cl), "isChinaEdition", fixed(mode == 1))
        }
        if (mode == 1 && on("app_watch_gms")) guarded("watch.gms") {
            X.all(X.cls("$a.watchmanager.setupwizard.downloadinstall.HMConnectFragment", cl), "makePackageListToDownload", object : AHook() {
                override fun after(p: HP) {
                    @Suppress("UNCHECKED_CAST") val s = (p.result as? Set<String>)?.toMutableSet() ?: return
                    s.add("com.google.android.wearable.app.cn"); p.result = s
                }
            })
        }
    }

    private fun launcher(cl: ClassLoader) {
        val h = "com.honeyspace.ui"
        guarded("icon_over") { IconHooks.install(prefs) }
        if (on("lau_badge")) guarded("lau_badge") {
            runCatching {
                X.all(X.cls("$h.common.iconview.AppShortcutBadgeCreator", cl), "create", fixed(null))
            }
            runCatching {
                X.all(X.cls("$h.common.iconview.DeepShortcutIconSupplier", cl), "drawSmallIcon", NOTHING)
            }
        }
        if (on("lau_closeall")) guarded("lau_closeall") {
            X.ctors(X.cls("$h.honeypots.tasklist.presentation.CloseAllButton", cl), object : AHook() {
                override fun after(p: HP) {
                    val b = p.self as View
                    val hide = { b.visibility = View.GONE; b.right = b.left }
                    hide(); b.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> hide() }
                }
            })
        }
        if (on("lau_search")) guarded("lau_search") {
            X.ctors(X.cls("$h.honeypots.appscreen.presentation.AppsSearchBar", cl), object : AHook() {
                override fun after(p: HP) {
                    val b = p.self as View
                    b.visibility = View.GONE
                    b.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                        override fun onViewAttachedToWindow(v: View) { v.visibility = View.GONE }
                        override fun onViewDetachedFromWindow(v: View) {}
                    })
                    b.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ -> if (v.visibility != View.GONE) v.visibility = View.GONE }
                }
            })
        }
        if (on("lau_dock")) guarded("lau_dock") {
            X.all(X.cls("$h.honeypots.hotseat.presentation.HotseatCellLayout", cl), "onLayout", object : AHook() {
                override fun after(p: HP) = runCatching {
                    val l = p.self as android.view.ViewGroup
                    val c = l.resources.configuration
                    if (c.orientation != android.content.res.Configuration.ORIENTATION_PORTRAIT || c.smallestScreenWidthDp >= 600 || l.childCount == 0) return@runCatching
                    val icon = l.getChildAt(0)
                    val st = X.call(icon, "getItemStyle") ?: return@runCatching
                    val pos = X.call(st, "getPosition") as android.graphics.Point
                    val balloon = l.parent as View; val dock = balloon.parent as View
                    val bottom = balloon.top + l.top + icon.top + pos.y + (X.call(st, "getItemSize") as Int)
                    val pad = Math.round(int("lau_dock_dp", 20) * l.resources.displayMetrics.density)
                    val lp = dock.layoutParams as android.view.ViewGroup.MarginLayoutParams
                    val top = dock.rootView.height - pad - bottom
                    if (lp.topMargin != top) { lp.topMargin = top; dock.layoutParams = lp }
                    dock.setPadding(dock.paddingLeft, dock.paddingTop, dock.paddingRight, 0)
                }.let { }
            })
        }
    }

    private fun dualApp(cl: ClassLoader) {
        val ctx = currentApp()
        val cls = runCatching { X.cls("com.samsung.android.da.daagent.fwwrapper.PmWrapper", cl) }
            .getOrElse { X.cls("com.samsung.android.da.daagent.activity.DualAppActivity", cl) }
        X.all(cls, "getPossibleDualAppPackages", object : AHook() {
            override fun before(p: HP) {
                val pm = (ctx ?: currentApp())?.packageManager ?: return
                p.result = pm.getInstalledApplications(0).filter { it.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM == 0 }
                    .sortedBy { it.loadLabel(pm).toString().lowercase() }.map { it.packageName }
            }
        })
    }

    private fun notes(cl: ClassLoader) {
        fun t(c: String, m: String) = runCatching { X.one(c, cl, m, fixed(true)) }
        listOf("isS25Devices", "canUseAiSuggestion", "isAiDrawingT2IEnabled", "isCreateImageEnabled", "isEnabledScanText")
            .forEach { t("com.samsung.android.support.senl.nt.composer.main.base.util.FeatureInfo", it) }
        listOf("isSupportAiFunction", "isSupportSketchToImageFunction", "isSupportNeuralTranslationFunction", "isSupportSTTFunction",
            "isSupportTextToImageFunction", "isSupportImageTranslationFunction", "isSupportSTTSummaryGroupBySubject", "isSupportDrawingAssistFunction",
            "isSupportSTTAutoDetectLanguage", "isSupportedDeviceMode").forEach { t("com.samsung.android.support.senl.nt.base.common.ai.common.Features", it) }
        t("com.samsung.android.support.senl.nt.model.utils.FeatureUtils", "isMathHelperSupported")
    }

}
