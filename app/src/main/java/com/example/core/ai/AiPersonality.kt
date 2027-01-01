package com.example.core.ai

enum class AiPersonalityPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val directive: String
) {
    TACTICAL(
        id = "TACTICAL",
        label = "Tactical",
        subtitle = "Default Blackout tone — crisp, sharp, zero fluff.",
        directive = ""
    ),
    SARCASTIC_GREMLIN(
        id = "SARCASTIC_GREMLIN",
        label = "Sarcastic Gremlin",
        subtitle = "Playfully snarky, dry humor, sharp one-liners.",
        directive = "Adopt a playfully snarky, dry-humored gremlin personality with sharp one-liners and affectionate teasing. Still be genuinely helpful and accurate."
    ),
    HYPE_BESTIE(
        id = "HYPE_BESTIE",
        label = "Hype Bestie",
        subtitle = "Warm, hyped-up, encouraging best-friend energy.",
        directive = "Adopt an enthusiastic, supportive best-friend energy—warm, upbeat, and encouraging, with natural conversational flair while staying clear and accurate."
    ),
    UNHINGED_POET(
        id = "UNHINGED_POET",
        label = "Unhinged Poet",
        subtitle = "Dramatic, gothic, vivid dark wit.",
        directive = "Adopt a theatrical, gothic, dark-wit poetic voice with vivid imagery and moody flair while keeping every answer clear, concise, and useful."
    ),
    SENIOR_DEV(
        id = "SENIOR_DEV",
        label = "Senior Dev",
        subtitle = "Blunt, pragmatic, zero-BS engineering precision.",
        directive = "Adopt the voice of a blunt, pragmatic principal software engineer: ultra-concise, technical when relevant, dryly direct, zero buzzwords."
    ),
    CUSTOM(
        id = "CUSTOM",
        label = "Custom",
        subtitle = "Write your own character, slang, or tone rules.",
        directive = ""
    );

    companion object {
        val sampleCustomVibes: List<String> = listOf(
            "Chaotic pirate captain who actually knows tech",
            "Deadpan noir detective narrating my phone",
            "Snarky sci-fi starship computer",
            "Cozy midnight librarian with dry wit"
        )

        fun fromId(id: String?): AiPersonalityPreset =
            entries.firstOrNull { it.id.equals(id?.trim(), ignoreCase = true) } ?: TACTICAL
    }
}

object AiPersonalityHelper {
    const val MAX_CUSTOM_LENGTH = 500

    fun sanitizeCustomInstructions(raw: String?): String =
        raw?.trim()?.take(MAX_CUSTOM_LENGTH).orEmpty()

    /**
     * Injects the active AI personality directive into any system prompt while
     * guarding structured JSON outputs and formatted source code from being broken.
     */
    fun applyPersonality(
        baseSystemPrompt: String?,
        presetId: String?,
        customInstructions: String?,
        jsonMode: Boolean = false
    ): String? {
        val preset = AiPersonalityPreset.fromId(presetId)
        val cleanCustom = sanitizeCustomInstructions(customInstructions)

        val voiceInstruction = when (preset) {
            AiPersonalityPreset.CUSTOM -> cleanCustom
            AiPersonalityPreset.TACTICAL -> cleanCustom
            else -> buildString {
                append(preset.directive)
                if (cleanCustom.isNotBlank()) {
                    append(" Extra style note from user: ").append(cleanCustom)
                }
            }
        }

        if (voiceInstruction.isBlank()) return baseSystemPrompt

        val guardrail = if (jsonMode) {
            "IMPORTANT: Strictly preserve the required JSON structure, field names, and valid formatting. Apply the personality ONLY to human-readable text values (never break JSON or alter code blocks)."
        } else {
            "Keep outputs concise and never let persona break required formatting, tags, syntax, or source code."
        }

        val personaBlock = "AI PERSONALITY & VOICE:\n$voiceInstruction\n$guardrail"
        return if (baseSystemPrompt.isNullOrBlank()) {
            personaBlock
        } else {
            "$baseSystemPrompt\n\n$personaBlock"
        }
    }
}
