package com.example.engine

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Structured vocal character insights returned by Gemini audio analysis. */
data class VoiceAiInsight(
    val summary: String,
    val detectedLanguage: String,
    val speakingStyle: String,
    val suggestedTone: String,
    val recommendedRatePercent: Int,
    val recommendedPitchPercent: Int,
    val modelId: String,
)

/** On-device acoustic profile and 16-band neural-style voice embedding extracted from PCM audio. */
data class VoiceEmbeddingProfile(
    val id: String,
    val label: String,
    val samplePath: String,
    val durationMs: Long,
    val sampleRate: Int,
    val pitchMeanHz: Float,
    val pitchMinHz: Float,
    val pitchMaxHz: Float,
    val rmsDbfs: Float,
    val peakDbfs: Float,
    val spectralCentroidHz: Float,
    val zcrRatio: Float,
    val voicedRatio: Float,
    val qualityScore: Int,
    val embeddingBands: List<Float>,
    val embeddingHash: String,
    val waveformPeaks: List<Float>,
    val recommendedRatePercent: Int,
    val recommendedPitchPercent: Int,
    val aiInsight: VoiceAiInsight? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
)

/** Similarity ranking linking a custom voice embedding to a curated neural voice profile. */
data class VoiceProfileMatch(
    val profile: NeuralVoiceProfile,
    val similarityPercent: Int,
    val matchReason: String,
)

/**
 * Pure Kotlin DSP analyzer extracting real pitch (F0), loudness, spectral centroid,
 * zero-crossing brightness, speech density, quality score, and a normalized 16-band
 * spectral voice embedding vector from mono 16-bit PCM audio.
 */
object VoiceSampleAnalyzer {

    const val EMBEDDING_BAND_COUNT = 16
    private const val MIN_PITCH_HZ = 65f
    private const val MAX_PITCH_HZ = 420f
    private const val MIN_BAND_HZ = 85.0
    private const val MAX_BAND_HZ = 6800.0

