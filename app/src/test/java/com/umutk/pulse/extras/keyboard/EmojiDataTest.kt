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
    fun decorative_and_symbol_emoji_are_filtered_but_real_objects_remain() {
        val candidates = listOf(
            EmojiItem("❤️", 0, "red heart;kalp"),
            EmojiItem("☁️", 2, "cloud;bulut"),
            EmojiItem("💫", 5, "shooting star;yıldız"),
            EmojiItem("🛡️", 5, "shield;kalkan"),
            EmojiItem("🔧", 6, "wrench;anahtar"),
        )
        assertTrue(candidates.take(4).none { EmojiData.isUsefulSuggestion(it.e, candidates) })
        assertTrue(EmojiData.isUsefulSuggestion("🔧", candidates))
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
