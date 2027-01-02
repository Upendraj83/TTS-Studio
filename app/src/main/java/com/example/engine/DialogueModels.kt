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
        DialogueStarterTemplate(
            id = "bd_ai_drama",
            label = "BD AI Drama",
            speakerProfileIds = mapOf(
                "Farhana" to "farhana_kabir",
                "Rafiq" to "rafiq_hasan",
                "Kamrul" to "kamrul_islam",
            ),
            turns = listOf(
                DialogueTemplateTurn("Rafiq", "রাত তখন প্রায় বারোটা। পুরনো বাড়ির চিলেকোঠায় জ্বলছিল একটিমাত্র নিভু নিভু আলো।", LineEmotion.SUSPENSE, 440),
                DialogueTemplateTurn("Farhana", "তুমি এতদিন পর কেন ফিরে এলে? সব কিছু শেষ হয়ে যাওয়ার পর আর কী বাকি আছে?", LineEmotion.HEARTBREAK, 420),
                DialogueTemplateTurn("Kamrul", "সব শেষ হয়নি ফারহানা। আসল সত্যিটা এখনো এই ঘরের অন্ধকারেই লুকিয়ে আছে।", LineEmotion.SUSPENSE, 440),
                DialogueTemplateTurn("Farhana", "না! আর একটা মিথ্যা কথাও আমি শুনব না—এখনই বেরিয়ে যাও!", LineEmotion.SHOUT, 420),
                DialogueTemplateTurn("Rafiq", "কিন্তু কেউ জানত না, সেই রাতেই শুরু হবে সবচেয়ে বড় ঝড়।", LineEmotion.FEAR, 480),
            ),
        ),
        DialogueStarterTemplate(
            id = "en_ai_thriller",
            label = "EN Thriller Drama",
            speakerProfileIds = mapOf(
                "Victoria" to "victoria_kane",
                "Damian" to "damian_cole",
                "Adrian" to "adrian_mercer",
            ),
            turns = listOf(
                DialogueTemplateTurn("Victoria", "Don't move a muscle. You know exactly what happened at the harbor last night.", LineEmotion.SUSPENSE, 440),
                DialogueTemplateTurn("Damian", "Careful, Victoria. Accusations echo far louder than truth inside an empty room.", LineEmotion.WHISPER, 420),
                DialogueTemplateTurn("Adrian", "Enough games! Hand over the recorder before the whole city pays for your silence!", LineEmotion.HEROIC, 420),
                DialogueTemplateTurn("Victoria", "It is already gone, Adrian. We trusted the wrong voice from the very beginning.", LineEmotion.HEARTBREAK, 460),
            ),
        ),
        DialogueStarterTemplate(
            id = "bd_village_family",
            label = "গ্রামবাংলার পরিবার",
            speakerProfileIds = mapOf(
                "দাদা" to "bd_dada",
                "দাদি" to "bd_dadi",
                "মা" to "bd_ma",
                "আরিয়ান" to "bd_chele",
                "মীম" to "bd_meye",
            ),
            turns = listOf(
                DialogueTemplateTurn("দাদা", "সকাল হয়ে গেছে রে! দেখো, নদীর পাড় থেকে কেমন ঠান্ডা বাতাস আসছে আর পাখি ডাকছে।", LineEmotion.NEUTRAL, 420),
                DialogueTemplateTurn("আরিয়ান", "দাদা, আমি কি আজ ঘুড়ি নিয়ে খেলার মাঠে যেতে পারি? পড়া শেষ করেই যাব!", LineEmotion.JOY, 360),
                DialogueTemplateTurn("মা", "আগে গরম পিঠা আর দুধ খেয়ে নে বাবা, তারপর দাদার সঙ্গে বেরোবি।", LineEmotion.NEUTRAL, 380),
                DialogueTemplateTurn("মীম", "দাদি, আজ বিকেলে স্কুল থেকে ফিরে আমরা উঠোনে বসে তোমার রূপকথার গল্প শুনব!", LineEmotion.JOY, 380),
                DialogueTemplateTurn("দাদি", "আচ্ছা আমার সোনা মেয়ে, তোর জন্য আজ রাজপুত্র আর মায়াবী নদীর গল্প শোনাব।", LineEmotion.NEUTRAL, 440),
            ),
        ),
        DialogueStarterTemplate(
            id = "bd_city_family",
            label = "শহরের পরিবার",
            speakerProfileIds = mapOf(
                "বাবা" to "bd_baba",
                "মা" to "bd_ma",
                "ভাই" to "bd_bhai",
                "বোন" to "bd_bon",
            ),
            turns = listOf(
                DialogueTemplateTurn("মা", "সবাই টেবিলে আসো, চা আর নাস্তা ঠান্ডা হয়ে যাচ্ছে! আজকে কিন্তু রাস্তায় অনেক জ্যাম।", LineEmotion.NEUTRAL, 360),
                DialogueTemplateTurn("ভাই", "আসছি মা! রিকশা না পেলে আজকে বাসে করে কলেজে যেতে হবে, দেরি হয়ে যাচ্ছে।", LineEmotion.NEUTRAL, 360),
                DialogueTemplateTurn("বোন", "ভাইয়া, আমাকেও কলেজ গেট পর্যন্ত নামিয়ে দিস না! প্রথম ক্লাসটাই মিস হবে।", LineEmotion.JOY, 350),
                DialogueTemplateTurn("বাবা", "তাড়াহুড়ো করো না, হাতে সময় নিয়ে বেরোও। আর রাস্তা পার হওয়ার সময় সাবধান থাকবে।", LineEmotion.NEUTRAL, 420),
            ),
        ),
    )
}