    /** Analyze PCM audio and build a full [VoiceEmbeddingProfile]. */
    fun analyzePcm(
        pcm: WavPcmData,
        samplePath: String,
        label: String,
        id: String,
    ): VoiceEmbeddingProfile {
        val sr = pcm.sampleRate.coerceAtLeast(8000)
        val samples = pcm.samples
        if (samples.isEmpty()) {
            val zeroBands = List(EMBEDDING_BAND_COUNT) { 0f }
            return VoiceEmbeddingProfile(
                id = id,
                label = label,
                samplePath = samplePath,
                durationMs = 0L,
                sampleRate = sr,
                pitchMeanHz = 0f,
                pitchMinHz = 0f,
                pitchMaxHz = 0f,
                rmsDbfs = -90f,
                peakDbfs = -90f,
                spectralCentroidHz = 0f,
                zcrRatio = 0f,
                voicedRatio = 0f,
                qualityScore = 0,
                embeddingBands = zeroBands,
                embeddingHash = computeEmbeddingHash(zeroBands, 0f, 0f),
                waveformPeaks = List(48) { 0.08f },
                recommendedRatePercent = 0,
                recommendedPitchPercent = 0,
            )
        }

        val floatSamples = FloatArray(samples.size) { samples[it] / 32_768f }
        val durationMs = (samples.size * 1000L) / sr

        // Global peak & RMS dBFS
        var peakAbs = 0f
        var globalSumSq = 0.0
        for (s in floatSamples) {
            val a = abs(s)
            if (a > peakAbs) peakAbs = a
            globalSumSq += s.toDouble() * s.toDouble()
        }
        val globalRms = sqrt(globalSumSq / floatSamples.size).toFloat()
        val rmsDbfs = toDbfs(globalRms)
        val peakDbfs = toDbfs(peakAbs)

        // Framing (30ms window, 15ms hop)
        val frameSize = ((sr * 0.030).roundToInt()).coerceIn(256, 2048)
        val hopSize = (frameSize / 2).coerceAtLeast(128)
        val frameEnergies = mutableListOf<Float>()
        val frameStarts = mutableListOf<Int>()

        var pos = 0
        while (pos + frameSize <= floatSamples.size) {
            var sumSq = 0.0
            for (i in 0 until frameSize) {
                val v = floatSamples[pos + i]
                sumSq += v * v
            }
            frameEnergies += sqrt(sumSq / frameSize).toFloat()
            frameStarts += pos
            pos += hopSize
        }

        if (frameStarts.isEmpty()) {
            frameStarts += 0
            frameEnergies += globalRms
        }

        val sortedEnergies = frameEnergies.sorted()
        val noiseFloor = sortedEnergies[(sortedEnergies.size * 0.15).toInt().coerceIn(0, sortedEnergies.lastIndex)]
        val speechThreshold = max(0.012f, max(noiseFloor * 2.4f, globalRms * 0.45f))

        val activeFrameStarts = mutableListOf<Int>()
        for (idx in frameStarts.indices) {
            if (frameEnergies[idx] >= speechThreshold) {
                activeFrameStarts += frameStarts[idx]
            }
        }
        val analysisFrames = if (activeFrameStarts.isNotEmpty()) activeFrameStarts else frameStarts
        val voicedRatio = (activeFrameStarts.size.toFloat() / frameStarts.size.toFloat()).coerceIn(0f, 1f)

        // Precompute Hann window
        val hann = DoubleArray(frameSize) { i ->
            0.5 * (1.0 - cos((2.0 * PI * i) / (frameSize - 1).coerceAtLeast(1)))
        }

        // Precompute log-spaced center frequencies for the 16-band embedding
        val maxFreq = min(MAX_BAND_HZ, sr * 0.45)
        val bandFreqs = DoubleArray(EMBEDDING_BAND_COUNT) { idx ->
            val t = idx.toDouble() / (EMBEDDING_BAND_COUNT - 1).coerceAtLeast(1)
            MIN_BAND_HZ * (maxFreq / MIN_BAND_HZ).pow(t)
        }
        val bandEnergies = DoubleArray(EMBEDDING_BAND_COUNT)

        // Sample up to 90 active frames evenly so long audio files stay snappy on-device
        val step = max(1, analysisFrames.size / 90)
        val minLag = (sr / MAX_PITCH_HZ).roundToInt().coerceAtLeast(12)
        val maxLag = (sr / MIN_PITCH_HZ).roundToInt().coerceAtMost(frameSize - 2)
        val pitchEstimates = mutableListOf<Float>()
        var zcrAccum = 0.0
        var framesAnalyzed = 0
        val windowed = DoubleArray(frameSize)

        var fi = 0
        while (fi < analysisFrames.size) {
            val start = analysisFrames[fi]
            val available = min(frameSize, floatSamples.size - start)
            if (available < frameSize / 2) break

            var crossings = 0
            for (i in 0 until frameSize) {
                val sample = if (i < available) floatSamples[start + i].toDouble() else 0.0
                windowed[i] = sample * hann[i]
                if (i > 0 && i < available) {
                    val prev = floatSamples[start + i - 1]
                    val cur = floatSamples[start + i]
                    if ((prev >= 0f && cur < 0f) || (prev < 0f && cur >= 0f)) {
                        crossings++
                    }
                }
            }
            zcrAccum += crossings.toDouble() / (available - 1).coerceAtLeast(1)

            // Goertzel energy across 16 log-spaced bands
            for (b in 0 until EMBEDDING_BAND_COUNT) {
                bandEnergies[b] += goertzelMagnitude(windowed, bandFreqs[b], sr)
            }

            // Autocorrelation F0 estimation
            if (maxLag > minLag + 2 && available == frameSize) {
                val f0 = estimateFramePitch(floatSamples, start, frameSize, sr, minLag, maxLag)
                if (f0 != null) {
                    pitchEstimates += f0
                }
            }

            framesAnalyzed++
            fi += step
        }

        val avgZcr = if (framesAnalyzed > 0) (zcrAccum / framesAnalyzed).toFloat().coerceIn(0f, 1f) else 0f

        // Compute spectral centroid from the 16 band magnitudes
        var weightedFreqSum = 0.0
        var magSum = 0.0
        for (b in 0 until EMBEDDING_BAND_COUNT) {
            val mag = bandEnergies[b]
            weightedFreqSum += bandFreqs[b] * mag
            magSum += mag
        }
        val spectralCentroidHz = if (magSum > 1e-9) {
            (weightedFreqSum / magSum).toFloat().coerceIn(MIN_BAND_HZ.toFloat(), maxFreq.toFloat())
        } else {
            0f
        }

        // Convert band energies to normalized log-compressed embedding vector [0..1]
        val logBands = DoubleArray(EMBEDDING_BAND_COUNT) { b ->
            val avgMag = if (framesAnalyzed > 0) bandEnergies[b] / framesAnalyzed else 0.0
            ln(1.0 + avgMag * 24.0)
        }
        val maxLog = logBands.maxOrNull()?.takeIf { it > 1e-6 } ?: 1.0
        val minLog = logBands.minOrNull() ?: 0.0
        val span = (maxLog - minLog).takeIf { it > 1e-5 } ?: maxLog
        val embeddingBands = logBands.map { v ->
            val normalized = ((v - minLog * 0.65) / (maxLog - minLog * 0.65).coerceAtLeast(1e-5))
            normalized.toFloat().coerceIn(0.04f, 1f)
        }

        // Pitch statistics (trimmed 10th-90th percentile removes octave glitches)
        val sortedPitch = pitchEstimates.sorted()
        val (pitchMean, pitchMin, pitchMax) = if (sortedPitch.size >= 3) {
            val loIdx = (sortedPitch.size * 0.12).toInt().coerceIn(0, sortedPitch.lastIndex)
            val hiIdx = (sortedPitch.size * 0.88).toInt().coerceIn(loIdx, sortedPitch.lastIndex)
            val trimmed = sortedPitch.subList(loIdx, hiIdx + 1)
            Triple(
                trimmed.average().toFloat(),
                trimmed.first(),
                trimmed.last(),
            )
        } else if (sortedPitch.isNotEmpty()) {
            Triple(sortedPitch.average().toFloat(), sortedPitch.first(), sortedPitch.last())
        } else {
            Triple(0f, 0f, 0f)
        }

        // Sample quality score (0..100) evaluating duration, loudness, clipping & speech density
        val durationScore = when {
            durationMs < 1500L -> (durationMs / 1500f) * 20f
            durationMs in 1500L..3500L -> 20f + ((durationMs - 1500f) / 2000f) * 8f
            else -> 28f
        }
        val levelScore = when {
            rmsDbfs < -45f -> 4f
            rmsDbfs in -45f..-28f -> 10f + ((rmsDbfs + 45f) / 17f) * 16f
            rmsDbfs in -28f..-10f -> 28f
            else -> 22f
        }
        val densityScore = (voicedRatio * 26f).coerceIn(0f, 26f)
        val headroomScore = if (peakDbfs > -0.4f) 8f else if (peakDbfs > -2f) 14f else 18f
        val qualityScore = (durationScore + levelScore + densityScore + headroomScore).roundToInt().coerceIn(0, 100)

        // Suggested TTS tuning from pitch register and speech density
        val recommendedPitchPercent = if (pitchMean > 0f) {
            (((pitchMean - 165f) / 165f) * 40f).roundToInt().coerceIn(-30, 30)
        } else {
            0
        }
        val recommendedRatePercent = when {
            voicedRatio > 0.78f -> 8
            voicedRatio > 0.62f -> 2
            voicedRatio < 0.35f -> -10
            else -> -2
        }

        val embeddingHash = computeEmbeddingHash(embeddingBands, pitchMean, spectralCentroidHz)
        val peaks = WavAudioProcessor.extractWaveformPeaks(pcm, 48)

        return VoiceEmbeddingProfile(
            id = id,
            label = label,
            samplePath = samplePath,
            durationMs = durationMs,
            sampleRate = sr,
            pitchMeanHz = (pitchMean * 10f).roundToInt() / 10f,
            pitchMinHz = (pitchMin * 10f).roundToInt() / 10f,
            pitchMaxHz = (pitchMax * 10f).roundToInt() / 10f,
            rmsDbfs = (rmsDbfs * 10f).roundToInt() / 10f,
            peakDbfs = (peakDbfs * 10f).roundToInt() / 10f,
            spectralCentroidHz = spectralCentroidHz.roundToInt().toFloat(),
            zcrRatio = avgZcr,
            voicedRatio = voicedRatio,
            qualityScore = qualityScore,
            embeddingBands = embeddingBands,
            embeddingHash = embeddingHash,
            waveformPeaks = peaks,
            recommendedRatePercent = recommendedRatePercent,
            recommendedPitchPercent = recommendedPitchPercent,
        )
    }

