package com.example.engine

import android.util.Base64
import com.example.data.CustomPresetEntity
import org.json.JSONObject
import java.util.UUID

/**
 * Encodes and decodes shareable offline voice preset codes (`TTSP1:...`)
 * so creators can copy/paste or share custom voice tunings across devices and users.
 */
object PresetShareCodec {

    private const val PREFIX = "TTSP1:"

    fun encode(preset: CustomPresetEntity): String {
        val obj = JSONObject().apply {
            put("v", 1)
            put("n", preset.name.trim().take(80))
            put("d", preset.description.trim().take(200))
            put("vid", preset.voiceId.trim().take(160))
            put("loc", preset.preferredLocale.trim().take(40))
            put("r", preset.ratePercent.coerceIn(-50, 100))
            put("p", preset.pitchPercent.coerceIn(-50, 50))
            put("vol", preset.volumePercent.coerceIn(-50, 50))
        }
        val b64 = Base64.encodeToString(
            obj.toString().toByteArray(Charsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING,
        )
        return "$PREFIX$b64"
    }

    fun decode(rawCode: String): Result<CustomPresetEntity> = runCatching {
        val trimmed = rawCode.trim()
        require(trimmed.startsWith(PREFIX)) { "Invalid code. Expected a code starting with $PREFIX" }
        val payload = trimmed.removePrefix(PREFIX).trim()
        require(payload.isNotEmpty()) { "Preset code is empty." }
        val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        val obj = JSONObject(String(decodedBytes, Charsets.UTF_8))
        val name = obj.optString("n").trim().take(80)
        require(name.isNotEmpty()) { "Preset code is missing a name." }
        CustomPresetEntity(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = name,
            description = obj.optString("d", "Shared preset").trim().take(200),
            voiceId = obj.optString("vid").trim().take(160),
            preferredLocale = obj.optString("loc", "en-US").trim().take(40).ifBlank { "en-US" },
            ratePercent = obj.optInt("r", 0).coerceIn(-50, 100),
            pitchPercent = obj.optInt("p", 0).coerceIn(-50, 50),
            volumePercent = obj.optInt("vol", 0).coerceIn(-50, 50),
        )
    }
}
