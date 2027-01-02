package com.example.engine

import android.content.Context
import androidx.compose.ui.graphics.Color
import org.json.JSONObject

enum class BdOutfit(val label: String, val bnLabel: String, val primaryColor: Long, val accentColor: Long) {
    PANJABI("Panjabi", "পাঞ্জাবি", 0xFFF2ECE1, 0xFF0E7490),
    SAREE("Saree", "শাড়ি", 0xFFC81E4E, 0xFFF59E0B),
    LUNGI_FOTUA("Fotua & Lungi", "ফতুয়া-লুঙ্গি", 0xFF2563EB, 0xFF14B8A6),
    SALWAR_KAMEEZ("Salwar Kameez", "সালোয়ার কামিজ", 0xFF7C3AED, 0xFFF9A8D4),
    SHIRT_TIE("Office Shirt", "অফিস শার্ট", 0xFF334155, 0xFF38BDF8),
    RICKSHAW_GAMCHA("Kurta & Gamcha", "কুর্তা ও গামছা", 0xFF15803D, 0xFFDC2626),
}

enum class BdSkinTone(val label: String, val fillHex: Long, val shadeHex: Long) {
    FAIR_WARM("Light Warm", 0xFFF1C7A2, 0xFFD9A67E),
    GOLDEN_WHEAT("Wheatish", 0xFFDFA878, 0xFFC28959),
    MEDIUM_OLIVE("Golden Brown", 0xFFC48B5A, 0xFFA26E42),
    DEEP_BROWN("Deep Brown", 0xFF915F3B, 0xFF724729),
}

enum class BdHairStyle(val label: String, val colorHex: Long) {
    SHORT_PART("Short Part", 0xFF1B1917),
    WAVY_LONG("Long Wavy", 0xFF1F1A17),
    BRAID_KHOPA("Khopa / Bun", 0xFF1B1917),
    ELDER_SILVER("Elder Silver", 0xFFBFC5CE),
    HIJAB_SCARF("Hijab / Dupatta", 0xFF0F766E),
    CAP_TOPI("White Topi", 0xFFF4F4F5),
}

enum class BdEmotion(val label: String, val bnLabel: String) {
    NEUTRAL("Neutral", "স্বাভাবিক"),
    HAPPY("Happy", "খুশি"),
    LAUGHING("Laughing", "হাসি"),
    SURPRISED("Surprised", "অবাক"),
    ANGRY("Angry", "রাগ"),
    SAD("Sad", "দুঃখ"),
}

enum class BdSceneBackdrop(val label: String, val bnLabel: String) {
    VILLAGE_TIN_HOUSE("Village Home", "গ্রামের বাড়ি"),
    TEA_STALL_TONG("Cha Tong", "চায়ের টং"),
    RIVER_GHAT("River Ghat", "নদীর ঘাট"),
    OLD_DHAKA_LANE("Old Dhaka", "পুরান ঢাকা"),
    PADDY_FIELD("Paddy Field", "ধানক্ষেত"),
    CITY_RICKSHAW_ROAD("City Street", "শহরের রাস্তা"),
}

enum class BdTimeLighting(val label: String, val bnLabel: String) {
    MORNING_MIST("Morning", "সকাল"),
    SUNNY_NOON("Sunny", "দুপুর"),
    MONSOON_RAIN("Rain", "বৃষ্টি"),
    GOLDEN_DUSK("Dusk", "গোধূলি"),
    WARM_NIGHT("Night", "রাত"),
}

data class BdCartoonConfig(
    val name: String = "আরিয়ান",
    val outfit: BdOutfit = BdOutfit.PANJABI,
    val skinTone: BdSkinTone = BdSkinTone.GOLDEN_WHEAT,
    val hairStyle: BdHairStyle = BdHairStyle.SHORT_PART,
    val emotion: BdEmotion = BdEmotion.HAPPY,
    val hasGlasses: Boolean = false,
    val hasTeep: Boolean = false,
    val hasBeard: Boolean = false,
    val hasMustache: Boolean = false,
    val hasGamcha: Boolean = false,
    val backdrop: BdSceneBackdrop = BdSceneBackdrop.TEA_STALL_TONG,
    val lighting: BdTimeLighting = BdTimeLighting.GOLDEN_DUSK,
) {
    fun skinColor() = Color(skinTone.fillHex)
    fun skinShade() = Color(skinTone.shadeHex)
    fun outfitColor() = Color(outfit.primaryColor)
    fun outfitAccent() = Color(outfit.accentColor)
    fun hairColor() = Color(hairStyle.colorHex)
}

