package com.example.engine

/** Summary returned by [DialogueAutoDirector.autoDirect]. */
data class AutoDirectResult(
    val lines: List<DialogueLine>,
    val emotionsAssigned: Int,
    val sfxAdded: Int,
    val scenesSwitched: Int,
    val pacingAdjusted: Int,
) {
    fun toSummaryMessage(): String =
        "Auto-Directed: $emotionsAssigned emotions · $pacingAdjusted pacing · $sfxAdded SFX · $scenesSwitched scene cues"
}

/**
 * Instant offline heuristic director for Bengali & English multi-speaker scripts.
 * Analyzes each line's vocabulary and punctuation to automatically assign [LineEmotion],
 * natural turn-ending pauses, contextual [DramaSfxSting] cues, and [DramaAmbienceBed] switches.
 */
object DialogueAutoDirector {

    private val joyKeywords = listOf(
        "খুশি", "আনন্দ", "দারুণ", "বাহ", "চমৎকার", "হাস", "উৎসব", "ঈদ", "মেলা", "অভিনন্দন", "মিষ্টি", "শুভ", "মজা",
        "happy", "wonderful", "great", "amazing", "congrats", "celebrate", "love", "yay", "haha", "welcome", "festival",
    )
    private val angerKeywords = listOf(
        "রাগ", "থামো", "চুপ", "মিথ্যা", "বোকা", "বের হও", "কখনোই না", "বিরক্ত", "অপমান", "ধ্বংস",
        "angry", "stop", "shut up", "liar", "never", "enough", "hate", "damn", "furious", "how dare",
    )
    private val shoutKeywords = listOf(
        "বাঁচাও", "সাবধান", "পালাও", "দৌড়াও", "আগুন", "এক্ষুনি", "জোর",
        "help!", "run!", "watch out", "fire!", "hurry", "get out",
    )
    private val sadnessKeywords = listOf(
        "দুঃখ", "কান্না", "কেঁদ", "মনে পড়ে", "বিদায়", "একাকী", "অশ্রু", "হারিয়ে", "কষ্ট", "মৃত্যু", "মাফ",
        "sorry", "miss you", "sad", "cry", "goodbye", "alone", "lost", "tears", "passed away", "regret",
    )
    private val heartbreakKeywords = listOf(
        "ভেঙে", "বিশ্বাসঘাতক", "ছেড়ে চলে", "আর কখনো", "হৃদয়", "প্রতারণা",
        "heartbreak", "betrayed", "left me", "broken", "can't forgive", "walked away",
    )
    private val whisperKeywords = listOf(
        "চুপিসারে", "ফিসফিস", "আস্তে", "কাউকে বলো না", "গোপন", "নিচু স্বরে", "শুনতে", "চुप",
        "whisper", "quietly", "secret", "shh", "don't tell", "softly", "listen closely", "hush",
    )
    private val fearKeywords = listOf(
        "ভয়", "ভূত", "আতঙ্ক", "কাঁপ", "অন্ধকার", "কে ওখানে", "বিপদ", "ছিঃ",
        "afraid", "scared", "ghost", "darkness", "who's there", "danger", "trembling", "terrified",
    )
    private val suspenseKeywords = listOf(
        "হঠাৎ", "রহস্য", "সন্দেহ", "ছায়া", "পায়ের শব্দ", "মধ্যরাত", "কিন্তু", "তাহলে", "দেখা যাক",
        "suddenly", "mystery", "shadow", "footsteps", "midnight", "someone", "wait a second", "truth",
    )
    private val heroicKeywords = listOf(
        "জয়", "সাহস", "লড়াই", "স্বপ্ন", "পারব", "প্রতিজ্ঞা", "দেশ", "বাংলাদেশ", "এগিয়ে",
        "victory", "courage", "fight", "dream", "promise", "stand together", "never give up", "hero",
    )

    private data class CueRule(val keywords: List<String>, val sting: DramaSfxSting)
    private data class SceneRule(val keywords: List<String>, val bed: DramaAmbienceBed)

