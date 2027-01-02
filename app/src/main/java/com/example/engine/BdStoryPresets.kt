package com.example.engine

/** One-tap Bangladeshi audio drama vibes for the AI Story Wizard inside Dialogue Lab. */
data class BdStoryVibe(
    val id: String,
    val label: String,
    val defaultTopic: String,
    val castProfileIds: Map<String, String>,
    val ambienceBed: DramaAmbienceBed,
    val openingSting: DramaSfxSting,
    val tone: String,
)

/** One-tap Bangladeshi visual art prompts for the Scenes MP4 Video Animator. */
data class BdSceneArtPreset(
    val id: String,
    val label: String,
    val prompt: String,
)

object BdStoryPresets {
    val storyVibes: List<BdStoryVibe> = listOf(
        BdStoryVibe(
            id = "village_morning",
            label = "গ্রামবাংলার সকাল",
            defaultTopic = "সকালে গ্রামবাংলার উঠোনে দাদা, দাদি, মা এবং ছোট ছেলে-মেয়ের মিষ্টি পারিবারিক আলাপ ও নদীর পাড়ে ঘুড়ি উড়ানোর আনন্দ",
            castProfileIds = mapOf(
                "দাদা" to "bd_dada",
                "মা" to "bd_ma",
                "আরিয়ান" to "bd_chele",
                "মীম" to "bd_meye",
            ),
            ambienceBed = DramaAmbienceBed.VILLAGE_MORNING,
            openingSting = DramaSfxSting.BIRD_CHIRP,
            tone = "Warm & Nostalgic",
        ),
        BdStoryVibe(
            id = "monsoon_home",
            label = "বর্ষায় বাড়িঘর",
            defaultTopic = "টিনের চালে বৃষ্টির দিনে পরিবারের সবাই একসাথে বসে গরম চা-পিঠা খাচ্ছে আর দাদি পুরনো দিনের গল্প শোনাচ্ছেন",
            castProfileIds = mapOf(
                "দাদি" to "bd_dadi",
                "মা" to "bd_ma",
                "বাবা" to "bd_baba",
                "মীম" to "bd_meye",
            ),
            ambienceBed = DramaAmbienceBed.MONSOON_TIN_ROOF,
            openingSting = DramaSfxSting.TEA_CUP_CLINK,
            tone = "Cozy & Emotional",
        ),
        BdStoryVibe(
            id = "dhaka_street",
            label = "ঢাকার রাস্তা ও কলেজ",
            defaultTopic = "সকালে ঢাকার জ্যামে রিকশা নিয়ে কলেজ যাওয়ার সময় ভাই ও বোনের মজার খুনসুটি আর খালার সাথে দেখা",
            castProfileIds = mapOf(
                "ভাই" to "bd_bhai",
                "বোন" to "bd_bon",
                "খালা" to "bd_city_aunt",
                "মা" to "bd_ma",
            ),
            ambienceBed = DramaAmbienceBed.CITY_STREET,
            openingSting = DramaSfxSting.RICKSHAW_BELL,
            tone = "Lively & Humorous",
        ),
        BdStoryVibe(
            id = "school_campus",
            label = "স্কুল ও শিক্ষক",
            defaultTopic = "স্কুল ঘণ্টা বাজার পর ক্লাসরুমে শিক্ষকের মজার পাঠদান এবং আরিয়ান ও মীমের উৎসাহী প্রশ্নোত্তর",
            castProfileIds = mapOf(
                "শিক্ষক" to "bd_teacher",
                "আরিয়ান" to "bd_chele",
                "মীম" to "bd_meye",
                "ভাই" to "bd_bhai",
            ),
            ambienceBed = DramaAmbienceBed.SCHOOL_CAMPUS,
            openingSting = DramaSfxSting.SCHOOL_BELL,
            tone = "Inspiring & Bright",
        ),
        BdStoryVibe(
            id = "grandma_night",
            label = "দাদির রূপকথা",
            defaultTopic = "ঝিঁঝিঁ পোকা ডাকা গ্রামবাংলার রাতে দাদি তার নাতি-নাতনিকে নদীর পাড়ের মায়াবী রূপকথার গল্প বলছেন",
            castProfileIds = mapOf(
                "দাদি" to "bd_dadi",
                "দাদা" to "bd_dada",
                "আরিয়ান" to "bd_chele",
                "মীম" to "bd_meye",
            ),
            ambienceBed = DramaAmbienceBed.NIGHT_CRICKETS,
            openingSting = DramaSfxSting.TRAIN_WHISTLE,
            tone = "Calm & Magical",
        ),
    )

    val sceneArtPresets: List<BdSceneArtPreset> = listOf(
        BdSceneArtPreset(
            id = "bd_village_river",
            label = "গ্রামবাংলা ও নদী",
            prompt = "Golden sunrise over a serene rural Bangladesh village beside a winding river with wooden boats, lush green paddy fields, bamboo groves, soft mist, warm cinematic lighting, painterly ultra-detailed 4k",
        ),
        BdSceneArtPreset(
            id = "bd_monsoon_tin",
            label = "বর্ষার টিনের চাল",
            prompt = "Cozy rural Bangladeshi home verandah during monsoon rain, raindrops streaming off a tin roof onto banana leaves, steaming ceramic teacup on a wooden table, moody teal and amber cinematic light",
        ),
        BdSceneArtPreset(
            id = "bd_courtyard",
            label = "বাড়িঘরের উঠোন",
            prompt = "Warm traditional Bangladeshi courtyard at late afternoon, terracotta accents, mango tree shade, hanging lantern glowing softly, peaceful nostalgic family atmosphere, cinematic digital art",
        ),
        BdSceneArtPreset(
            id = "bd_dhaka_rickshaw",
            label = "ঢাকার রাস্তা ও রিকশা",
            prompt = "Vibrant Dhaka city street at dusk filled with colorful hand-painted cycle rickshaws, warm shop lights, monsoon reflections on wet asphalt, lively cinematic urban photography style",
        ),
        BdSceneArtPreset(
            id = "bd_school_campus",
            label = "স্কুল-কলেজ প্রাঙ্গণ",
            prompt = "Sunny Bangladeshi school and college campus courtyard with a brick red veranda, tall banyan tree, green playground, morning sunlight beams, warm uplifting nostalgic atmosphere",
        ),
        BdSceneArtPreset(
            id = "bd_night_crickets",
            label = "রাতের ঝিঁঝিঁ গ্রাম",
            prompt = "Peaceful moonlit rural Bengal village path lined with coconut palms, warm kerosene lantern glow from a cottage window, tiny fireflies floating over a calm pond, dreamy blue and gold palette",
        ),
    )
}