    /** Compute cosine similarity between two 16-band embedding vectors in [0f..1f]. */
    fun cosineSimilarity(a: List<Float>, b: List<Float>): Float {
        if (a.isEmpty() || b.isEmpty()) return 0f
        val n = min(a.size, b.size)
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for (i in 0 until n) {
            val av = a[i].toDouble()
            val bv = b[i].toDouble()
            dot += av * bv
            normA += av * av
            normB += bv * bv
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom > 1e-9) (dot / denom).toFloat().coerceIn(0f, 1f) else 0f
    }

    /** Rank curated neural voice profiles against a recorded sample's pitch, brightness, and embedding. */
    fun matchNeuralProfiles(
        embedding: VoiceEmbeddingProfile,
        catalog: List<NeuralVoiceProfile> = VoiceDirectoryCatalog.profiles,
        topCount: Int = 3,
    ): List<VoiceProfileMatch> {
        if (catalog.isEmpty()) return emptyList()
        val pitch = if (embedding.pitchMeanHz > 0f) embedding.pitchMeanHz else 165f
        val brightness = ((embedding.spectralCentroidHz - 700f) / 2200f).coerceIn(0f, 1f)
        val warmth = (embedding.embeddingBands.take(5).average().toFloat()).coerceIn(0f, 1f)

        return catalog.map { profile ->
            val estimatedPitch = when {
                profile.gender.equals("Female", true) -> 210f + profile.pitchPercent * 1.4f
                profile.gender.equals("Male", true) -> 122f + profile.pitchPercent * 1.2f
                else -> 165f + profile.pitchPercent * 1.3f
            }
            val pitchDiff = abs(pitch - estimatedPitch) / 140f
            val pitchScore = (1f - pitchDiff.coerceIn(0f, 1f))

            val profileBrightness = when {
                EmotionalTone.FUTURISTIC in profile.tones || EmotionalTone.ENERGETIC in profile.tones -> 0.72f
                EmotionalTone.CALM in profile.tones || EmotionalTone.WARM in profile.tones -> 0.38f
                EmotionalTone.DRAMATIC in profile.tones -> 0.32f
                else -> 0.50f
            }
            val timbreScore = 1f - abs(brightness - profileBrightness).coerceIn(0f, 1f)

            val specSim = cosineSimilarity(embedding.embeddingBands, profile.signatureWaveform)
            val rateScore = 1f - (abs(embedding.recommendedRatePercent - profile.ratePercent) / 45f).coerceIn(0f, 1f)

            val rawScore = pitchScore * 0.42f + timbreScore * 0.24f + specSim * 0.22f + rateScore * 0.12f
            val pct = (rawScore * 100f).roundToInt().coerceIn(48, 99)

            val reason = when {
                pitchScore > 0.80f && timbreScore > 0.75f -> "Matching vocal register & timbre"
                pitchScore > 0.78f -> "Very close pitch range (~${estimatedPitch.roundToInt()} Hz)"
                timbreScore > 0.78f -> "Similar tonal warmth & brightness"
                warmth > 0.65f && EmotionalTone.WARM in profile.tones -> "Warm low-mid presence match"
                else -> "Balanced prosody alignment"
            }

            VoiceProfileMatch(profile = profile, similarityPercent = pct, matchReason = reason)
        }
            .sortedByDescending { it.similarityPercent }
            .take(topCount)
    }

