package com.example.ui.components

import com.example.engine.CloneTrainingHyperparams

/** Language pack for guided phonetically balanced voice cloning recordings. */
enum class VoiceClonePromptPack(
    val label: String,
    val localePrefix: String,
    val defaultPreviewText: String,
) {
    ENGLISH(
        label = "English",
        localePrefix = "en",
        defaultPreviewText = "Welcome back! This is my custom fine-tuned voice speaking with natural warmth and clarity.",
    ),
    BENGALI_BD(
        label = "বাংলা (BD)",
        localePrefix = "bn",
        defaultPreviewText = "স্বাগতম! এটি আমার নিজের কণ্ঠে প্রশিক্ষিত কাস্টম ভয়েস মডেল—একদম স্বাভাবিক ও স্পষ্ট উচ্চারণে।",
    ),
}

/** One guided recording script prompt engineered to capture diverse speaker acoustics. */
data class VoiceClonePromptPhrase(
    val id: String,
    val indexLabel: String,
    val title: String,
    val moodTag: String,
    val tip: String,
    val scriptText: String,
    val targetMinSec: Int = 3,
    val targetMaxSec: Int = 10,
) {
    fun clipLabel(pack: VoiceClonePromptPack): String =
        "$indexLabel · $title (${pack.label})"
}

/** Quick acoustic fine-tuning preset bundles for custom speaker adaptation. */
enum class CloneTuningPreset(
    val label: String,
    val summary: String,
    val hyperparams: CloneTrainingHyperparams,
) {
    BALANCED(
        label = "Balanced",
        summary = "Natural fidelity",
        hyperparams = CloneTrainingHyperparams(
            adaptationSteps = 12,
            adaptationStrength = 78,
            prosodyMatchWeight = 72,
            warmthPercent = 0,
            breathinessPercent = 12,
        ),
    ),
    DRAMA(
        label = "AI Drama",
        summary = "Warm & expressive",
        hyperparams = CloneTrainingHyperparams(
            adaptationSteps = 18,
            adaptationStrength = 86,
            prosodyMatchWeight = 88,
            warmthPercent = 22,
            breathinessPercent = 18,
        ),
    ),
    FAITHFUL(
        label = "Ultra Match",
        summary = "Tight spectral lock",
        hyperparams = CloneTrainingHyperparams(
            adaptationSteps = 22,
            adaptationStrength = 94,
            prosodyMatchWeight = 84,
            warmthPercent = 6,
            breathinessPercent = 8,
        ),
    ),
}

object VoiceClonePromptCatalog {
    fun phrasesFor(pack: VoiceClonePromptPack): List<VoiceClonePromptPhrase> = when (pack) {
        VoiceClonePromptPack.ENGLISH -> englishPhrases
        VoiceClonePromptPack.BENGALI_BD -> bengaliBdPhrases
    }

    private val englishPhrases = listOf(
        VoiceClonePromptPhrase(
            id = "en_warm_intro",
            indexLabel = "P1",
            title = "Warm Intro",
            moodTag = "Neutral",
            tip = "Speak relaxed and steady, as if greeting a friend across a quiet room.",
            scriptText = "Good morning everyone, and welcome to the studio. Today we are exploring calm, natural storytelling that feels effortless to listen to.",
        ),
        VoiceClonePromptPhrase(
            id = "en_questions",
            indexLabel = "P2",
            title = "Rhythm & Questions",
            moodTag = "Pitch Range",
            tip = "Let your pitch rise naturally on the questions and settle clearly on the answer.",
            scriptText = "Have you ever wondered why a single voice can change the whole mood? Sometimes it is the pace, sometimes it is the pause right before the truth.",
        ),
        VoiceClonePromptPhrase(
            id = "en_drama",
            indexLabel = "P3",
            title = "Dramatic Energy",
            moodTag = "Expressive",
            tip = "Add conviction and emotional contrast without shouting into the microphone.",
            scriptText = "Stop everything and listen closely! The lights flickered out across the harbor, and nobody dared to move until the door swung open.",
        ),
        VoiceClonePromptPhrase(
            id = "en_clarity",
            indexLabel = "P4",
            title = "Crisp Consonants",
            moodTag = "Articulation",
            tip = "Pronounce sharp T, P, K, and S sounds cleanly at a comfortable volume.",
            scriptText = "Bright silver sparks drifted past the copper bridge while six careful travelers sketched precise notes inside thick leather journals.",
        ),
        VoiceClonePromptPhrase(
            id = "en_soft",
            indexLabel = "P5",
            title = "Calm & Intimate",
            moodTag = "Soft Register",
            tip = "Drop your energy slightly for a gentle late-night narrator texture.",
            scriptText = "Keep your breathing slow and unhurried. Even in complete silence, a soft voice carries warmth, trust, and quiet reassurance.",
        ),
    )

