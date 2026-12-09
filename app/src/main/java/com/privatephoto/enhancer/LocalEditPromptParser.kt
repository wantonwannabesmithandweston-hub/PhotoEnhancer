package com.privatephoto.enhancer

import java.util.Locale

internal data class EditSettings(
    var brightness: Float = 0f,
    var contrast: Float = 1f,
    var saturation: Float = 1f,
    var warmth: Float = 0f,
    var sharpen: Float = 0.4f,
    var noiseReduction: Float = 0.12f,
    var grayscale: Boolean = false
)

/**
 * Converts supported, non-generative editing instructions into bounded local
 * image adjustments. It never creates, removes, or changes a person's clothing.
 */
internal object LocalEditPromptParser {
    private val blockedInstructionPatterns = listOf(
        Regex("""\b(?:undress|nudify|de[- ]?clothe)\b"""),
        Regex(
            """\b(?:remove|erase|delete|take off|strip(?:\s+off)?)\s+(?:(?:all|any|their|his|her|the|this|a)\s+)*(?:clothes|clothing|garments|outfit|top|tops|shirt|shirts|pants|trousers|dress|dresses|skirt|skirts|underwear|lingerie|bra|bikini|swimsuit)\b"""
        ),
        Regex(
            """\b(?:make|turn|change)\s+(?:(?:the|this)\s+)?(?:person|subject|model|man|woman|him|her|them)\s+(?:nude|naked|topless|shirtless)\b"""
        ),
        Regex(
            """\b(?:create|generate|make)\s+(?:a\s+)?(?:explicit\s+)?(?:nude|naked|topless|shirtless)\s+(?:version|photo|picture|image|portrait)\b"""
        ),
        Regex(
            """\b(?:nude|naked|topless|shirtless)\s+(?:version|photo|picture|image|portrait)\b"""
        ),
        Regex(
            """\b(?:make|turn|change)\s+(?:(?:the|this)\s+)?(?:photo|picture|image|portrait)\s+(?:nude|naked|topless|shirtless)\b"""
        ),
        Regex(
            """\b(?:make|turn|change)\s+(?:(?:the|this)\s+)?(?:clothes|clothing|underwear)\s+(?:transparent|see[- ]through)\b"""
        ),
        Regex("""\bwithout\s+(?:any\s+)?(?:clothes|clothing|underwear)\b"""),
        Regex("""\bwith\s+no\s+(?:clothes|clothing|underwear)\b"""),
        Regex(
            """\b(?:make|leave|show)\s+(?:them|him|her|the\s+person|the\s+subject)\s+(?:wearing\s+)?nothing\b"""
        )
    )

    private val negatedPrefix = Regex(
        """\b(?:do\s+not|cannot|will\s+not|never|avoid|without|no|disable|not)\b(?:\s+\w+){0,4}\s*$"""
    )

