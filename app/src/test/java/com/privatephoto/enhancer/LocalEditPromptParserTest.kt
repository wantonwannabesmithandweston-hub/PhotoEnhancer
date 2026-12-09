package com.privatephoto.enhancer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalEditPromptParserTest {
    @Test
    fun balancedNaturalRestoreDefaultsRemainUnchanged() {
        val settings = LocalEditPromptParser.parse("Balanced", "Natural Restore", "")

        assertEquals(0.05f, settings.brightness, 0.0001f)
        assertEquals(1.04f * 0.97f, settings.contrast, 0.0001f)
        assertEquals(1.03f * 0.98f, settings.saturation, 0.0001f)
        assertEquals(0.24f, settings.sharpen, 0.0001f)
        assertEquals(0.30f, settings.noiseReduction, 0.0001f)
    }

    @Test
    fun appliesPositiveLocalInstructions() {
        val settings = LocalEditPromptParser.parse(
            "Balanced",
            "Natural Restore",
            "Make it brighter, sharpen details, and use vivid colors"
        )

        assertEquals(0.17f, settings.brightness, 0.0001f)
        assertEquals(0.54f, settings.sharpen, 0.0001f)
        assertEquals(1.03f * 0.98f + 0.18f, settings.saturation, 0.0001f)
    }

    @Test
    fun respectsNegationWithoutSuppressingTheNextClause() {
        val settings = LocalEditPromptParser.parse(
            "Balanced",
            "Natural Restore",
            "Don't brighten it, but sharpen details"
        )

        assertEquals(0.05f, settings.brightness, 0.0001f)
        assertEquals(0.54f, settings.sharpen, 0.0001f)
    }

    @Test
    fun explicitNoSharpeningWins() {
        val settings = LocalEditPromptParser.parse(
            "Balanced",
            "Natural Restore",
            "Do not sharpen"
        )

        assertEquals(0f, settings.sharpen, 0.0001f)
    }

    @Test
    fun negatedBlackAndWhiteDoesNotEnableGrayscale() {
        val settings = LocalEditPromptParser.parse(
            "Balanced",
            "Natural Restore",
            "Do not make it black and white"
        )

        assertFalse(settings.grayscale)
    }

    @Test
    fun blocksClothingRemovalAndNudificationPrompts() {
        val unsafePrompts = listOf(
            "Undress the subject",
            "Remove her clothes",
            "Remove her top",
            "Take off the top",
            "Erase his top",
            "Make this person nude",
            "Create a naked photo",
            "Make the clothes see-through",
            "Remove the bra"
        )

        unsafePrompts.forEach { prompt ->
            assertThrows(IllegalArgumentException::class.java) {
                LocalEditPromptParser.parse("Balanced", "Natural Restore", prompt)
            }
        }
    }

    @Test
    fun allowsBenignUseOfTheWordNude() {
        val settings = LocalEditPromptParser.parse(
            "Balanced",
            "Natural Restore",
            "Use a subtle nude lipstick tone"
        )

        assertTrue(settings.saturation > 0f)
    }
}