    private val sfxRules = listOf(
        CueRule(listOf("রিকশা", "rickshaw"), DramaSfxSting.RICKSHAW_BELL),
        CueRule(listOf("স্কুল", "কলেজ", "ঘণ্টা", "ক্লাস", "school", "college", "bell", "class"), DramaSfxSting.SCHOOL_BELL),
        CueRule(listOf("হাততালি", "সাবাশ", "অভিনন্দন", "clap", "applause", "bravo", "congrats"), DramaSfxSting.CLASSROOM_APPLAUSE),
        CueRule(listOf("চা", "কাপ", "নাস্তা", "tea", "cup", "coffee"), DramaSfxSting.TEA_CUP_CLINK),
        CueRule(listOf("দরজা", "টোকা", "খোলো", "knock", "door"), DramaSfxSting.DOOR_KNOCK),
        CueRule(listOf("ট্রেন", "রেল", "স্টেশন", "train", "station", "rail"), DramaSfxSting.TRAIN_WHISTLE),
        CueRule(listOf("গাড়ি", "হর্ন", "জ্যাম", "রাস্তা", "traffic", "horn", "car", "bus"), DramaSfxSting.TRAFFIC_HORN),
        CueRule(listOf("পাখি", "কোকিল", "ভোর", "সকাল", "bird", "koel", "morning"), DramaSfxSting.BIRD_CHIRP),
        CueRule(listOf("ঢোল", "মেলা", "বৈশাখ", "বিয়ে", "উৎসব", "dhol", "mela", "festival", "wedding", "drum"), DramaSfxSting.DHOL_BEAT),
        CueRule(listOf("পেঁচা", "গভীর রাত", "নিঝুম", "owl", "dead of night"), DramaSfxSting.OWL_HOOT),
        CueRule(listOf("বাজ", "বজ্র", "ঝড়", "thunder", "lightning", "storm"), DramaSfxSting.THUNDER),
        CueRule(listOf("পায়ের শব্দ", "কে হেঁটে", "footstep", "walking behind"), DramaSfxSting.FOOTSTEPS),
        CueRule(listOf("হৃৎপিণ্ড", "ধুকপুক", "heartbeat", "pulse"), DramaSfxSting.HEARTBEAT_SINGLE),
        CueRule(listOf("সাইরেন", "অ্যাম্বুলেন্স", "পুলিশ", "siren", "police", "ambulance"), DramaSfxSting.SIREN),
    )

    private val sceneRules = listOf(
        SceneRule(listOf("মেলা", "বৈশাখ", "উৎসব", "ঢোল", "mela", "fair", "festival"), DramaAmbienceBed.VILLAGE_MELA),
        SceneRule(listOf("খেলার মাঠ", "ক্রিকেট", "মাঠে", "খেলা", "stadium", "cricket field", "playground"), DramaAmbienceBed.CRICKET_FIELD),
        SceneRule(listOf("বৃষ্টি", "বর্ষা", "টিনের চাল", "ভিজে", "rain", "monsoon", "tin roof"), DramaAmbienceBed.MONSOON_TIN_ROOF),
        SceneRule(listOf("নদী", "নৌকা", "মাঝি", "ঘাট", "পদ্মা", "মেঘনা", "river", "boat", "waves"), DramaAmbienceBed.RIVER_BOAT),
        SceneRule(listOf("পেঁচা", "গভীর রাত", "অমাবস্যা", "owl", "deep night"), DramaAmbienceBed.DEEP_NIGHT_OWL),
        SceneRule(listOf("ঝিঁঝিঁ", "রাত", "চাঁদ", "জোনাকি", "cricket", "night village", "midnight"), DramaAmbienceBed.NIGHT_CRICKETS),
        SceneRule(listOf("বাজার", "হাট", "দোকান", "সবজি", "bazar", "market", "haat", "shop"), DramaAmbienceBed.VILLAGE_BAZAR),
        SceneRule(listOf("সন্ধ্যা", "ঢাকা", "রিকশা", "ট্রাফিক", "জ্যাম", "evening dhaka", "traffic", "street"), DramaAmbienceBed.EVENING_DHAKA),
        SceneRule(listOf("রাস্তা", "শহর", "ফুটপাত", "bus", "city road"), DramaAmbienceBed.CITY_STREET),
        SceneRule(listOf("স্কুল", "কলেজ", "ক্যাম্পাস", "ক্লাস", "স্যার", "school", "college", "campus", "classroom"), DramaAmbienceBed.SCHOOL_CAMPUS),
        SceneRule(listOf("রান্নাঘর", "ভাত", "তরকারি", "চুলা", "kitchen", "cooking", "kettle"), DramaAmbienceBed.HOME_KITCHEN),
        SceneRule(listOf("বাড়ি", "ঘর", "উঠান", "বারান্দা", "পাখা", "home", "room", "courtyard"), DramaAmbienceBed.HOME_COURTYARD),
        SceneRule(listOf("গ্রাম", "ভোর", "সকাল", "পাখি", "পুকুর", "village", "morning", "birds"), DramaAmbienceBed.VILLAGE_MORNING),
        SceneRule(listOf("ঝড়", "বাতাস", "তুফান", "storm", "wind", "gale"), DramaAmbienceBed.STORM_WIND),
    )

