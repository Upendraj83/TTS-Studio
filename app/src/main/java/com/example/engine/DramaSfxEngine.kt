package com.example.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** Procedural looping ambient sound beds for storytelling, Bangladesh scenes, and AI drama. */
enum class DramaAmbienceBed(
    val id: String,
    val label: String,
    val subtitle: String,
    val category: String = "Drama",
) {
    NONE("none", "Off", "No ambient bed", "All"),
    // ---- প্রাকৃতিক দৃশ্য (Nature & Village) ----
    VILLAGE_MORNING("village_morning", "গ্রাম্য সকাল · Birds", "Morning breeze & chirping village birds", "Nature"),
    NIGHT_CRICKETS("night_crickets", "ঝিঁঝিঁ পোকা · Night", "Rural night crickets & soft evening air", "Nature"),
    RIVER_BOAT("river_boat", "নদী ও ঢেউ · River", "Gentle Bengal river waves & soft oar sway", "Nature"),
    MONSOON_TIN_ROOF("monsoon_tin_roof", "টিনের চালে বৃষ্টি · Rain", "Monsoon rain pattering on a tin roof", "Nature"),
    // ---- বাড়িঘর (Home & Courtyard) ----
    HOME_COURTYARD("home_courtyard", "বাড়িঘর · Home Room", "Ceiling fan hum, soft clock tick & home tone", "Home"),
    HOME_KITCHEN("home_kitchen", "রান্নাঘর · Courtyard", "Gentle kettle simmer & warm household air", "Home"),
    // ---- রাস্তাঘাট (Streets, Traffic & Bazar) ----
    CITY_STREET("city_street", "রাস্তাঘাট · Dhaka Road", "City traffic hum & distant rickshaw bells", "Street"),
    VILLAGE_BAZAR("village_bazar", "হাট-বাজার · Crowd", "Warm bustling bazar murmur & ambient life", "Street"),
    // ---- স্কুল-কলেজ (School & College) ----
    SCHOOL_CAMPUS("school_campus", "স্কুল-কলেজ · Campus", "Lively courtyard murmur & classroom buzz", "School"),
    CRICKET_FIELD("cricket_field", "খেলার মাঠ · Cricket", "Open field breeze, cheering crowd & soft bat thuds", "School"),
    // ---- উৎসব (Festival) ----
    VILLAGE_MELA("village_mela", "গ্রাম্য মেলা · Fair", "Festive mela crowd, rhythmic dhol & distant flute", "Festival"),
    // ---- গভীর রাত ও সন্ধ্যা (Night & Evening) ----
    DEEP_NIGHT_OWL("deep_night_owl", "গভীর রাত ও পেঁচা · Night", "Quiet midnight air, soft crickets & distant owl", "Nature"),
    EVENING_DHAKA("evening_dhaka", "সন্ধ্যার ঢাকা · Dusk", "Warm twilight city hum, rickshaw bells & chatter", "Street"),
    // ---- AI Drama & Classic ----
    NIGHT_RAIN("night_rain", "Night Rain", "Soft rain & distant roof drops", "Drama"),
    DARK_DRONE("dark_drone", "Dark Drone", "Brooding low thriller tension pad", "Drama"),
    STORM_WIND("storm_wind", "Storm Wind", "Slow sweeping midnight gale", "Drama"),
    TENSE_PULSE("tense_pulse", "Tense Pulse", "Subtle heartbeat suspense bed", "Drama"),
    SOFT_ROOM("soft_room", "Warm Room", "Gentle studio room-tone ambience", "Home");

    companion object {
        fun fromId(raw: String?): DramaAmbienceBed =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: NONE
    }
}

/** Procedural cinematic & Bangladesh environment SFX stings overlaid on scenes or turns. */
enum class DramaSfxSting(
    val id: String,
    val label: String,
    val durationSec: Float,
    val category: String = "Drama",
) {
    NONE("none", "No SFX", 0f, "All"),
    // ---- প্রকৃতি ও গ্রাম ----
    BIRD_CHIRP("bird_chirp", "পাখির ডাক · Koel", 2.4f, "Nature"),
    OWL_HOOT("owl_hoot", "পেঁচার ডাক · Owl", 2.4f, "Nature"),
    // ---- উৎসব (Festival) ----
    DHOL_BEAT("dhol_beat", "ঢোলের বাদ্য · Dhol", 2.2f, "Festival"),
    // ---- বাড়িঘর ----
    TEA_CUP_CLINK("tea_cup_clink", "চায়ের কাপ · Tea", 1.2f, "Home"),
    DOOR_KNOCK("door_knock", "দরজায় টোকা · Knock", 1.6f, "Home"),
    // ---- রাস্তাঘাট ----
    RICKSHAW_BELL("rickshaw_bell", "রিকশার বেল · Bell", 1.8f, "Street"),
    TRAFFIC_HORN("traffic_horn", "গাড়ির হর্ন · Horn", 1.6f, "Street"),
    TRAIN_WHISTLE("train_whistle", "ট্রেনের বাঁশি · Train", 3.4f, "Street"),
    // ---- স্কুল-কলেজ ----
    SCHOOL_BELL("school_bell", "স্কুল ঘণ্টা · Bell", 2.8f, "School"),
    CLASSROOM_APPLAUSE("classroom_applause", "হাততালি · Applause", 2.2f, "School"),
    // ---- AI Drama & Classic ----
    DRAMATIC_HIT("dramatic_hit", "Boom Hit", 2.2f, "Drama"),
    THUNDER("thunder", "Thunder", 3.6f, "Drama"),
    SUSPENSE_RISER("suspense_riser", "Riser", 2.8f, "Drama"),
    DOOR_CREAK("door_creak", "Door Creak", 1.8f, "Drama"),
    EERIE_CHIME("eerie_chime", "Eerie Chime", 2.6f, "Drama"),
    FOOTSTEPS("footsteps", "Footsteps", 2.6f, "Drama"),
    SIREN("siren", "Distant Siren", 3.4f, "Drama"),
    HEARTBEAT_SINGLE("heartbeat", "Heartbeat", 2.2f, "Drama");

    companion object {
        fun fromId(raw: String?): DramaSfxSting =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: NONE
    }
}

