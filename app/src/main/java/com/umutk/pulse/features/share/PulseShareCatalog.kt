package com.umutk.pulse.features.share

// made by scripts/gen_standalone.py: do not edit by hand

/** What one app of Pulse brings over to the same app on its own: the names of its preferences files and the files / folders of Pulse's files folder. */
class ShareSpec(val prefs: List<String>, val files: List<String>)

object PulseShareCatalog {
    val specs = mapOf(
        "files" to ShareSpec(listOf("files_home_cache", "pulse_share", "pulse_types"), listOf()),
        "calendar" to ShareSpec(listOf("pulse_calendar"), listOf()),
        "contacts" to ShareSpec(listOf("contacts_app", "contacts_phone", "ct_wa_calls"), listOf()),
        "photos" to ShareSpec(listOf(), listOf()),
        "ytx" to ShareSpec(listOf("appearance", "downloads", "language_settings", "music_dislikes", "playback", "recent_music", "resume", "sponsorblock", "watched_log", "ytx_channel_names", "ytx_dearrow", "ytx_dearrow_prefs", "ytx_extras", "ytx_hdr", "ytx_home_feed", "ytx_home_preview", "ytx_look", "ytx_neuro", "ytx_perf", "ytx_play", "ytx_scrub", "ytx_seen_feed", "ytx_subs", "ytx_taste"), listOf()),
        "setedit" to ShareSpec(listOf(), listOf()),
        "island" to ShareSpec(listOf("pulse_island"), listOf()),
        "camera" to ShareSpec(listOf("camera"), listOf()),
        "maps" to ShareSpec(listOf("map3d", "maps", "maps_rail"), listOf()),
        "music" to ShareSpec(listOf("art_canvas", "art_canvas_cache", "art_canvas_reject", "artist_art_miss", "bitchord_addons", "bitchord_look", "cover_kinds", "karaoke", "listen_log", "music_ab", "music_bookmarks", "music_eq", "music_hub", "music_modes", "music_offline", "music_positions", "music_recap_art", "music_scrobble", "music_settings", "music_subsonic", "music_tags", "music_tags_tried", "music_widgets", "music_wmp12", "online_art", "online_history", "poweramp_line", "poweramp_vis", "pulse_mp_playlists", "pulse_music_stats", "pulse_poweramp", "song_facts", "tag_tidy", "track_canvas", "video_canvas_off", "winamp_look", "winamp_radio", "winamp_skin_pick"), listOf("playlists", "resume.m3u8", "skins", "music_playlog.tsv", "music_library.tsv")),
        "video" to ShareSpec(listOf("video_player", "video_sub_saved", "video_sub_second", "video_subs"), listOf("subs")),
        "whitenoise" to ShareSpec(listOf("ambient_presets", "noise_ui"), listOf()),
        "voice" to ShareSpec(listOf("voice_prefs"), listOf()),
        "notes" to ShareSpec(listOf("notes_ink", "notes_pens", "notes_prefs", "notes_samsung", "pulse_saves"), listOf("notes")),
        "paint" to ShareSpec(listOf(), listOf()),
        "browser" to ShareSpec(listOf("browser"), listOf()),
        "office" to ShareSpec(listOf("office", "office_tools", "p", "text_editor"), listOf()),
        "code" to ShareSpec(listOf("pulse_code"), listOf()),
        "terminal" to ShareSpec(listOf("terminal"), listOf()),
        "calculator" to ShareSpec(listOf("calc_prefs", "calc_rates"), listOf()),
        "clock" to ShareSpec(listOf("lucid_glow", "lucid_live", "lucid_look"), listOf()),
        "ebook" to ShareSpec(listOf("ebook_collections", "ebook_reader", "ebook_rsvp", "ebook_state", "ebook_stats", "listen"), listOf("covers")),
        "ucuzbul" to ShareSpec(listOf("ucuzbul"), listOf()),
        "tempmail" to ShareSpec(listOf("tempmail"), listOf()),
        "bookmarks" to ShareSpec(listOf("bookmarks"), listOf()),
        "keyboard" to ShareSpec(listOf("kbd_perf", "kbd_stats", "keyboard_default", "pulse_access_kb", "pulse_cts_guard", "pulse_kb_cur", "pulse_kb_domains", "pulse_kb_email_uses", "pulse_kb_emails", "pulse_kb_fullnames", "pulse_kb_hybrid", "pulse_kb_layouts", "pulse_kb_links", "pulse_kb_names", "pulse_kb_numbers", "pulse_kb_perapp", "pulse_kb_shortcuts", "pulse_kb_shots", "pulse_kb_speed", "pulse_kb_tile", "pulse_kb_tone", "pulse_keyboard"), listOf("clips", "kb_font", "kb_sound", "kb_picture.img", "kb_space.img", "kb_walker.img", "kbd", "kbd_banned.txt", "kbd_clips.json", "kbd_confusion.txt", "kbd_forms.txt", "kbd_keys.txt", "kbd_pairs.txt", "kbd_rejects.txt", "kbd_touch.txt", "kbd_typo_seen.txt", "kbd_typos.txt", "kbd_user.txt")),
        "ai" to ShareSpec(listOf("ai_app", "ai_buddy", "ai_chat", "ai_cloud", "ai_mascot", "ai_memory", "ai_overlay", "ai_phone", "models"), listOf()),
        "weather" to ShareSpec(listOf("weather", "weather_auto", "weather_report"), listOf()),
        "messages" to ShareSpec(listOf("msg"), listOf()),
        "screenrec" to ShareSpec(listOf("app_prefs", "screenrec", "screenrec_pen"), listOf()),
        "notifhist" to ShareSpec(listOf("notifhist"), listOf()),
        "extrastore" to ShareSpec(listOf("extra_icons", "extra_icons_look", "extra_store", "launcher_glass", "pack_consent", "store_rows", "store_sources"), listOf()),
        "localsend" to ShareSpec(listOf("localsend"), listOf()),
        "palette" to ShareSpec(listOf("palette_studio", "palette_widget"), listOf()),
        "gamehub" to ShareSpec(listOf("cover_tried", "gamehub", "gamehub_lang", "gamehub_rack", "gamehub_store", "gamehub_updates", "gameshots", "map3d", "punk"), listOf()),
        "health" to ShareSpec(listOf(), listOf()),
        "panels" to ShareSpec(listOf("p", "panels_data"), listOf()),
        "blackout" to ShareSpec(listOf("blackout", "hookstatus"), listOf()),
        "widgets" to ShareSpec(listOf("music_hub", "music_widget", "photo_widget", "video_player", "video_widget", "weather_clear_widget", "widget_look", "widget_over", "widget_styles", "widget_text", "widgets", "winamp_widget"), listOf()),
        "toolkit" to ShareSpec(listOf("p", "timer", "toolkit"), listOf()),
        "launcher" to ShareSpec(listOf("appwin", "bird_life", "gamehub", "home_keeper", "launcher", "launcher_look_walls", "launcher_note", "launcher_nova", "linux_edit", "pulse_app_actions", "pulse_device_accent", "pulse_news", "pulse_phone_wall", "pulse_quick_tiles", "terminal", "win_notepad", "win_tasks"), listOf()),
    )
}