    /** Generate a deterministic 12-char signature hash from the embedding bands & acoustic features. */
    private fun computeEmbeddingHash(
        bands: List<Float>,
        pitchMeanHz: Float,
        centroidHz: Float,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val payload = buildString {
            bands.forEach { append((it * 255f).roundToInt()).append(',') }
            append(pitchMeanHz.roundToInt()).append(',')
            append(centroidHz.roundToInt())
        }
        val bytes = digest.digest(payload.toByteArray(Charsets.UTF_8))
        return bytes.take(6).joinToString("") { "%02X".format(it) }
    }

    private fun goertzelMagnitude(windowed: DoubleArray, targetFreqHz: Double, sampleRate: Int): Double {
        val n = windowed.size
        val k = (0.5 + (n * targetFreqHz) / sampleRate).toInt().coerceIn(1, n / 2)
        val omega = (2.0 * PI * k) / n
        val coeff = 2.0 * cos(omega)
        var q1 = 0.0
        var q2 = 0.0
        for (sample in windowed) {
            val q0 = coeff * q1 - q2 + sample
            q2 = q1
            q1 = q0
        }
        val real = q1 - q2 * cos(omega)
        val imag = q2 * kotlin.math.sin(omega)
        return sqrt(real * real + imag * imag) / n
    }