/**
 * Pure Kotlin procedural synthesizer for offline Bangladesh environment beds,
 * AI Drama ambience, and SFX stings. Generates clean 16-bit mono PCM waveforms
 * with zero external asset downloads.
 */
object DramaSfxEngine {

    private const val SAMPLE_RATE = 24_000

    /** Synthesize a seamless-friendly 12-second looping ambient bed PCM buffer. */
    fun generateAmbienceBed(bed: DramaAmbienceBed, durationSec: Float = 12f): WavPcmData {
        if (bed == DramaAmbienceBed.NONE) return WavPcmData(SAMPLE_RATE, ShortArray(0))
        val count = (SAMPLE_RATE * durationSec).roundToInt().coerceAtLeast(SAMPLE_RATE)
        val buf = DoubleArray(count)
        val rng = Random(bed.ordinal * 997 + 17)

        when (bed) {
            DramaAmbienceBed.NONE -> Unit

            DramaAmbienceBed.VILLAGE_MORNING -> {
                // Soft bamboo-grove morning breeze + melodic birdsong chirps
                var lp1 = 0.0
                var lp2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.965 * lp1 + 0.035 * white
                    lp2 = 0.985 * lp2 + 0.015 * lp1
                    val breeze = 0.65 + 0.35 * sin(2.0 * PI * 0.16 * t)
                    buf[i] = lp2 * 0.55 * breeze
                }
                // Scatter bright morning bird chirps
                var idx = rng.nextInt(4_000, 14_000)
                while (idx < count - 9_000) {
                    val chirps = rng.nextInt(1, 4)
                    val baseFreq = rng.nextDouble(1850.0, 3200.0)
                    for (c in 0 until chirps) {
                        val start = idx + c * rng.nextInt(2_400, 4_200)
                        val len = rng.nextInt(1_600, 3_200)
                        if (start + len >= count) break
                        var phase = 0.0
                        val amp = rng.nextDouble(0.08, 0.18)
                        for (k in 0 until len) {
                            val frac = k.toDouble() / len
                            val freq = baseFreq * (1.0 + 0.28 * sin(PI * frac) - 0.12 * frac)
                            phase += 2.0 * PI * freq / SAMPLE_RATE
                            val env = sin(PI * frac).pow(1.4)
                            buf[start + k] += sin(phase) * env * amp
                        }
                    }
                    idx += rng.nextInt(22_000, 56_000)
                }
            }

            DramaAmbienceBed.NIGHT_CRICKETS -> {
                // Layered rhythmic rural night crickets (ঝিঁঝিঁ পোকা) + soft night air
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.97 * lp + 0.03 * white
                    val c1Pulse = ((sin(2.0 * PI * 1.45 * t) + 1.0) * 0.5).pow(3.0)
                    val c1Mod = (sin(2.0 * PI * 32.0 * t) + 1.0) * 0.5
                    val cricket1 = sin(2.0 * PI * 4250.0 * t) * c1Pulse * c1Mod * 0.11
                    val c2Pulse = ((sin(2.0 * PI * 1.08 * t + 1.7) + 1.0) * 0.5).pow(3.5)
                    val c2Mod = (sin(2.0 * PI * 26.0 * t) + 1.0) * 0.5
                    val cricket2 = sin(2.0 * PI * 4980.0 * t) * c2Pulse * c2Mod * 0.08
                    val hum = sin(2.0 * PI * 3650.0 * t) * (0.5 + 0.5 * sin(2.0 * PI * 0.35 * t)) * 0.03
                    buf[i] = lp * 0.18 + cricket1 + cricket2 + hum
                }
            }