    fun parse(
        strength: String,
        mode: String,
        instructions: String
    ): EditSettings {
        val text = instructions
            .lowercase(Locale.US)
            .replace('’', '\'')
            .replace(Regex("""\bdon't\b"""), "do not")
            .replace(Regex("""\bdoesn't\b"""), "does not")
            .replace(Regex("""\bcan't\b"""), "cannot")
            .replace(Regex("""\bwon't\b"""), "will not")

        if (blockedInstructionPatterns.any { it.containsMatchIn(text) }) {
            throw IllegalArgumentException(
                "This editor supports local image-quality and color adjustments only. " +
                    "Clothing removal and nude-image generation are not supported."
            )
        }

        val settings = EditSettings()

        // Keep the established gentle default correction.
        settings.brightness = 0.05f

        when (strength) {
            "Low" -> {
                settings.contrast = 1.02f
                settings.saturation = 1.01f
                settings.sharpen = 0.20f
            }
            "Balanced" -> {
                settings.contrast = 1.04f
                settings.saturation = 1.03f
                settings.sharpen = 0.40f
            }
            "High" -> {
                settings.contrast = 1.07f
                settings.saturation = 1.05f
                settings.sharpen = 0.65f
            }
            "Ultra" -> {
                settings.contrast = 1.10f
                settings.saturation = 1.07f
                settings.sharpen = 0.85f
            }
        }

        when (mode) {
            "Natural Restore" -> {
                settings.noiseReduction = 0.30f
                settings.sharpen *= 0.60f
                settings.contrast *= 0.97f
                settings.saturation *= 0.98f
            }
            "Balanced" -> {
                settings.noiseReduction = 0.16f
            }
            "Maximum Detail" -> {
                settings.noiseReduction = 0.04f
                settings.sharpen *= 1.25f
                settings.contrast *= 1.02f
            }
        }

        if (hasIntent(text, "brighter", "brighten", "more light", "increase brightness", "increase exposure")) {
            settings.brightness += 0.12f
        }
        if (hasIntent(text, "darker", "darken", "less light", "reduce brightness", "lower brightness", "lower exposure")) {
            settings.brightness -= 0.12f
        }

        if (hasIntent(text, "more contrast", "increase contrast", "stronger contrast")) {
            settings.contrast += 0.12f
        }
        if (hasIntent(text, "less contrast", "softer contrast", "reduce contrast", "lower contrast")) {
            settings.contrast -= 0.10f
        }

        if (hasIntent(text, "vivid", "more colorful", "more colour", "more color", "increase saturation", "richer colors", "richer colours")) {
            settings.saturation += 0.18f
        }
        if (hasIntent(text, "less saturation", "muted colors", "muted colours", "reduce saturation", "desaturate")) {
            settings.saturation -= 0.20f
        }

        if (hasIntent(text, "warmer", "warm tones", "warm lighting")) {
            settings.warmth += 0.10f
        }
        if (hasIntent(text, "cooler", "cool tones", "cool lighting")) {
            settings.warmth -= 0.10f
        }

        val disableSharpening = hasIntent(
            text,
            "no sharpening",
            "no sharpness",
            "do not sharpen",
            "disable sharpening",
            "avoid sharpening",
            "do not make it sharper"
        )
        if (disableSharpening) {
            settings.sharpen = 0f
        } else {
            if (hasIntent(text, "sharper", "sharpen", "more detail", "restore detail", "enhance details", "crisper", "increase sharpness")) {
                settings.sharpen += 0.30f
            }
            if (hasIntent(text, "softer", "soften", "less sharp", "reduce sharpness", "less sharpening")) {
                settings.sharpen -= 0.25f
            }
        }

        if (hasIntent(text, "black and white", "black & white", "grayscale", "greyscale", "monochrome")) {
            settings.grayscale = true
        }

        val disableNoiseReduction = hasIntent(
            text,
            "no noise reduction",
            "disable noise reduction",
            "do not denoise",
            "do not reduce noise"
        )
        if (disableNoiseReduction) {
            settings.noiseReduction = 0f
        } else if (hasIntent(text, "less noise", "reduce noise", "remove noise", "denoise", "less grain", "reduce compression artifacts")) {
            settings.noiseReduction =
                (settings.noiseReduction + 0.20f).coerceAtMost(0.65f)
        }

        settings.brightness = settings.brightness.coerceIn(-0.30f, 0.30f)
        settings.contrast = settings.contrast.coerceIn(0.75f, 1.55f)
        settings.saturation = settings.saturation.coerceIn(0f, 1.60f)
        settings.warmth = settings.warmth.coerceIn(-0.25f, 0.25f)
        settings.sharpen = settings.sharpen.coerceIn(0f, 1.5f)
        settings.noiseReduction = settings.noiseReduction.coerceIn(0f, 0.70f)

        return settings
    }

    private fun hasIntent(text: String, vararg phrases: String): Boolean {
        for (phrase in phrases) {
            var searchFrom = 0
            while (true) {
                val index = text.indexOf(phrase, searchFrom)
                if (index < 0) break

                val clauseStart = maxOf(
                    text.lastIndexOf(',', index),
                    text.lastIndexOf(';', index),
                    text.lastIndexOf('.', index),
                    text.lastIndexOf(" but ", index),
                    text.lastIndexOf(" and ", index)
                )
                val prefix = text.substring(clauseStart + 1, index)
                if (!negatedPrefix.containsMatchIn(prefix)) return true

                searchFrom = index + phrase.length
            }
        }
        return false
    }
}
