package com.example.engine

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class BdGesture(val label: String, val bnLabel: String) {
    TALK_HAND("Hand Gesture", "হাত নেড়ে বলা"),
    POINT("Point Finger", "আঙুল তোলা"),
    SCRATCH_HEAD("Scratch Head", "মাথা চুলকানো"),
    EYES_WIDE("Eyes Wide", "চোখ বড় করা"),
    CROSS_ARMS("Cross Arms", "হাত ভাঁজ"),
    NOD("Nod Agree", "মাথা নাড়া"),
    FACEPALM("Facepalm", "কপালে হাত"),
    WALK_IN("Walk In", "হেঁটে আসা"),
    SHRUG("Shrug", "কাঁধ ঝাঁকানো"),
    LAUGH_BOUNCE("Laugh Bounce", "হাসতে হাসতে দোলা"),
}

enum class BdCameraShot(val label: String) {
    MEDIUM("Medium Shot"),
    CLOSE_UP("Close-Up"),
    WIDE("Wide Scene"),
    OVER_SHOULDER("Over-Shoulder"),
    PAN_LEFT("Slow Pan"),
    ZOOM_SHOCK("Crash Zoom"),
}

data class GestureCueEntry(
    val lineIndex: Int,
    val lineSnippet: String,
    val emotion: BdEmotion = BdEmotion.NEUTRAL,
    val gesture: BdGesture = BdGesture.TALK_HAND,
    val camera: BdCameraShot = BdCameraShot.MEDIUM,
)

object GestureCueStore {
    private const val PREFS = "gesture_cue_prefs"
    private const val KEY = "gesture_cues_v1"

    fun buildFromScript(script: String, existing: List<GestureCueEntry> = emptyList()): List<GestureCueEntry> {
        val lines = script.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.take(18).toList()
        if (lines.isEmpty()) return emptyList()
        return lines.mapIndexed { idx, line ->
            val snippet = if (line.length > 68) line.take(68) + "…" else line
            val match = existing.firstOrNull { it.lineIndex == idx }
            match?.copy(lineSnippet = snippet) ?: GestureCueEntry(
                lineIndex = idx,
                lineSnippet = snippet,
                emotion = inferEmotion(line),
                gesture = if (idx == 0) BdGesture.WALK_IN else BdGesture.TALK_HAND,
                camera = if (idx == 0) BdCameraShot.WIDE else BdCameraShot.MEDIUM,
            )
        }
    }

    private fun inferEmotion(line: String): BdEmotion {
        val low = line.lowercase()
        return when {
            "!" in line && ("রাগ" in low || "থাম" in low || "stop" in low || "angry" in low) -> BdEmotion.ANGRY
            "?" in line && ("কি" in low || "কী" in low || "সত্যি" in low || "what" in low || "really" in low) -> BdEmotion.SURPRISED
            "হা হা" in low || "হাস" in low || "haha" in low -> BdEmotion.LAUGHING
            "দুঃখ" in low || "কষ্ট" in low || "কাঁদ" in low || "sad" in low -> BdEmotion.SAD
            "খুশি" in low || "দারুণ" in low || "ভালো" in low || "happy" in low -> BdEmotion.HAPPY
            else -> BdEmotion.NEUTRAL
        }
    }

    fun exportText(entries: List<GestureCueEntry>): String = buildString {
        appendLine("CARTOON GESTURE & CAMERA DIRECTION SHEET")
        appendLine("========================================")
        entries.forEach { e ->
            appendLine("#${e.lineIndex + 1} [${e.camera.label}] | ${e.emotion.bnLabel} | ${e.gesture.bnLabel}")
            appendLine("   \"${e.lineSnippet}\"")
        }
    }.trim()

    fun save(context: Context, entries: List<GestureCueEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("lineIndex", e.lineIndex)
                    put("lineSnippet", e.lineSnippet)
                    put("emotion", e.emotion.name)
                    put("gesture", e.gesture.name)
                    put("camera", e.camera.name)
                },
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, arr.toString()).apply()
    }

    fun load(context: Context): List<GestureCueEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        GestureCueEntry(
                            lineIndex = o.optInt("lineIndex", i),
                            lineSnippet = o.optString("lineSnippet", ""),
                            emotion = BdEmotion.entries.firstOrNull { it.name == o.optString("emotion") } ?: BdEmotion.NEUTRAL,
                            gesture = BdGesture.entries.firstOrNull { it.name == o.optString("gesture") } ?: BdGesture.TALK_HAND,
                            camera = BdCameraShot.entries.firstOrNull { it.name == o.optString("camera") } ?: BdCameraShot.MEDIUM,
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