            DramaAmbienceBed.RIVER_BOAT -> {
                // Lapping Bengal river waves + occasional soft bamboo oar splash
                var lp1 = 0.0
                var lp2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.94 * lp1 + 0.06 * white
                    lp2 = 0.98 * lp2 + 0.02 * lp1
                    val wave1 = 0.50 + 0.50 * sin(2.0 * PI * 0.22 * t)
                    val wave2 = 0.55 + 0.45 * sin(2.0 * PI * 0.41 * t + 1.3)
                    val lap = (lp1 - lp2) * wave1 * 0.65 + lp2 * wave2 * 0.95
                    buf[i] = lap * 0.46
                }
                // Gentle oar sweeps every ~3.5 seconds
                var oar = (SAMPLE_RATE * 1.2).roundToInt()
                while (oar < count - SAMPLE_RATE) {
                    val len = (SAMPLE_RATE * 0.65).roundToInt()
                    var olp = 0.0
                    for (k in 0 until len) {
                        val frac = k.toDouble() / len
                        val w = rng.nextDouble() * 2.0 - 1.0
                        olp = 0.88 * olp + 0.12 * w
                        val env = sin(PI * frac).pow(1.6)
                        buf[oar + k] += olp * env * 0.14
                    }
                    oar += (SAMPLE_RATE * rng.nextDouble(2.9, 4.1)).roundToInt()
                }
            }

            DramaAmbienceBed.MONSOON_TIN_ROOF -> {
                // Rich monsoon downpour on corrugated tin roof with bright metallic droplet hits
                var b0 = 0.0
                var b1 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    b0 = 0.96 * b0 + 0.04 * white
                    b1 = 0.99 * b1 + 0.01 * b0
                    val sway = 0.82 + 0.18 * sin(2.0 * PI * 0.19 * t)
                    buf[i] = (b0 * 0.42 + b1 * 0.55 + white * 0.10) * sway * 0.48
                }
                // Crisp tin-roof patter transients
                var drop = rng.nextInt(150, 700)
                while (drop < count - 260) {
                    val f = rng.nextDouble(950.0, 2600.0)
                    val len = rng.nextInt(90, 220)
                    val amp = rng.nextDouble(0.06, 0.15)
                    for (k in 0 until len) {
                        val env = exp(-k / (len * 0.24))
                        buf[drop + k] += (sin(2.0 * PI * f * k / SAMPLE_RATE) * 0.65 +
                            sin(2.0 * PI * f * 1.47 * k / SAMPLE_RATE) * 0.35) * env * amp
                    }
                    drop += rng.nextInt(260, 1150)
                }
            }

            DramaAmbienceBed.HOME_COURTYARD -> {
                // Warm Bangladeshi home room tone: gentle ceiling fan hum + steady wall clock tick
                var lp = 0.0
                val tickPeriod = SAMPLE_RATE // 1 tick per second
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.95 * lp + 0.05 * white
                    val fanBlade = 0.82 + 0.18 * sin(2.0 * PI * 4.2 * t)
                    val fanHum = (sin(2.0 * PI * 98.0 * t) * 0.07 + lp * 0.30) * fanBlade
                    val posInSec = i % tickPeriod
                    val tick = if (posInSec < 900) {
                        val f = if ((i / tickPeriod) % 2 == 0) 1420.0 else 1180.0
                        sin(2.0 * PI * f * posInSec / SAMPLE_RATE) * exp(-posInSec / 110.0) * 0.14
                    } else 0.0
                    buf[i] = fanHum + tick
                }
            }

            DramaAmbienceBed.HOME_KITCHEN -> {
                // Warm cozy tea-kettle simmer & soft domestic room air
                var b0 = 0.0
                var b1 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    b0 = 0.92 * b0 + 0.08 * white
                    b1 = 0.985 * b1 + 0.015 * b0
                    val simmer = 0.72 + 0.28 * sin(2.0 * PI * 0.55 * t)
                    buf[i] = b1 * 0.45 + (b0 - b1) * 0.22 * simmer
                }
                var bubble = rng.nextInt(400, 1800)
                while (bubble < count - 500) {
                    val len = rng.nextInt(220, 480)
                    val f0 = rng.nextDouble(420.0, 920.0)
                    var phase = 0.0
                    val amp = rng.nextDouble(0.05, 0.11)
                    for (k in 0 until len) {
                        val frac = k.toDouble() / len
                        val freq = f0 * (1.0 + 0.85 * frac)
                        phase += 2.0 * PI * freq / SAMPLE_RATE
                        buf[bubble + k] += sin(phase) * sin(PI * frac) * amp
                    }
                    bubble += rng.nextInt(1_400, 4_200)
                }
            }

            DramaAmbienceBed.CITY_STREET -> {
                // Dhaka urban road hum: rolling traffic rumble + passing vehicle sweeps + soft rickshaw bell
                var lp1 = 0.0
                var lp2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.96 * lp1 + 0.04 * white
                    lp2 = 0.988 * lp2 + 0.012 * lp1
                    val rumble = sin(2.0 * PI * 64.0 * t) * 0.05 + sin(2.0 * PI * 96.0 * t) * 0.03
                    val pass = 0.60 + 0.40 * ((sin(2.0 * PI * 0.24 * t) + 1.0) * 0.5)
                    val pass2 = 0.70 + 0.30 * ((sin(2.0 * PI * 0.11 * t + 2.1) + 1.0) * 0.5)
                    buf[i] = (lp2 * 1.15 + lp1 * 0.22 + rumble) * pass * pass2
                }
                // Distant gentle rickshaw bell pings
                val bellTimes = doubleArrayOf(2.4, 7.6)
                for (bt in bellTimes) {
                    val start = (bt * SAMPLE_RATE).roundToInt()
                    for (ring in 0 until 2) {
                        val rs = start + ring * (SAMPLE_RATE * 0.18).roundToInt()
                        val rLen = (SAMPLE_RATE * 0.42).roundToInt()
                        if (rs + rLen >= count) continue
                        for (k in 0 until rLen) {
                            val kt = k.toDouble() / SAMPLE_RATE
                            val env = exp(-kt * 11.0)
                            buf[rs + k] += (sin(2.0 * PI * 2420.0 * kt) * 0.10 +
                                sin(2.0 * PI * 3640.0 * kt) * 0.06) * env
                        }
                    }
                }
            }

            DramaAmbienceBed.VILLAGE_BAZAR -> {
                // Warm bustling rural bazar: modulated band-passed crowd murmur + light rhythmic hum
                var lp1 = 0.0
                var lp2 = 0.0
                var hp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.90 * lp1 + 0.10 * white
                    lp2 = 0.96 * lp2 + 0.04 * lp1
                    val band = lp1 - lp2
                    hp = 0.85 * hp + 0.15 * band
                    val chatter = 0.52 +
                        0.22 * sin(2.0 * PI * 2.7 * t) +
                        0.16 * sin(2.0 * PI * 4.3 * t + 0.9) +
                        0.10 * sin(2.0 * PI * 0.45 * t)
                    val formant = sin(2.0 * PI * (310.0 + 90.0 * sin(2.0 * PI * 1.1 * t)) * t) * 0.03
                    buf[i] = hp * chatter * 1.8 + lp2 * 0.38 + formant
                }
            }

            DramaAmbienceBed.SCHOOL_CAMPUS -> {
                // Warm school/college courtyard murmur with gentle airy hall resonance
                var lp1 = 0.0
                var lp2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.92 * lp1 + 0.08 * white
                    lp2 = 0.975 * lp2 + 0.025 * lp1
                    val band = lp1 - lp2
                    val wave = 0.55 +
                        0.20 * sin(2.0 * PI * 1.9 * t) +
                        0.15 * sin(2.0 * PI * 3.1 * t + 1.4) +
                        0.10 * sin(2.0 * PI * 0.28 * t)
                    buf[i] = (band * wave * 1.45) + (lp2 * 0.28)
                }
                // Subtle distant classroom bell chime once per loop
                val bellStart = (SAMPLE_RATE * 5.2).roundToInt()
                val bellLen = (SAMPLE_RATE * 0.9).roundToInt()
                if (bellStart + bellLen < count) {
                    for (k in 0 until bellLen) {
                        val kt = k.toDouble() / SAMPLE_RATE
                        val env = exp(-kt * 4.2) * (1.0 - exp(-kt * 120.0))
                        buf[bellStart + k] += (sin(2.0 * PI * 1180.0 * kt) * 0.08 +
                            sin(2.0 * PI * 2360.0 * kt) * 0.03) * env
                    }
                }
            }

            DramaAmbienceBed.CRICKET_FIELD -> {
                // Open field breeze + warm cheering crowd waves + crisp wooden bat knocks
                var lp1 = 0.0
                var lp2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.91 * lp1 + 0.09 * white
                    lp2 = 0.98 * lp2 + 0.02 * lp1
                    val cheerWave = 0.45 + 0.35 * ((sin(2.0 * PI * 0.27 * t) + 1.0) * 0.5) +
                        0.20 * ((sin(2.0 * PI * 0.63 * t + 1.2) + 1.0) * 0.5)
                    buf[i] = (lp1 - lp2) * cheerWave * 1.15 + lp2 * 0.42
                }
                val batTimes = doubleArrayOf(2.1, 6.4, 9.8)
                for (bt in batTimes) {
                    val start = (bt * SAMPLE_RATE).roundToInt()
                    val len = (SAMPLE_RATE * 0.14).roundToInt()
                    if (start + len >= count) continue
                    for (k in 0 until len) {
                        val kt = k.toDouble() / SAMPLE_RATE
                        val env = exp(-kt * 42.0)
                        val wood = sin(2.0 * PI * 680.0 * kt) * 0.32 + sin(2.0 * PI * 240.0 * kt) * 0.24
                        buf[start + k] += wood * env
                    }
                }
            }

            DramaAmbienceBed.VILLAGE_MELA -> {
                // Festive fair crowd murmur + gentle rhythmic dhol pulse + soft folk flute motif
                var lp1 = 0.0
                var lp2 = 0.0
                val dholStep = (SAMPLE_RATE * 0.58).roundToInt()
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.90 * lp1 + 0.10 * white
                    lp2 = 0.97 * lp2 + 0.03 * lp1
                    val crowd = (lp1 - lp2) * (0.58 + 0.25 * sin(2.0 * PI * 2.2 * t) + 0.17 * sin(2.0 * PI * 3.7 * t)) * 1.35
                    val dPos = i % dholStep
                    val dt = dPos.toDouble() / SAMPLE_RATE
                    val dhol = if (dt < 0.25) {
                        val accent = if ((i / dholStep) % 2 == 0) 0.14 else 0.09
                        sin(2.0 * PI * (78.0 + 42.0 * exp(-dt * 24.0)) * dt) * exp(-dt * 14.0) * accent
                    } else 0.0
                    val flutePhase = (t % 4.0)
                    val fluteFreq = when {
                        flutePhase < 1.0 -> 587.33
                        flutePhase < 2.0 -> 659.25
                        flutePhase < 3.0 -> 783.99
                        else -> 659.25
                    }
                    val fluteEnv = sin(PI * (flutePhase % 1.0)).pow(1.4) * 0.045
                    val flute = sin(2.0 * PI * fluteFreq * t * (1.0 + 0.005 * sin(2.0 * PI * 5.0 * t))) * fluteEnv
                    buf[i] = crowd + lp2 * 0.28 + dhol + flute
                }
            }

            DramaAmbienceBed.DEEP_NIGHT_OWL -> {
                // Still midnight air + sparse soft crickets + distant two-note owl hoots
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.98 * lp + 0.02 * white
                    val cPulse = ((sin(2.0 * PI * 0.85 * t) + 1.0) * 0.5).pow(4.0)
                    val cricket = sin(2.0 * PI * 4050.0 * t) * ((sin(2.0 * PI * 22.0 * t) + 1.0) * 0.5) * cPulse * 0.06
                    buf[i] = lp * 0.24 + cricket
                }
                val hootSets = listOf(1.8 to 420.0, 7.2 to 395.0)
                for ((startSec, f0) in hootSets) {
                    val notes = listOf(0.0 to 0.42, 0.62 to 0.65)
                    for ((offset, dur) in notes) {
                        val s = ((startSec + offset) * SAMPLE_RATE).roundToInt()
                        val len = (dur * SAMPLE_RATE).roundToInt()
                        if (s + len >= count) continue
                        var ph = 0.0
                        for (k in 0 until len) {
                            val frac = k.toDouble() / len
                            val freq = f0 * (1.0 - 0.06 * frac)
                            ph += 2.0 * PI * freq / SAMPLE_RATE
                            val env = sin(PI * frac).pow(1.3)
                            buf[s + k] += (sin(ph) + 0.12 * sin(ph * 2.0)) * env * 0.14
                        }
                    }
                }
            }

            DramaAmbienceBed.EVENING_DHAKA -> {
                // Warm twilight city murmur + smooth passing traffic + soft distant rickshaw chime
                var lp1 = 0.0
                var lp2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.955 * lp1 + 0.045 * white
                    lp2 = 0.986 * lp2 + 0.014 * lp1
                    val hum = sin(2.0 * PI * 72.0 * t) * 0.04 + (lp1 - lp2) * 0.55 * (0.65 + 0.35 * sin(2.0 * PI * 1.4 * t))
                    val swell = 0.72 + 0.28 * sin(2.0 * PI * 0.18 * t)
                    buf[i] = (lp2 * 0.95 + hum) * swell
                }
                val bellAt = (SAMPLE_RATE * 3.8).roundToInt()
                for (ring in 0 until 2) {
                    val rs = bellAt + ring * (SAMPLE_RATE * 0.19).roundToInt()
                    val rLen = (SAMPLE_RATE * 0.45).roundToInt()
                    if (rs + rLen >= count) continue
                    for (k in 0 until rLen) {
                        val kt = k.toDouble() / SAMPLE_RATE
                        val env = exp(-kt * 10.0)
                        buf[rs + k] += (sin(2.0 * PI * 2280.0 * kt) * 0.09 + sin(2.0 * PI * 3420.0 * kt) * 0.05) * env
                    }
                }
            }

            DramaAmbienceBed.NIGHT_RAIN -> {
                // Filtered pink-ish hiss + gentle random droplet plinks
                var b0 = 0.0
                var b1 = 0.0
                var b2 = 0.0
                for (i in 0 until count) {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    b0 = 0.997 * b0 + white * 0.029
                    b1 = 0.985 * b1 + white * 0.032
                    b2 = 0.950 * b2 + white * 0.048
                    val sway = 0.85 + 0.15 * sin(2.0 * PI * i / count * 2.0)
                    buf[i] = (b0 + b1 + b2 + white * 0.06) * 0.36 * sway
                }
                // Scatter subtle raindrop transients
                var dropIdx = rng.nextInt(300, 1400)
                while (dropIdx < count - 200) {
                    val f = rng.nextDouble(1200.0, 2900.0)
                    val len = rng.nextInt(80, 180)
                    val amp = rng.nextDouble(0.03, 0.09)
                    for (k in 0 until len) {
                        val env = exp(-k / (len * 0.25))
                        buf[dropIdx + k] += sin(2.0 * PI * f * k / SAMPLE_RATE) * env * amp
                    }
                    dropIdx += rng.nextInt(700, 3200)
                }
            }

            DramaAmbienceBed.DARK_DRONE -> {
                // Detuned low cello/synth fifths (D2 = 73.4 Hz, A2 = 110 Hz) with slow breathing LFO
                val f1 = 73.42
                val f2 = 73.85
                val f3 = 110.00
                val f4 = 146.83
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val lfo = 0.62 + 0.38 * sin(2.0 * PI * 0.12 * t)
                    val swell = 0.80 + 0.20 * sin(2.0 * PI * 0.21 * t + 1.1)
                    val s =
                        0.40 * sin(2.0 * PI * f1 * t) +
                            0.28 * sin(2.0 * PI * f2 * t) +
                            0.20 * sin(2.0 * PI * f3 * t) * lfo +
                            0.10 * sin(2.0 * PI * f4 * t) * (1.0 - lfo * 0.5)
                    buf[i] = tanh(s * 1.15) * 0.42 * swell
                }
            }

            DramaAmbienceBed.STORM_WIND -> {
                // Resonant sweeping bandpass noise simulating distant howling wind
                var y1 = 0.0
                var y2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    val fc = 220.0 + 180.0 * sin(2.0 * PI * 0.14 * t) + 70.0 * sin(2.0 * PI * 0.31 * t)
                    val alpha = (2.0 * PI * fc / SAMPLE_RATE).coerceIn(0.01, 0.35)
                    y1 += alpha * (white - y1)
                    y2 += alpha * (y1 - y2)
                    val gust = 0.48 + 0.52 * ((sin(2.0 * PI * 0.17 * t) + 1.0) * 0.5)
                    buf[i] = (y1 - y2) * 1.45 * gust
                }
            }

            DramaAmbienceBed.TENSE_PULSE -> {
                // Slow cinematic heartbeat pulse at ~64 BPM with warm low sub drone
                val beatPeriod = (SAMPLE_RATE * 0.94).roundToInt()
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val phase = i % beatPeriod
                    val beat1 = beatEnv(phase.toDouble() / SAMPLE_RATE, 0.00, 0.055)
                    val beat2 = beatEnv(phase.toDouble() / SAMPLE_RATE, 0.22, 0.048) * 0.72
                    val sub = sin(2.0 * PI * 58.0 * t)
                    val drone = 0.12 * sin(2.0 * PI * 82.4 * t) * (0.7 + 0.3 * sin(2.0 * PI * 0.2 * t))
                    buf[i] = tanh((sub * (beat1 + beat2) * 0.75 + drone) * 1.2) * 0.55
                }
            }

            DramaAmbienceBed.SOFT_ROOM -> {
                // Warm low-level studio room tone with subtle analog air
                var lp = 0.0
                for (i in 0 until count) {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.94 * lp + 0.06 * white
                    buf[i] = lp * 0.16 + white * 0.008
                }
            }
        }

        // Crossfade head & tail for seamless loop wrap
        val fade = (SAMPLE_RATE * 0.35).roundToInt().coerceAtMost(count / 6)
        for (i in 0 until fade) {
            val g = i.toDouble() / fade
            val tailIdx = count - fade + i
            val blended = buf[tailIdx] * (1.0 - g) + buf[i] * g
            buf[i] = blended
            buf[tailIdx] = blended
        }

        return normalizeToPcm(buf, peakTarget = 0.65)
    }

    /** Synthesize a single cinematic or environment SFX sting PCM buffer. */
    fun generateSting(sting: DramaSfxSting): WavPcmData {
        if (sting == DramaSfxSting.NONE) return WavPcmData(SAMPLE_RATE, ShortArray(0))
        val count = (SAMPLE_RATE * sting.durationSec).roundToInt().coerceAtLeast(SAMPLE_RATE / 2)
        val buf = DoubleArray(count)
        val rng = Random(sting.ordinal * 313 + 7)

        when (sting) {
            DramaSfxSting.NONE -> Unit

            DramaSfxSting.BIRD_CHIRP -> {
                // Melodic koel-inspired ascending morning bird call motif
                val notes = listOf(Triple(0.10, 0.34, 1520.0), Triple(0.62, 0.38, 1780.0), Triple(1.22, 0.44, 2040.0))
                for ((startSec, durSec, baseFreq) in notes) {
                    val start = (startSec * SAMPLE_RATE).roundToInt()
                    val len = (durSec * SAMPLE_RATE).roundToInt()
                    var phase = 0.0
                    for (k in 0 until len) {
                        if (start + k >= count) break
                        val frac = k.toDouble() / len
                        val freq = baseFreq * (0.94 + 0.18 * sin(PI * frac))
                        phase += 2.0 * PI * freq / SAMPLE_RATE
                        val env = sin(PI * frac).pow(1.2)
                        buf[start + k] += (sin(phase) * 0.85 + sin(phase * 2.0) * 0.15) * env * 0.72
                    }
                }
            }

            DramaSfxSting.OWL_HOOT -> {
                // Resonant midnight owl double-hoot echoing gently
                val notes = listOf(Triple(0.16, 0.52, 435.0), Triple(0.92, 0.95, 398.0))
                for ((startSec, durSec, f0) in notes) {
                    val start = (startSec * SAMPLE_RATE).roundToInt()
                    val len = (durSec * SAMPLE_RATE).roundToInt()
                    var ph = 0.0
                    for (k in 0 until len) {
                        if (start + k >= count) break
                        val frac = k.toDouble() / len
                        val freq = f0 * (1.0 + 0.03 * sin(PI * frac) - 0.08 * frac)
                        ph += 2.0 * PI * freq / SAMPLE_RATE
                        val env = sin(PI * frac).pow(1.25)
                        buf[start + k] += (sin(ph) * 0.85 + sin(ph * 2.0) * 0.12) * env * 0.72
                    }
                }
            }

            DramaSfxSting.DHOL_BEAT -> {
                // Festive Bengali dhol pattern (ঢাক/ঢোল) — resonant low boom + crisp slap transients
                val hits = listOf(
                    Triple(0.06, 92.0, 0.95),
                    Triple(0.38, 128.0, 0.65),
                    Triple(0.64, 88.0, 0.88),
                    Triple(0.96, 134.0, 0.72),
                    Triple(1.22, 86.0, 1.00),
                    Triple(1.56, 140.0, 0.78),
                )
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.86 * lp + 0.14 * white
                    var sum = 0.0
                    for ((st, f0, amp) in hits) {
                        val dt = t - st
                        if (dt in 0.0..0.38) {
                            val freq = f0 + 58.0 * exp(-dt * 28.0)
                            val skin = sin(2.0 * PI * freq * dt) * exp(-dt * 11.5)
                            val slap = lp * exp(-dt * 42.0) * 0.42
                            sum += (skin * 0.88 + slap) * amp
                        }
                    }
                    buf[i] = tanh(sum * 1.32)
                }
            }

            DramaSfxSting.TEA_CUP_CLINK -> {
                // Delicate porcelain teacup & saucer clink for cozy home scenes
                val strikes = doubleArrayOf(0.08, 0.34)
                for ((idx, st) in strikes.withIndex()) {
                    val start = (st * SAMPLE_RATE).roundToInt()
                    val amp = if (idx == 0) 0.90 else 0.55
                    val partials = doubleArrayOf(2180.0, 3490.0, 4820.0, 6120.0)
                    val decays = doubleArrayOf(14.0, 22.0, 28.0, 36.0)
                    for (k in 0 until (SAMPLE_RATE * 0.48).roundToInt()) {
                        if (start + k >= count) break
                        val kt = k.toDouble() / SAMPLE_RATE
                        var sum = 0.0
                        for (p in partials.indices) {
                            sum += sin(2.0 * PI * partials[p] * kt) * exp(-kt * decays[p]) * (0.5 / (p + 1))
                        }
                        buf[start + k] += sum * amp
                    }
                }
            }

            DramaSfxSting.DOOR_KNOCK -> {
                // Warm triple wooden door knock (ঠক-ঠক-ঠক)
                val knocks = doubleArrayOf(0.12, 0.44, 0.76)
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.82 * lp + 0.18 * white
                    var sum = 0.0
                    for (kt in knocks) {
                        val dt = t - kt
                        if (dt in 0.0..0.22) {
                            val body = sin(2.0 * PI * (155.0 + 110.0 * exp(-dt * 42.0)) * dt) * exp(-dt * 28.0)
                            val wood = lp * exp(-dt * 48.0) * 0.55
                            sum += body * 0.85 + wood
                        }
                    }
                    buf[i] = tanh(sum * 1.35)
                }
            }

            DramaSfxSting.RICKSHAW_BELL -> {
                // Authentic double metallic bicycle/rickshaw bell ring (ক্রিং-ক্রিং!)
                val rings = doubleArrayOf(0.06, 0.24, 0.72, 0.90)
                val partials = doubleArrayOf(2420.0, 3640.0, 4880.0, 6210.0)
                for (rt in rings) {
                    val start = (rt * SAMPLE_RATE).roundToInt()
                    for (k in 0 until (SAMPLE_RATE * 0.65).roundToInt()) {
                        if (start + k >= count) break
                        val kt = k.toDouble() / SAMPLE_RATE
                        var s = 0.0
                        for (p in partials.indices) {
                            s += sin(2.0 * PI * partials[p] * kt) * exp(-kt * (9.0 + p * 5.0)) * (0.45 / (p * 0.7 + 1.0))
                        }
                        buf[start + k] += s * (1.0 - exp(-kt * 200.0))
                    }
                }
            }

            DramaSfxSting.TRAFFIC_HORN -> {
                // Brief realistic dual-tone urban car horn (distant city mix)
                val pulses = listOf(0.08 to 0.42, 0.64 to 0.58)
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    var raw = 0.0
                    for ((s, d) in pulses) {
                        val dt = t - s
                        if (dt in 0.0..d) {
                            val env = (1.0 - exp(-dt * 65.0)) * (if (dt > d - 0.05) (d - dt) / 0.05 else 1.0)
                            val f1 = sin(2.0 * PI * 415.0 * dt) + 0.35 * sin(2.0 * PI * 830.0 * dt)
                            val f2 = sin(2.0 * PI * 522.0 * dt) + 0.30 * sin(2.0 * PI * 1044.0 * dt)
                            raw += (f1 + f2) * 0.28 * env
                        }
                    }
                    lp = 0.76 * lp + 0.24 * raw
                    buf[i] = tanh(lp * 1.2)
                }
            }

            DramaSfxSting.TRAIN_WHISTLE -> {
                // Nostalgic distant Bangladeshi chorded train whistle echoing across fields
                val freqs = doubleArrayOf(311.13, 392.00, 466.16)
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val p1 = if (t in 0.12..1.32) sin(PI * (t - 0.12) / 1.20).pow(0.55) else 0.0
                    val p2 = if (t in 1.58..3.15) sin(PI * (t - 1.58) / 1.57).pow(0.65) else 0.0
                    val env = maxOf(p1, p2)
                    var sum = 0.0
                    for (f in freqs) {
                        val vib = 1.0 + 0.004 * sin(2.0 * PI * 4.5 * t)
                        sum += sin(2.0 * PI * f * vib * t) + 0.18 * sin(2.0 * PI * f * 2.0 * vib * t)
                    }
                    val breath = (rng.nextDouble() * 2.0 - 1.0) * 0.06
                    lp = 0.85 * lp + 0.15 * (sum * 0.22 + breath)
                    buf[i] = tanh(lp * env * 1.25)
                }
            }

            DramaSfxSting.SCHOOL_BELL -> {
                // Classic resonant brass school/college bell (ঢং-ঢং-ঢং)
                val strikes = doubleArrayOf(0.08, 0.56, 1.04, 1.52)
                val partials = doubleArrayOf(784.0, 1568.0, 2352.0, 3140.0)
                val weights = doubleArrayOf(0.52, 0.28, 0.16, 0.09)
                for (st in strikes) {
                    val start = (st * SAMPLE_RATE).roundToInt()
                    for (k in 0 until (SAMPLE_RATE * 1.2).roundToInt()) {
                        if (start + k >= count) break
                        val kt = k.toDouble() / SAMPLE_RATE
                        var sum = 0.0
                        for (p in partials.indices) {
                            sum += sin(2.0 * PI * partials[p] * kt) * exp(-kt * (2.6 + p * 1.4)) * weights[p]
                        }
                        buf[start + k] += sum * (1.0 - exp(-kt * 160.0)) * 0.72
                    }
                }
            }

            DramaSfxSting.CLASSROOM_APPLAUSE -> {
                // Warm layered hand-claps simulating school/college applause
                var lp = 0.0
                val clapTimes = DoubleArray(32) { rng.nextDouble(0.04, 1.85) }.sortedArray()
                for (ct in clapTimes) {
                    val start = (ct * SAMPLE_RATE).roundToInt()
                    val len = rng.nextInt(900, 1800)
                    val amp = rng.nextDouble(0.25, 0.65)
                    for (k in 0 until len) {
                        if (start + k >= count) break
                        val white = rng.nextDouble() * 2.0 - 1.0
                        lp = 0.68 * lp + 0.32 * white
                        val env = exp(-k / (len * 0.28))
                        buf[start + k] += (white - lp * 0.5) * env * amp
                    }
                }
            }

            DramaSfxSting.DRAMATIC_HIT -> {
                // Cinematic pitch-drop sub boom + short metallic air burst
                var phase = 0.0
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val freq = 38.0 + 135.0 * exp(-t * 6.2)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val env = exp(-t * 2.1) * (1.0 - exp(-t * 140.0))
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.88 * lp + 0.12 * white
                    val impact = lp * exp(-t * 10.0) * 0.55
                    buf[i] = tanh((sin(phase) * env * 1.15 + impact) * 1.25)
                }
            }

            DramaSfxSting.THUNDER -> {
                // Sharp distant crack decaying into rolling low thunder rumble
                var lp1 = 0.0
                var lp2 = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp1 = 0.96 * lp1 + 0.04 * white
                    lp2 = 0.985 * lp2 + 0.015 * lp1
                    val crack = white * exp(-t * 18.0) * 0.42
                    val rumbleEnv = (1.0 - exp(-t * 18.0)) * exp(-t * 0.82) *
                        (0.75 + 0.25 * sin(2.0 * PI * 2.8 * t))
                    buf[i] = tanh((lp2 * 4.8 * rumbleEnv + crack) * 1.15)
                }
            }

            DramaSfxSting.SUSPENSE_RISER -> {
                // Rising tension sweep leading into a sudden cliff cut
                var phase1 = 0.0
                var phase2 = 0.0
                var lp = 0.0
                for (i in 0 until count) {
                    val frac = i.toDouble() / count
                    val env = frac.pow(2.2) * (if (frac > 0.96) (1.0 - frac) / 0.04 else 1.0)
                    val f1 = 90.0 * 4.2.pow(frac)
                    val f2 = 135.0 * 4.4.pow(frac)
                    phase1 += 2.0 * PI * f1 / SAMPLE_RATE
                    phase2 += 2.0 * PI * f2 / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.92 * lp + 0.08 * white
                    buf[i] = (sin(phase1) * 0.38 + sin(phase2) * 0.24 + lp * 0.48) * env
                }
            }

            DramaSfxSting.DOOR_CREAK -> {
                // Slow wooden friction creak built from modulated sawtooth impulses
                var phase = 0.0
                var prev = 0.0
                for (i in 0 until count) {
                    val frac = i.toDouble() / count
                    val env = sin(PI * frac).pow(0.8)
                    val pitch = 185.0 + 75.0 * sin(2.0 * PI * frac * 1.7) + 18.0 * sin(2.0 * PI * frac * 29.0)
                    phase += pitch / SAMPLE_RATE
                    val saw = (phase - phase.toInt()) * 2.0 - 1.0
                    val hp = saw - prev * 0.92
                    prev = saw
                    val grit = 0.55 + 0.45 * sin(2.0 * PI * frac * 14.0)
                    buf[i] = tanh(hp * 1.4) * env * grit * 0.55
                }
            }

            DramaSfxSting.EERIE_CHIME -> {
                // Inharmonic glass/bell partials with slow shimmering decay
                val partials = doubleArrayOf(523.25, 783.99, 1108.73, 1480.0, 2112.0)
                val decays = doubleArrayOf(0.85, 1.15, 1.55, 2.05, 2.65)
                val weights = doubleArrayOf(0.45, 0.25, 0.22, 0.14, 0.09)
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val attack = (1.0 - exp(-t * 90.0))
                    var sum = 0.0
                    for (p in partials.indices) {
                        val vibrato = 1.0 + 0.004 * sin(2.0 * PI * 3.1 * t)
                        sum += sin(2.0 * PI * partials[p] * vibrato * t) * exp(-t * decays[p]) * weights[p]
                    }
                    buf[i] = sum * attack
                }
            }

            DramaSfxSting.FOOTSTEPS -> {
                // Slow rhythmic wooden-floor footsteps receding in tension
                val stepTimes = doubleArrayOf(0.15, 0.78, 1.42, 2.04)
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val white = rng.nextDouble() * 2.0 - 1.0
                    lp = 0.85 * lp + 0.15 * white
                    var sample = 0.0
                    for (sIdx in stepTimes.indices) {
                        val dt = t - stepTimes[sIdx]
                        if (dt in 0.0..0.24) {
                            val weight = 1.0 - sIdx * 0.14
                            val thud = sin(2.0 * PI * (72.0 + 48.0 * exp(-dt * 28.0)) * dt) * exp(-dt * 22.0)
                            val scrape = lp * exp(-dt * 32.0) * 0.55
                            sample += (thud * 0.8 + scrape) * weight
                        }
                    }
                    buf[i] = tanh(sample * 1.4)
                }
            }

            DramaSfxSting.SIREN -> {
                // Moody low-pass distant emergency siren sweeping gently through fog
                var phase = 0.0
                var lp = 0.0
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val frac = t / sting.durationSec
                    val freq = 520.0 + 210.0 * sin(2.0 * PI * 0.58 * t)
                    phase += 2.0 * PI * freq / SAMPLE_RATE
                    val raw = sin(phase) + 0.25 * sin(phase * 2.0)
                    lp = 0.90 * lp + 0.10 * raw
                    val env = sin(PI * frac).pow(0.7) * 0.68
                    buf[i] = lp * env
                }
            }

            DramaSfxSting.HEARTBEAT_SINGLE -> {
                // Isolated dramatic double-pulse heartbeat for sudden plot twists
                for (i in 0 until count) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val b1 = beatEnv(t, 0.22, 0.055)
                    val b2 = beatEnv(t, 0.44, 0.048) * 0.72
                    val b3 = beatEnv(t, 1.18, 0.055) * 0.92
                    val b4 = beatEnv(t, 1.40, 0.048) * 0.66
                    val sub = sin(2.0 * PI * 54.0 * t) + 0.35 * sin(2.0 * PI * 108.0 * t)
                    buf[i] = tanh(sub * (b1 + b2 + b3 + b4) * 1.2)
                }
            }
        }

        return normalizeToPcm(buf, peakTarget = 0.78)
    }

    /** Overlay an SFX sting onto a voice mix PCM buffer (at the opening or near the ending). */
    fun overlayStingOntoPcm(
        basePcm: WavPcmData,
        stingPcm: WavPcmData,
        gainDb: Float = -6f,
        atOffsetMs: Long = 0L,
    ): WavPcmData {
        if (basePcm.samples.isEmpty() || stingPcm.samples.isEmpty()) return basePcm
        val sr = basePcm.sampleRate.coerceAtLeast(8000)
        val resampledSting = if (stingPcm.sampleRate != sr) {
            resampleMono(stingPcm.samples, stingPcm.sampleRate, sr)
        } else {
            stingPcm.samples
        }
        val gain = 10.0.pow(gainDb.toDouble() / 20.0)
        val offsetSamples = ((atOffsetMs * sr) / 1000L).toInt().coerceAtLeast(0)
        val outLen = maxOf(basePcm.samples.size, (offsetSamples + resampledSting.size).coerceAtMost(basePcm.samples.size + sr * 2))
        val out = ShortArray(outLen)

        for (i in 0 until outLen) {
            val v = if (i < basePcm.samples.size) basePcm.samples[i].toDouble() / 32_768.0 else 0.0
            val sIdx = i - offsetSamples
            val s = if (sIdx in resampledSting.indices) (resampledSting[sIdx].toDouble() / 32_768.0) * gain else 0.0
            val mixed = tanh((v + s) * 1.02)
            out[i] = (mixed * 32_767.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(sr, out)
    }

    private fun beatEnv(t: Double, center: Double, width: Double): Double {
        val d = (t - center) / width
        return exp(-d * d * 2.2)
    }

    private fun normalizeToPcm(buf: DoubleArray, peakTarget: Double): WavPcmData {
        var maxAbs = 0.0
        for (v in buf) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = if (maxAbs > 1e-6) peakTarget / maxAbs else 0.0
        val out = ShortArray(buf.size) { i ->
            (buf[i] * scale * 32_767.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(SAMPLE_RATE, out)
    }

    private fun resampleMono(src: ShortArray, srcRate: Int, dstRate: Int): ShortArray {
        if (src.isEmpty() || srcRate <= 0 || dstRate <= 0) return src
        val ratio = srcRate.toDouble() / dstRate.toDouble()
        val dstLen = (src.size / ratio).roundToInt().coerceAtLeast(1)
        return ShortArray(dstLen) { i ->
            val pos = i * ratio
            val i0 = pos.toInt().coerceIn(0, src.lastIndex)
            val i1 = (i0 + 1).coerceIn(0, src.lastIndex)
            val frac = pos - i0
            val v = src[i0] * (1.0 - frac) + src[i1] * frac
            v.roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
}
