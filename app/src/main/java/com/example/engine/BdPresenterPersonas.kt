package com.example.engine

data class BdPresenterPersona(
    val id: String,
    val title: String,
    val bnTitle: String,
    val toneGuide: String,
    val recommendedSettings: String,
    val openingTemplate: String,
    val closingTemplate: String,
)

/**
 * Real-life Bangladeshi presenter & professional human persona library.
 */
object BdPresenterPersonas {
    val all: List<BdPresenterPersona> = listOf(
        BdPresenterPersona(
            id = "news_anchor",
            title = "News Anchor",
            bnTitle = "সংবাদ পাঠক",
            toneGuide = "স্পষ্ট, নিরপেক্ষ, আত্মবিশ্বাসী ও পরিমিত গতি",
            recommendedSettings = "Pitch 0.96x · Speed 1.02x · Warm EQ",
            openingTemplate = "আসসালামু আলাইকুম ও শুভেচ্ছা। আজকের প্রধান খবরের বিস্তারিত নিয়ে আপনাদের সাথে আছি আমি।",
            closingTemplate = "আজকের মতো এ পর্যন্তই। পরবর্তী আপডেটের জন্য আমাদের সাথেই থাকুন। ধন্যবাদ।",
        ),
        BdPresenterPersona(
            id = "documentary",
            title = "Documentary Narrator",
            bnTitle = "ডকুমেন্টারি ন্যারেটর",
            toneGuide = "গভীর, চিন্তাশীল ও সিনেম্যাটিক বিরতিসহ বর্ণনা",
            recommendedSettings = "Pitch 0.90x · Speed 0.92x · Close-Mic Host",
            openingTemplate = "একটি শহরের নীরব গলিগুলোও অনেক ইতিহাস লুকিয়ে রাখে। আজ আমরা সেই অজানা অধ্যায়টাকেই কাছ থেকে দেখব।",
            closingTemplate = "সময় বদলে যায়, কিন্তু মানুষের গল্পগুলো থেকে যায়—আবার দেখা হবে নতুন কোনো অনুসন্ধানে।",
        ),
        BdPresenterPersona(
            id = "educator",
            title = "Teacher / Mentor",
            bnTitle = "শিক্ষক ও প্রশিক্ষক",
            toneGuide = "সহজ, ধৈর্যশীল ও বন্ধুত্বপূর্ণ ব্যাখ্যা",
            recommendedSettings = "Pitch 1.00x · Speed 0.96x · Podcast Clarity",
            openingTemplate = "হ্যালো বন্ধুরা! আজকে আমরা খুব সহজভাবে এবং বাস্তব উদাহরণ দিয়ে একটি গুরুত্বপূর্ণ বিষয় শিখব।",
            closingTemplate = "আশা করি বিষয়টি পরিষ্কার হয়েছে। কোনো প্রশ্ন থাকলে অবশ্যই কমেন্টে জানাবেন!",
        ),
        BdPresenterPersona(
            id = "health_advisor",
            title = "Health Advisor",
            bnTitle = "স্বাস্থ্য পরামর্শদাতা",
            toneGuide = "আশ্বস্তকারী, যত্নশীল ও পরিষ্কার উচ্চারণ",
            recommendedSettings = "Pitch 0.97x · Speed 0.94x · Gentle Noise Gate",
            openingTemplate = "সুস্থ থাকা মানে শুধু ওষুধ নয়—প্রতিদিনের ছোট ছোট অভ্যাসও বড় পরিবর্তন আনে। আজ জানব তেমনই কয়েকটি টিপস।",
            closingTemplate = "যেকোনো গুরুতর সমস্যার ক্ষেত্রে অবশ্যই বিশেষজ্ঞ চিকিৎসকের পরামর্শ নিন। ভালো থাকুন, সুস্থ থাকুন।",
        ),
        BdPresenterPersona(
            id = "travel_vlogger",
            title = "Travel Vlogger",
            bnTitle = "ট্র্যাভেল ভ্লগার",
            toneGuide = "প্রাণবন্ত, উচ্ছ্বসিত ও কাছের বন্ধুর মতো আড্ডা",
            recommendedSettings = "Pitch 1.03x · Speed 1.06x · Village/River Ambience",
            openingTemplate = "চলুন আজকে হারিয়ে যাই সবুজের দেশে! ভোরের কুয়াশা আর গরম চায়ের সাথে আজকের ভ্রমণ শুরু!",
            closingTemplate = "এই জায়গাটার মায়ায় পড়ে গেছি! পরের পর্বে কোথায় যাব—আপনারা কমেন্টে লিখে দিন!",
        ),
        BdPresenterPersona(
            id = "motivational",
            title = "Motivational Speaker",
            bnTitle = "অনুপ্রেরণাদায়ক বক্তা",
            toneGuide = "আবেগঘন, জোরালো ও অনুপ্রেরণাময় বিরতি",
            recommendedSettings = "Pitch 0.94x · Speed 0.95x · Dramatic Pauses",
            openingTemplate = "আপনি কি কখনো ভেবেছেন—আজকের একটি ছোট সিদ্ধান্তই আপনার আগামী পাঁচ বছর বদলে দিতে পারে?",
            closingTemplate = "থেমে থাকবেন না। শুরুটা আজ থেকেই করুন—কারণ আপনার সেরা সময় এখনো সামনে!",
        ),
        BdPresenterPersona(
            id = "literature",
            title = "Literature Reciter",
            bnTitle = "সাহিত্য ও কবিতা পাঠক",
            toneGuide = "কোমল, ছন্দময় ও আন্তরিক অনুভূতি",
            recommendedSettings = "Pitch 0.92x · Speed 0.88x · Monsoon / Night Bed",
            openingTemplate = "বৃষ্টিভেজা এক সন্ধ্যায়, জানালার পাশে বসে যখন পুরোনো ডায়েরির পাতা উল্টাই—তখন সব স্মৃতি জেগে ওঠে।",
            closingTemplate = "শব্দের ভেতরে যদি একটুখানি শান্তি খুঁজে পান, তবেই এই পাঠ সার্থক। শুভ রাত্রি।",
        ),
    )
}