object BdCartoonPresets {
    val all: List<BdCartoonConfig> = listOf(
        BdCartoonConfig(
            name = "দাদা (Elder)",
            outfit = BdOutfit.PANJABI,
            skinTone = BdSkinTone.GOLDEN_WHEAT,
            hairStyle = BdHairStyle.CAP_TOPI,
            emotion = BdEmotion.HAPPY,
            hasGlasses = true,
            hasBeard = true,
            hasMustache = true,
            backdrop = BdSceneBackdrop.VILLAGE_TIN_HOUSE,
            lighting = BdTimeLighting.MORNING_MIST,
        ),
        BdCartoonConfig(
            name = "দাদি (Grandma)",
            outfit = BdOutfit.SAREE,
            skinTone = BdSkinTone.FAIR_WARM,
            hairStyle = BdHairStyle.ELDER_SILVER,
            emotion = BdEmotion.HAPPY,
            hasGlasses = true,
            hasTeep = true,
            backdrop = BdSceneBackdrop.VILLAGE_TIN_HOUSE,
            lighting = BdTimeLighting.GOLDEN_DUSK,
        ),
        BdCartoonConfig(
            name = "চা-দোকানি মামা",
            outfit = BdOutfit.LUNGI_FOTUA,
            skinTone = BdSkinTone.MEDIUM_OLIVE,
            hairStyle = BdHairStyle.SHORT_PART,
            emotion = BdEmotion.LAUGHING,
            hasMustache = true,
            hasGamcha = true,
            backdrop = BdSceneBackdrop.TEA_STALL_TONG,
            lighting = BdTimeLighting.GOLDEN_DUSK,
        ),
        BdCartoonConfig(
            name = "মীম (College)",
            outfit = BdOutfit.SALWAR_KAMEEZ,
            skinTone = BdSkinTone.FAIR_WARM,
            hairStyle = BdHairStyle.HIJAB_SCARF,
            emotion = BdEmotion.HAPPY,
            backdrop = BdSceneBackdrop.CITY_RICKSHAW_ROAD,
            lighting = BdTimeLighting.SUNNY_NOON,
        ),
        BdCartoonConfig(
            name = "রিকশাচালক ভাই",
            outfit = BdOutfit.RICKSHAW_GAMCHA,
            skinTone = BdSkinTone.DEEP_BROWN,
            hairStyle = BdHairStyle.SHORT_PART,
            emotion = BdEmotion.NEUTRAL,
            hasGamcha = true,
            backdrop = BdSceneBackdrop.OLD_DHAKA_LANE,
            lighting = BdTimeLighting.MONSOON_RAIN,
        ),
        BdCartoonConfig(
            name = "রাফি (Office)",
            outfit = BdOutfit.SHIRT_TIE,
            skinTone = BdSkinTone.GOLDEN_WHEAT,
            hairStyle = BdHairStyle.SHORT_PART,
            emotion = BdEmotion.SURPRISED,
            hasGlasses = true,
            backdrop = BdSceneBackdrop.CITY_RICKSHAW_ROAD,
            lighting = BdTimeLighting.WARM_NIGHT,
        ),
    )
}

object BdCartoonStore {
    private const val PREFS = "bd_cartoon_prefs"
    private const val KEY = "bd_cartoon_config_v1"

    fun save(context: Context, cfg: BdCartoonConfig) {
        val obj = JSONObject().apply {
            put("name", cfg.name)
            put("outfit", cfg.outfit.name)
            put("skinTone", cfg.skinTone.name)
            put("hairStyle", cfg.hairStyle.name)
            put("emotion", cfg.emotion.name)
            put("hasGlasses", cfg.hasGlasses)
            put("hasTeep", cfg.hasTeep)
            put("hasBeard", cfg.hasBeard)
            put("hasMustache", cfg.hasMustache)
            put("hasGamcha", cfg.hasGamcha)
            put("backdrop", cfg.backdrop.name)
            put("lighting", cfg.lighting.name)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, obj.toString()).apply()
    }

    fun load(context: Context): BdCartoonConfig {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return BdCartoonPresets.all.first()
        return runCatching {
            val o = JSONObject(raw)
            BdCartoonConfig(
                name = o.optString("name", "আরিয়ান"),
                outfit = BdOutfit.entries.firstOrNull { it.name == o.optString("outfit") } ?: BdOutfit.PANJABI,
                skinTone = BdSkinTone.entries.firstOrNull { it.name == o.optString("skinTone") } ?: BdSkinTone.GOLDEN_WHEAT,
                hairStyle = BdHairStyle.entries.firstOrNull { it.name == o.optString("hairStyle") } ?: BdHairStyle.SHORT_PART,
                emotion = BdEmotion.entries.firstOrNull { it.name == o.optString("emotion") } ?: BdEmotion.HAPPY,
                hasGlasses = o.optBoolean("hasGlasses", false),
                hasTeep = o.optBoolean("hasTeep", false),
                hasBeard = o.optBoolean("hasBeard", false),
                hasMustache = o.optBoolean("hasMustache", false),
                hasGamcha = o.optBoolean("hasGamcha", false),
                backdrop = BdSceneBackdrop.entries.firstOrNull { it.name == o.optString("backdrop") } ?: BdSceneBackdrop.TEA_STALL_TONG,
                lighting = BdTimeLighting.entries.firstOrNull { it.name == o.optString("lighting") } ?: BdTimeLighting.GOLDEN_DUSK,
            )
        }.getOrDefault(BdCartoonPresets.all.first())
    }
}
