package com.example.engine

/** Unified voice preset assigned to a speaker inside the Multi-Speaker Dialogue Lab. */
data class DialogueCastPreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val localeTag: String,
    val voiceId: String,
    val ratePercent: Int,
    val pitchPercent: Int,
    val volumePercent: Int = 0,
    val genderHint: String = "Neutral",
    val sourceTag: String = "Neural", // "Neural", "Custom", "Studio", "Device"
) {
    companion object {
        fun fromNeuralProfile(profile: NeuralVoiceProfile): DialogueCastPreset =
            DialogueCastPreset(
                id = "neural_${profile.id}",
                displayName = profile.name,
                subtitle = "${profile.accent.label} · ${profile.roleTitle}",
                localeTag = profile.localeTag,
                voiceId = profile.localeTag,
                ratePercent = profile.ratePercent,
                pitchPercent = profile.pitchPercent,
                volumePercent = profile.volumePercent,
                genderHint = profile.gender,
                sourceTag = "Neural",
            )

        fun fromVoicePreset(preset: VoicePreset): DialogueCastPreset =
            DialogueCastPreset(
                id = "preset_${preset.id}",
                displayName = preset.name,
                subtitle = preset.description,
                localeTag = preset.preferredLocale,
                voiceId = preset.voiceId?.takeIf { it.isNotBlank() } ?: preset.preferredLocale,
                ratePercent = preset.ratePercent,
                pitchPercent = preset.pitchPercent,
                volumePercent = preset.volumePercent,
                genderHint = "Neutral",
                sourceTag = if (preset.isCustom) "Custom" else "Studio",
            )

        fun fromDeviceVoice(voice: DeviceVoiceInfo): DialogueCastPreset =
            DialogueCastPreset(
                id = "device_${voice.id}",
                displayName = voice.displayName,
                subtitle = voice.languageLabel,
                localeTag = voice.localeTag,
                voiceId = voice.id,
                ratePercent = 0,
                pitchPercent = 0,
                volumePercent = 0,
                genderHint = voice.genderHint,
                sourceTag = "Device",
            )
    }
}

/** Built-in alternating conversation template pre-cast with curated neural voice profiles. */
data class DialogueStarterTemplate(
    val id: String,
    val label: String,
    val speakerProfileIds: Map<String, String>,
    val turns: List<DialogueTemplateTurn>,
)

data class DialogueTemplateTurn(
    val speaker: String,
    val text: String,
    val emotion: LineEmotion = LineEmotion.NEUTRAL,
    val pauseAfterMs: Int = 360,
)

object DialogueTemplates {
    val all: List<DialogueStarterTemplate> = listOf(
        DialogueStarterTemplate(
            id = "tech_podcast",
            label = "Tech Podcast",
            speakerProfileIds = mapOf(
                "Elena" to "elena_vance",
                "Marcus" to "marcus_thorne",
            ),
            turns = listOf(
                DialogueTemplateTurn("Elena", "Welcome back to Soundwave Weekly! Today we are exploring how expressive voice synthesis transforms storytelling.", LineEmotion.JOY, 360),
                DialogueTemplateTurn("Marcus", "It is a total shift, Elena. Listeners stop hearing a script and start feeling a real room full of characters.", LineEmotion.NEUTRAL, 380),
                DialogueTemplateTurn("Elena", "Wait until they hear whispering and dramatic pacing stacked on alternating turns.", LineEmotion.WHISPER, 400),
                DialogueTemplateTurn("Marcus", "When the tone matches the moment, every single line lands with cinematic weight.", LineEmotion.ANGER, 350),
            ),
        ),
        DialogueStarterTemplate(
            id = "bengali_chat",
            label = "Bengali Chat",
            speakerProfileIds = mapOf(
                "Ananya" to "ananya_chatterjee",
                "Arjun" to "arjun_banerjee",
            ),
            turns = listOf(
                DialogueTemplateTurn("Ananya", "নমস্কার সবাইকে! আজকের আড্ডায় আমাদের সঙ্গে আছেন অর্জুন।", LineEmotion.JOY, 360),
                DialogueTemplateTurn("Arjun", "ধন্যবাদ অনন্যা! বাংলায় এত পরিষ্কার ও স্বাভাবিক কণ্ঠস্বর শোনা সত্যিই দারুণ লাগছে।", LineEmotion.NEUTRAL, 380),
                DialogueTemplateTurn("Ananya", "আমরা এখন সহজেই দুটি ভিন্ন কণ্ঠ দিয়ে পুরো পডকাস্ট বা গল্প সাজাতে পারি।", LineEmotion.JOY, 360),
                DialogueTemplateTurn("Arjun", "আর প্রতিটা সংলাপের আবেগ ও গতিও আলাদাভাবে নিয়ন্ত্রণ করা যাচ্ছে।", LineEmotion.NEUTRAL, 350),
            ),
        ),
        DialogueStarterTemplate(
            id = "british_drama",
            label = "British Drama",
            speakerProfileIds = mapOf(
                "Claire" to "claire_bennett",
                "Noah" to "noah_sterling",
            ),
            turns = listOf(
                DialogueTemplateTurn("Claire", "Did you hear the footsteps outside the conservatory? Someone else knows the key is missing.", LineEmotion.WHISPER, 440),
                DialogueTemplateTurn("Noah", "Stay calm, Claire. No one crosses the east gate after midnight without waking the keeper.", LineEmotion.NEUTRAL, 400),
                DialogueTemplateTurn("Claire", "Then explain why the lantern on the hill just went dark!", LineEmotion.ANGER, 460),
                DialogueTemplateTurn("Noah", "Quietly now. We leave through the library before the storm breaks.", LineEmotion.SADNESS, 400),
            ),
        ),
    )
}