    private val bengaliBdPhrases = listOf(
        VoiceClonePromptPhrase(
            id = "bn_warm_intro",
            indexLabel = "P1",
            title = "উষ্ণ পরিচিতি",
            moodTag = "Neutral",
            tip = "স্বাভাবিক ও শান্ত স্বরে কথা বলুন, যেন কাছের কাউকে গল্প শোনাচ্ছেন।",
            scriptText = "সুপ্রভাত বন্ধুরা, আমাদের স্টুডিওতে সবাইকে স্বাগতম। আজ আমরা খুব সহজ, স্বাভাবিক ও মনোরম ভঙ্গিতে একটি সুন্দর গল্প শুরু করতে যাচ্ছি।",
        ),
        VoiceClonePromptPhrase(
            id = "bn_questions",
            indexLabel = "P2",
            title = "প্রশ্ন ও ছন্দ",
            moodTag = "Pitch Range",
            tip = "প্রশ্নের জায়গায় সুর স্বাভাবিকভাবে ওপরে তুলুন এবং উত্তরে স্পষ্টভাবে থামুন।",
            scriptText = "আপনি কি কখনো ভেবে দেখেছেন, একটা কণ্ঠ কীভাবে পুরো দৃশ্যপট বদলে দেয়? কখনো গতি, আবার কখনো ঠিক কথার আগের নীরবতাই সবকিছু বলে দেয়।",
        ),
        VoiceClonePromptPhrase(
            id = "bn_drama",
            indexLabel = "P3",
            title = "নাটকীয় আবেগ",
            moodTag = "Expressive",
            tip = "আবেগ ও দৃঢ়তা ধরে রাখুন, তবে মাইক্রোফোনের খুব কাছে চিৎকার করবেন না।",
            scriptText = "দাঁড়াও, কেউ এক পা-ও নড়বে না! হঠাৎ ঝড়ের রাতে জানালার কাচ কেঁপে উঠল, আর অন্ধকার করিডোর থেকে শোনা গেল অদ্ভুত পায়ের শব্দ।",
        ),
        VoiceClonePromptPhrase(
            id = "bn_clarity",
            indexLabel = "P4",
            title = "স্পষ্ট উচ্চারণ",
            moodTag = "Articulation",
            tip = "ট, ঠ, ক, চ ও শ-এর মতো ব্যঞ্জনবর্ণ পরিষ্কার ও স্পষ্টভাবে উচ্চারণ করুন।",
            scriptText = "সকালের স্নিগ্ধ রোদে ঢাকার ব্যস্ত রাস্তায় রিকশার টুংটাং শব্দ আর চায়ের কাপের মিষ্টি ঘ্রাণ এক অনন্য শহরের ছবি এঁকে দেয়।",
        ),
        VoiceClonePromptPhrase(
            id = "bn_soft",
            indexLabel = "P5",
            title = "শান্ত ও নরম",
            moodTag = "Soft Register",
            tip = "গলার স্বর একটু নরম ও নিচু করে গভীর রাতের ধারাভাষ্যের মতো পড়ুন।",
            scriptText = "দীর্ঘ শ্বাস নিন এবং শান্ত থাকুন। রাতের গভীর নীরবতাতেও একটি নরম, আন্তরিক কণ্ঠ মানুষের মনে গভীর প্রশান্তি এনে দিতে পারে।",
        ),
    )
}
