package com.example.engine

data class BdArchetypeProfile(
    val id: String,
    val title: String,
    val roleHint: String,
    val voiceStyle: String,
    val catchphrase: String,
    val sampleLine: String,
)

data class BdRegionalPhrasePack(
    val region: String,
    val dialectNote: String,
    val phrases: List<String>,
)

/**
 * Curated Bangladeshi cartoon character archetypes & regional spoken phrase vault.
 */
object BdDialectPhraseVault {

    val archetypes: List<BdArchetypeProfile> = listOf(
        BdArchetypeProfile(
            id = "dada",
            title = "গ্রামের দাদা",
            roleHint = "জ্ঞানী ও মজার গল্পকার",
            voiceStyle = "গভীর, ধীর, উষ্ণ (Pitch 0.88x · Speed 0.90x)",
            catchphrase = "আরে বাপু, শোন, আমাদের সময় কিন্তু…",
            sampleLine = "দাদা: আরে বাপু, তাড়াহুড়ো কোরো না। চা-টা শেষ করো, আসল গল্পটা তো এখনই শুরু!",
        ),
        BdArchetypeProfile(
            id = "dadi",
            title = "দাদি / নানি",
            roleHint = "স্নেহময়ী ও খুনসুটিপটু",
            voiceStyle = "নরম, মাতৃসুলভ, হাস্যরসাত্মক (Pitch 1.05x · Speed 0.92x)",
            catchphrase = "হায় রে পোলা, মুখে আর কিছু দিলি না!",
            sampleLine = "দাদি: এই রোদে ঘুরলে চলবে? বসো, এক গ্লাস শরবত খেয়ে যাও।",
        ),
        BdArchetypeProfile(
            id = "cha_mama",
            title = "চায়ের দোকানি মামা",
            roleHint = "এলাকার সব খবরের কেন্দ্র",
            voiceStyle = "উচ্ছ্বসিত, চটপটে (Pitch 0.96x · Speed 1.08x)",
            catchphrase = "চিনি কয় চামচ, মামা? কড়া লিকার নাকি মালাই?",
            sampleLine = "চা-মামা: আরে বসো বসো! গরম খবর আছে, এক কাপ কড়া চা দিই, সব বলতাছি!",
        ),
        BdArchetypeProfile(
            id = "rickshaw_bhai",
            title = "রিকশাচালক ভাই",
            roleHint = "বাস্তববাদী, সরল ও রসিক",
            voiceStyle = "খোলা, প্রাণবন্ত (Pitch 0.94x · Speed 1.02x)",
            catchphrase = "ওঠেন মামা, জ্যাম থাকলে গলি দিয়া নিয়া যামু!",
            sampleLine = "রিকশাওয়ালা: ভাই, এই বৃষ্টিতে রাস্তা তো নদীর মতো! সাবধানে বসেন, আমি নিয়া যাইতাছি।",
        ),
        BdArchetypeProfile(
            id = "college_friend",
            title = "কলেজ ছাত্র / বন্ধু",
            roleHint = "আড্ডাবাজ ও কৌতূহলী",
            voiceStyle = "তরুণ, দ্রুত, এক্সপ্রেসিভ (Pitch 1.06x · Speed 1.10x)",
            catchphrase = "দোস্ত, এইটা তো পুরাই সিনেমার মতো হইলো!",
            sampleLine = "আরিয়ান: দোস্ত, বিশ্বাস কর, কাল রাতে ওই পুরোনো বাড়িতে সত্যিই আলো জ্বলতে দেখছি!",
        ),
        BdArchetypeProfile(
            id = "morol",
            title = "গ্রাম্য মোড়ল",
            roleHint = "গম্ভীর কিন্তু মজার স্বভাবের",
            voiceStyle = "ভারী, কর্তৃত্বপরায়ণ (Pitch 0.84x · Speed 0.94x)",
            catchphrase = "শান্ত হও! বিচারটা আমিই করব!",
            sampleLine = "মোড়ল: হুঁ, সবাই চুপ করো। ব্যাপারটা ছোট মনে হইলেও এর পেছনে বড় রহস্য আছে!",
        ),
    )

    val regionalPacks: List<BdRegionalPhrasePack> = listOf(
        BdRegionalPhrasePack(
            region = "পুরান ঢাকা (Dhakaiya)",
            dialectNote = "রসিক, প্রাণবন্ত ও বন্ধুত্বপূর্ণ টান",
            phrases = listOf(
                "কী খবর ভাইজান, আইজকা বড় ব্যস্ত মনে হইতাছে!",
                "টেনশন লইয়েন না, চিল করেন—সব ঠিক হইয়া যাইব!",
                "আরে ধুর মিয়া, এইটা কোনো ব্যাপার হইলো?",
            ),
        ),
        BdRegionalPhrasePack(
            region = "চট্টগ্রাম (Chatgaiya)",
            dialectNote = "দ্রুত ছন্দ ও জোরালো প্রকাশভঙ্গি",
            phrases = listOf(
                "ও ভাই, কি অইয়ে? ইতারা কি কইরগের?",
                "আঁই আগেত্তে কইলাম, ইতা ভালা ন অইব!",
                "চলো, চা খাই আয়ি, গপ্প আছে!",
            ),
        ),
        BdRegionalPhrasePack(
            region = "সিলেট (Sylheti)",
            dialectNote = "সুরেলা ও আন্তরিক উচ্চারণ",
            phrases = listOf(
                "কী অইছে রে ভাই, মাতো না কেনে?",
                "আফনে আইসইন, খুব ভালো লাগছে!",
                "ইতা কথা শুইনা আমার মাথা ঘুইরা গেল!",
            ),
        ),
        BdRegionalPhrasePack(
            region = "নোয়াখালী (Noakhailla)",
            dialectNote = "তীব্র হাস্যরস ও চমৎকার রিদম",
            phrases = listOf(
                "কী হইছে রে বাপ, এত তাড়াহুড়ো ক্যান?",
                "আইচ্ছা, হেইডা তো বুঝলাম, কিন্তু হরের কথা কও!",
                "এত চিন্তা কইরো না, আল্লায় ভরসা রাখো!",
            ),
        ),
        BdRegionalPhrasePack(
            region = "বরিশাল (Barishali)",
            dialectNote = "উষ্ণ, গম্ভীর ও গল্পবলার স্বাদ",
            phrases = listOf(
                "ও মোর আল্লা, এইডা কী দেখলাম!",
                "বইনেন ভাই, লগে লইয়া বসেন—গল্পটা দারুণ!",
                "মোগো এলাকায় আইলে চা না খাইয়া যাইতে পারবেন না!",
            ),
        ),
        BdRegionalPhrasePack(
            region = "উত্তরবঙ্গ (North Bengal)",
            dialectNote = "সরল, মায়াবী ও গ্রামীণ টোন",
            phrases = listOf(
                "কি বাহে, কেমন আছেন? বহুদিন পর দেখা!",
                "চিন্তা করেন না, হামরা মিলিয়া সব সমাধান করমু!",
                "এই সন্ধ্যাবেলা বাড়ি যাওয়া ভালো, বৃষ্টি আসিবার পারে!",
            ),
        ),
    )
}
