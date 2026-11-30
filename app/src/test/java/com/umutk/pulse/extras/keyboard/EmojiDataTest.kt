package com.umutk.pulse.extras.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiDataTest {
    @Test
    fun cool_offers_the_requested_button_and_sunglasses_first() {
        assertEquals(
            listOf("🆒", "😎"),
            EmojiData.chooseSuggestions("cool", setOf("🆒", "😎", "😛"), null, listOf("😛", "😎")),
        )
    }

    @Test
    fun one_character_does_not_offer_emoji_or_symbol_suggestions() {
        assertTrue(
            EmojiData.chooseSuggestions("a", setOf("😀", "♡"), "😀", listOf("😀")).isEmpty(),
        )
    }

    @Test
    fun symbol_characters_are_not_offered_as_text_suggestions() {
        assertEquals(
            listOf("🌸", "💐"),
            EmojiData.chooseSuggestions("flower", setOf("🌸", "⚘", "💐"), "🌸", listOf("🌸", "💐")),
        )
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
    fun emoji_suggestion_long_press_recognizes_symbols_not_words() {
        assertTrue(EmojiData.isSymbolSuggestion("😎"))
        assertTrue(EmojiData.isSymbolSuggestion("♡"))
        assertFalse(EmojiData.isSymbolSuggestion("cool"))
    }
}