    private fun estimateFramePitch(
        samples: FloatArray,
        start: Int,
        frameSize: Int,
        sampleRate: Int,
        minLag: Int,
        maxLag: Int,
    ): Float? {
        var energy0 = 0.0
        for (i in 0 until frameSize - maxLag) {
            val s = samples[start + i].toDouble()
            energy0 += s * s
        }
        if (energy0 < 1e-4) return null

        var bestLag = -1
        var bestCorr = 0.0
        for (lag in minLag..maxLag) {
            var num = 0.0
            var energyLag = 0.0
            val count = frameSize - maxLag
            for (i in 0 until count) {
                val a = samples[start + i].toDouble()
                val b = samples[start + i + lag].toDouble()
                num += a * b
                energyLag += b * b
            }
            val denom = sqrt(energy0 * energyLag)
            val normCorr = if (denom > 1e-9) num / denom else 0.0
            if (normCorr > bestCorr) {
                bestCorr = normCorr
                bestLag = lag
            }
        }

        if (bestLag <= 0 || bestCorr < 0.36) return null
        val hz = sampleRate.toFloat() / bestLag.toFloat()
        return if (hz in MIN_PITCH_HZ..MAX_PITCH_HZ) hz else null
    }

    private fun toDbfs(amplitude: Float): Float {
        if (amplitude <= 0.00003f) return -90f
        return (20.0 * log10(amplitude.toDouble())).toFloat().coerceIn(-90f, 0f)
    }

    // --------------------------------------------------------- JSON Persistence

