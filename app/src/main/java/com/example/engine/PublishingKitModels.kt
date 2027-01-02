package com.example.engine

/**
 * Result returned by Firebase AI Logic for YouTube/Reels publishing metadata.
 */
data class PublishingKitResult(
    val titles: List<String>,
    val hookLine: String,
    val description: String,
    val hashtags: List<String>,
    val modelId: String
)

/**
 * Bengali regional dialect targets for 1-tap AI dialogue/script conversion.
 */
enum class BengaliDialect(
    val id: String,
    val label: String,
    val englishHint: String,
    val instruction: String
) {
    OLD_DHAKA(
        id = "old_dhaka",
        label = "পুরান ঢাকা",
        englishHint = "Old Dhaka",
        instruction = "Convert this Bengali script into authentic, warm, playful Old Dhaka (Dhakaiya) colloquial Bengali dialect (e.g. 'হ', 'কইলাম', 'মিয়া', 'বেজায়', 'আরে ভাই'). Keep meaning natural and readable in Bengali script."
    ),
    SYLHETI(
        id = "sylheti",
        label = "সিলেটি",
        englishHint = "Sylheti",
        instruction = "Convert this Bengali script into natural, easily readable Sylheti colloquial Bengali written in standard Bengali script (e.g. 'বালা আছেনি', 'অইছে', 'কইতায়', 'খাইতায়', 'আইবা'). Keep it warm and authentic."
    ),
    CHITTAGONG(
        id = "chittagong",
        label = "চাটগাঁইয়া",
        englishHint = "Chittagonian",
        instruction = "Convert this Bengali script into natural, understandable Chittagonian (Chatgaiya) colloquial Bengali written in Bengali script (e.g. 'কেন আছো', 'আইস্যুম', 'যাইয়ুম', 'ন অইবো', 'ভালো আছোনি'). Keep meaning clear."
    ),
    BARISHAL(
        id = "barishal",
        label = "বরিশাল",
        englishHint = "Barishali",
        instruction = "Convert this Bengali script into lively, expressive Barishal colloquial Bengali written in Bengali script (e.g. 'মোরা', 'হেইয়া', 'আইছি', 'কইছি', 'বেজায়'). Preserve natural emotional flow."
    ),
    NOAKHALI(
        id = "noakhali",
        label = "নোয়াখালী",
        englishHint = "Noakhali",
        instruction = "Convert this Bengali script into authentic, easy-to-read Noakhali colloquial Bengali written in Bengali script (e.g. 'আই', 'আঁর', 'কিয়ারে', 'কইতাম', 'অইবো'). Preserve original tone and story beats."
    ),
    RURAL_VILLAGE(
        id = "rural_village",
        label = "গ্রাম্য কথ্য",
        englishHint = "Rural Village",
        instruction = "Convert this Bengali script into tender, authentic Bangladeshi rural village (Gram-Bangla) spoken Bengali with natural folk expressions, soft pacing, and warm everyday phrasing."
    )
}