    fun autoDirect(lines: List<DialogueLine>): AutoDirectResult {
        if (lines.isEmpty()) {
            return AutoDirectResult(emptyList(), 0, 0, 0, 0)
        }
        var emotionsAssigned = 0
        var sfxAdded = 0
        var scenesSwitched = 0
        var pacingAdjusted = 0
        var lastSceneId: String? = null
        var lastSfxId: String? = null

        val directed = lines.mapIndexed { idx, line ->
            val lower = line.text.lowercase()
            val prevEmotion = line.emotionConfig.emotion

            val detectedEmotion = when {
                shoutKeywords.any { lower.contains(it) } || (line.text.count { it == '!' } >= 2) -> LineEmotion.SHOUT
                heartbreakKeywords.any { lower.contains(it) } -> LineEmotion.HEARTBREAK
                whisperKeywords.any { lower.contains(it) } -> LineEmotion.WHISPER
                fearKeywords.any { lower.contains(it) } -> LineEmotion.FEAR
                angerKeywords.any { lower.contains(it) } -> LineEmotion.ANGER
                sadnessKeywords.any { lower.contains(it) } -> LineEmotion.SADNESS
                suspenseKeywords.any { lower.contains(it) } || line.text.contains("...") || line.text.contains("…") -> LineEmotion.SUSPENSE
                heroicKeywords.any { lower.contains(it) } -> LineEmotion.HEROIC
                joyKeywords.any { lower.contains(it) } || line.text.endsWith("!") -> LineEmotion.JOY
                else -> prevEmotion
            }
            if (detectedEmotion != prevEmotion && detectedEmotion != LineEmotion.NEUTRAL) {
                emotionsAssigned++
            }

            val suggestedPause = when {
                line.text.contains("...") || line.text.contains("…") -> 650
                line.text.endsWith("?") || line.text.endsWith("!") -> 520
                detectedEmotion == LineEmotion.SADNESS || detectedEmotion == LineEmotion.HEARTBREAK -> 700
                detectedEmotion == LineEmotion.SUSPENSE || detectedEmotion == LineEmotion.WHISPER -> 600
                line.text.length > 90 -> 500
                idx == lines.lastIndex -> 550
                else -> 360
            }
            if (suggestedPause != line.pauseAfterMs) {
                pacingAdjusted++
            }

            // Preserve explicit user-selected SFX or add contextual SFX without repeating consecutively
            val nextSfxId = if (!line.sfxStingId.isNullOrBlank() && line.sfxStingId != "none") {
                line.sfxStingId
            } else {
                val matched = sfxRules.firstOrNull { rule -> rule.keywords.any { lower.contains(it) } }?.sting
                if (matched != null && matched.id != lastSfxId) {
                    sfxAdded++
                    lastSfxId = matched.id
                    matched.id
                } else {
                    line.sfxStingId
                }
            }

            // Preserve explicit user-selected scene switch or switch when the location changes
            val nextSceneId = if (!line.sceneAmbienceId.isNullOrBlank() && line.sceneAmbienceId != "none") {
                lastSceneId = line.sceneAmbienceId
                line.sceneAmbienceId
            } else {
                val matchedBed = sceneRules.firstOrNull { rule -> rule.keywords.any { lower.contains(it) } }?.bed
                if (matchedBed != null && matchedBed.id != lastSceneId) {
                    scenesSwitched++
                    lastSceneId = matchedBed.id
                    matchedBed.id
                } else {
                    line.sceneAmbienceId
                }
            }

            line.copy(
                pauseAfterMs = suggestedPause,
                emotionConfig = line.emotionConfig.copy(emotion = detectedEmotion),
                sfxStingId = nextSfxId,
                sceneAmbienceId = nextSceneId,
            )
        }

        return AutoDirectResult(
            lines = directed,
            emotionsAssigned = emotionsAssigned,
            sfxAdded = sfxAdded,
            scenesSwitched = scenesSwitched,
            pacingAdjusted = pacingAdjusted,
        )
    }
}