    fun serializeProfiles(profiles: List<VoiceEmbeddingProfile>): String {
        val array = JSONArray()
        profiles.forEach { p ->
            val obj = JSONObject().apply {
                put("id", p.id)
                put("label", p.label)
                put("samplePath", p.samplePath)
                put("durationMs", p.durationMs)
                put("sampleRate", p.sampleRate)
                put("pitchMeanHz", p.pitchMeanHz.toDouble())
                put("pitchMinHz", p.pitchMinHz.toDouble())
                put("pitchMaxHz", p.pitchMaxHz.toDouble())
                put("rmsDbfs", p.rmsDbfs.toDouble())
                put("peakDbfs", p.peakDbfs.toDouble())
                put("spectralCentroidHz", p.spectralCentroidHz.toDouble())
                put("zcrRatio", p.zcrRatio.toDouble())
                put("voicedRatio", p.voicedRatio.toDouble())
                put("qualityScore", p.qualityScore)
                put("embeddingBands", JSONArray().apply { p.embeddingBands.forEach { put(it.toDouble()) } })
                put("embeddingHash", p.embeddingHash)
                put("waveformPeaks", JSONArray().apply { p.waveformPeaks.forEach { put(it.toDouble()) } })
                put("recommendedRatePercent", p.recommendedRatePercent)
                put("recommendedPitchPercent", p.recommendedPitchPercent)
                put("createdAtMs", p.createdAtMs)
                p.aiInsight?.let { ai ->
                    put(
                        "aiInsight",
                        JSONObject().apply {
                            put("summary", ai.summary)
                            put("detectedLanguage", ai.detectedLanguage)
                            put("speakingStyle", ai.speakingStyle)
                            put("suggestedTone", ai.suggestedTone)
                            put("recommendedRatePercent", ai.recommendedRatePercent)
                            put("recommendedPitchPercent", ai.recommendedPitchPercent)
                            put("modelId", ai.modelId)
                        },
                    )
                }
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun deserializeProfiles(rawJson: String?): List<VoiceEmbeddingProfile> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(rawJson)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val bandsArr = obj.optJSONArray("embeddingBands")
                    val bands = if (bandsArr != null) {
                        List(bandsArr.length()) { bandsArr.optDouble(it, 0.1).toFloat() }
                    } else {
                        List(EMBEDDING_BAND_COUNT) { 0.1f }
                    }
                    val peaksArr = obj.optJSONArray("waveformPeaks")
                    val peaks = if (peaksArr != null) {
                        List(peaksArr.length()) { peaksArr.optDouble(it, 0.1).toFloat() }
                    } else {
                        List(48) { 0.1f }
                    }
                    val aiObj = obj.optJSONObject("aiInsight")
                    val ai = aiObj?.let {
                        VoiceAiInsight(
                            summary = it.optString("summary"),
                            detectedLanguage = it.optString("detectedLanguage"),
                            speakingStyle = it.optString("speakingStyle"),
                            suggestedTone = it.optString("suggestedTone"),
                            recommendedRatePercent = it.optInt("recommendedRatePercent", 0),
                            recommendedPitchPercent = it.optInt("recommendedPitchPercent", 0),
                            modelId = it.optString("modelId"),
                        )
                    }
                    add(
                        VoiceEmbeddingProfile(
                            id = obj.optString("id"),
                            label = obj.optString("label", "Voice Sample"),
                            samplePath = obj.optString("samplePath"),
                            durationMs = obj.optLong("durationMs", 0L),
                            sampleRate = obj.optInt("sampleRate", 16_000),
                            pitchMeanHz = obj.optDouble("pitchMeanHz", 0.0).toFloat(),
                            pitchMinHz = obj.optDouble("pitchMinHz", 0.0).toFloat(),
                            pitchMaxHz = obj.optDouble("pitchMaxHz", 0.0).toFloat(),
                            rmsDbfs = obj.optDouble("rmsDbfs", -40.0).toFloat(),
                            peakDbfs = obj.optDouble("peakDbfs", -12.0).toFloat(),
                            spectralCentroidHz = obj.optDouble("spectralCentroidHz", 0.0).toFloat(),
                            zcrRatio = obj.optDouble("zcrRatio", 0.0).toFloat(),
                            voicedRatio = obj.optDouble("voicedRatio", 0.0).toFloat(),
                            qualityScore = obj.optInt("qualityScore", 50),
                            embeddingBands = bands,
                            embeddingHash = obj.optString("embeddingHash"),
                            waveformPeaks = peaks,
                            recommendedRatePercent = obj.optInt("recommendedRatePercent", 0),
                            recommendedPitchPercent = obj.optInt("recommendedPitchPercent", 0),
                            aiInsight = ai,
                            createdAtMs = obj.optLong("createdAtMs", System.currentTimeMillis()),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
