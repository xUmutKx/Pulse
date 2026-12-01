package com.umutk.pulse.extras.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiDataTest {
    @Test
    fun cool_offers_two_relevant_emojis() {
        assertEquals(
            listOf("😎", "😛"),
            EmojiData.chooseSuggestions("cool", setOf("🆒", "😎", "😛"), null, listOf("😛", "😎", "🆒")),
        )
    }

    @Test
    fun one_character_does_not_offer_emoji_or_symbol_suggestions() {
        assertTrue(
            EmojiData.chooseSuggestions("a", setOf("😀", "♡"), "😀").isEmpty(),
        )
    }

    @Test
    fun emoji_suggestions_require_an_exact_three_character_keyword() {
        val index = mapOf("love" to "❤️", "lo" to "🌹")
        assertFalse(EmojiData.isPredictionQuery("lo"))
        assertTrue(EmojiData.isPredictionQuery("lov"))
        assertEquals("❤️", EmojiData.exactKeywordSuggestion("love", index))
        assertEquals("❤️", EmojiData.exactKeywordSuggestion("loVe", index))
        assertNull(EmojiData.exactKeywordSuggestion("lo", index))
        assertNull(EmojiData.exactKeywordSuggestion("lov", index))
        assertNull(EmojiData.exactKeywordSuggestion("lvoe", index))
        assertNull(EmojiData.exactKeywordSuggestion("unrelated", index))
        assertNull(EmojiData.exactKeywordSuggestion("very unrelated", index))
    }

    @Test
    fun gelin_offers_the_bride_emoji_without_a_second_emoji() {
        assertEquals(
            listOf("👰"),
            EmojiData.chooseSuggestions("gelin", setOf("👰", "👰‍♀️"), "👰"),
        )
        assertNull(EmojiData.exactKeywordSuggestion("gelsin", mapOf("gelin" to "👰")))
    }

    @Test
    fun portrait_bar_keeps_two_words_and_one_emoji_in_three_slots() {
        val slots = EmojiData.fixedSuggestionSlots(
            arrayOf("typed", "middle", "🌸"),
            listOf("\"typed\"", "middle", "🌸"),
            emojiPredictions = true,
        )
        assertEquals(listOf("\"typed\"", "middle", "🌸"), slots.first)
        assertEquals(listOf("typed", "middle", "🌸"), slots.second.toList())
    }

    @Test
    fun landscape_bar_discards_extra_words_and_keeps_one_emoji_at_the_right() {
        val slots = EmojiData.fixedSuggestionSlots(
            arrayOf("typed", "middle", "🌸", "extra one", "extra two"),
            listOf("\"typed\"", "middle", "🌸", "extra one", "extra two"),
            emojiPredictions = true,
        )
        assertEquals(listOf("\"typed\"", "middle", "🌸"), slots.first)
        assertEquals(listOf("typed", "middle", "🌸"), slots.second.toList())
    }

    @Test
    fun suggestion_bar_keeps_two_emojis_and_their_insert_values_together() {
        val slots = EmojiData.fixedSuggestionSlots(
            arrayOf("typed", "🌸", "🌻"),
            listOf("typed", "🌸", "🌻"),
            emojiPredictions = true,
        )
        assertEquals(listOf("typed", "🌸", "🌻"), slots.first)
        assertEquals(listOf("typed", "🌸", "🌻"), slots.second.toList())
    }

    @Test
    fun symbol_characters_are_not_offered_as_text_suggestions() {
        assertEquals(listOf("🌸"), EmojiData.chooseSuggestions("flower", setOf("🌸", "⚘", "💐"), "🌸"))
        assertTrue(EmojiData.chooseSuggestions("unrelated", setOf("🌸", "💐"), null).isEmpty())
    }

    @Test
    fun common_emoji_icons_are_kept_but_text_art_is_not_suggested() {
        val candidates = listOf(
            EmojiItem("❤️", 0, "red heart;kalp"),
            EmojiItem("☁️", 2, "cloud;bulut"),
            EmojiItem("💫", 7, "shooting star;yıldız"),
            EmojiItem("🛡️", 7, "shield;kalkan"),
            EmojiItem("🔧", 6, "wrench;anahtar"),
            EmojiItem("〾", 9, "security symbol"),
            EmojiItem("♡", 11, "white heart;art"),
        )
        assertTrue(candidates.take(5).all { EmojiData.isUsefulSuggestion(it.e, candidates) })
        assertFalse(EmojiData.isUsefulSuggestion("〾", candidates))
        assertFalse(EmojiData.isUsefulSuggestion("♡", candidates))
        assertTrue(EmojiData.isUsefulSuggestion("🔧", candidates))
    }

    @Test
    fun emoji_replaces_an_adjacent_word_but_appends_after_space_or_selection() {
        assertEquals("😀", insertEmojiAtCursor("hello", 5, 5, "😀").first)
        assertEquals("hello 😀", insertEmojiAtCursor("hello ", 6, 6, "😀").first)
        assertEquals("hello 😀!", insertEmojiAtCursor("hello world!", 6, 11, "😀").first)
    }

    @Test
    fun symbol_search_accepts_turkish_category_terms_and_skips_art_text() {
        val family = KeyboardSymbols.Family(
            "Flowers",
            "Flowers",
            "Çiçekler",
            listOf("" to listOf(Sign("❀", "flower"), Sign("❀♡❀", "flower pattern"))),
        )
        assertEquals(listOf("❀"), KeyboardSymbols.suggestions(listOf(family), "çiçek").map { it.ch })
    }

    @Test
    fun symbol_search_returns_star_glyphs_without_multicharacter_art() {
        val family = KeyboardSymbols.Family(
            "Patterns",
            "Presets",
            "Presetler",
            listOf("" to listOf(Sign("✯", "star"), Sign("✫", "star"), Sign("★", "black star"), Sign("✯✫", "star pattern"))),
        )
        assertEquals(listOf("✯", "✫", "★"), KeyboardSymbols.search(listOf(family), "yıldız").map { it.ch })
    }

    @Test
    fun emoji_suggestion_long_press_recognizes_symbols_not_words() {
        assertTrue(EmojiData.isSymbolSuggestion("😎"))
        assertTrue(EmojiData.isSymbolSuggestion("♡"))
        assertFalse(EmojiData.isSymbolSuggestion("cool"))
    }
}
