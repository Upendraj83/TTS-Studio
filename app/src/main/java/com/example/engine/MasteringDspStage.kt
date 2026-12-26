package com.example.engine

import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Curated parametric EQ curves tuned for broadcast speech clarity. */
enum class ParametricEqPreset(
    val id: String,
    val label: String,
    val lowCutHz: Int,
    val lowGainDb: Float,
    val midFreqHz: Int,
    val midGainDb: Float,
    val midQ: Float,
    val highGainDb: Float,
) {
    FLAT("flat", "Flat", 40, 0f, 1200, 0f, 1.1f, 0f),
    BROADCAST("broadcast", "Broadcast", 85, 2.5f, 2600, 2.8f, 1.2f, 2.0f),
    WARM_RADIO("warm_radio", "Warm Radio", 75, 4.2f, 420, -2.0f, 1.3f, -1.0f),
    CRISP_AIR("crisp_air", "Crisp Air", 105, -1.0f, 3100, 3.0f, 1.1f, 4.5f),
    DE_MUD("de_mud", "De-Mud", 95, -2.2f, 320, -4.0f, 1.6f, 2.2f),
}

/** Per-block 4-stage parametric equalizer configuration. */
data class ParametricEqConfig(
    val enabled: Boolean = false,
    val lowCutHz: Int = 80,
    val lowGainDb: Float = 0f,
    val midFreqHz: Int = 1200,
    val midGainDb: Float = 0f,
    val midQ: Float = 1.1f,
    val highGainDb: Float = 0f,
) {
    val clampedLowCutHz: Int get() = lowCutHz.coerceIn(40, 250)
    val clampedLowGainDb: Float get() = lowGainDb.coerceIn(-12f, 12f)
    val clampedMidFreqHz: Int get() = midFreqHz.coerceIn(300, 4500)
    val clampedMidGainDb: Float get() = midGainDb.coerceIn(-12f, 12f)
    val clampedMidQ: Float get() = midQ.coerceIn(0.5f, 4.0f)
    val clampedHighGainDb: Float get() = highGainDb.coerceIn(-12f, 12f)

    val hasEffect: Boolean
        get() = enabled && (
            clampedLowCutHz > 42 ||
                abs(clampedLowGainDb) >= 0.1f ||
                abs(clampedMidGainDb) >= 0.1f ||
                abs(clampedHighGainDb) >= 0.1f
            )

    fun withPreset(preset: ParametricEqPreset): ParametricEqConfig = copy(
        enabled = preset != ParametricEqPreset.FLAT,
        lowCutHz = preset.lowCutHz,
        lowGainDb = preset.lowGainDb,
        midFreqHz = preset.midFreqHz,
        midGainDb = preset.midGainDb,
        midQ = preset.midQ,
        highGainDb = preset.highGainDb,
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("enabled", enabled)
        put("lowCutHz", clampedLowCutHz)
        put("lowGainDb", clampedLowGainDb.toDouble())
        put("midFreqHz", clampedMidFreqHz)
        put("midGainDb", clampedMidGainDb.toDouble())
        put("midQ", clampedMidQ.toDouble())
        put("highGainDb", clampedHighGainDb.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ParametricEqConfig {
            if (obj == null) return ParametricEqConfig()
            return ParametricEqConfig(
                enabled = obj.optBoolean("enabled", false),
                lowCutHz = obj.optInt("lowCutHz", 80).coerceIn(40, 250),
                lowGainDb = obj.optDouble("lowGainDb", 0.0).toFloat().coerceIn(-12f, 12f),
                midFreqHz = obj.optInt("midFreqHz", 1200).coerceIn(300, 4500),
                midGainDb = obj.optDouble("midGainDb", 0.0).toFloat().coerceIn(-12f, 12f),
                midQ = obj.optDouble("midQ", 1.1).toFloat().coerceIn(0.5f, 4.0f),
                highGainDb = obj.optDouble("highGainDb", 0.0).toFloat().coerceIn(-12f, 12f),
            )
        }
    }
}

/** Synthesized impulse response acoustic environments for broadcast voice mixing. */
enum class ImpulseResponsePreset(
    val id: String,
    val label: String,
    val shortLabel: String,
    val hint: String,
    val baseDurationSec: Float,
) {
    DRY("dry", "Dry", "Dry", "Zero ambience", 0f),
    BOOTH("booth", "Vocal Booth", "Booth", "Tight damped studio reflections", 0.28f),
    ROOM("room", "Broadcast Room", "Room", "Warm treated live room", 0.58f),
    HALL("hall", "Concert Hall", "Hall", "Lush spacious hall decay", 1.25f),
    PLATE("plate", "Vintage Plate", "Plate", "Smooth dense vocal plate", 0.95f),
    SLAPBACK("slapback", "Slapback Echo", "Echo", "Crisp 120ms broadcast echo taps", 0.52f);

    companion object {
        fun fromId(raw: String?): ImpulseResponsePreset =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: DRY
    }
}

/** Per-block convolution reverb / echo impulse response configuration. */
data class ReverbIrConfig(
    val preset: ImpulseResponsePreset = ImpulseResponsePreset.DRY,
    val mixPercent: Int = 22,
    val preDelayMs: Int = 12,
    val decayScale: Float = 1.0f,
    val dampingPercent: Int = 45,
) {
    val clampedMixPercent: Int get() = mixPercent.coerceIn(0, 100)
    val clampedPreDelayMs: Int get() = preDelayMs.coerceIn(0, 80)
    val clampedDecayScale: Float get() = decayScale.coerceIn(0.4f, 1.8f)
    val clampedDampingPercent: Int get() = dampingPercent.coerceIn(0, 100)

    val hasEffect: Boolean
        get() = preset != ImpulseResponsePreset.DRY && clampedMixPercent > 0

    fun toJson(): JSONObject = JSONObject().apply {
        put("preset", preset.id)
        put("mixPercent", clampedMixPercent)
        put("preDelayMs", clampedPreDelayMs)
        put("decayScale", clampedDecayScale.toDouble())
        put("dampingPercent", clampedDampingPercent)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ReverbIrConfig {
            if (obj == null) return ReverbIrConfig()
            return ReverbIrConfig(
                preset = ImpulseResponsePreset.fromId(obj.optString("preset")),
                mixPercent = obj.optInt("mixPercent", 22).coerceIn(0, 100),
                preDelayMs = obj.optInt("preDelayMs", 12).coerceIn(0, 80),
                decayScale = obj.optDouble("decayScale", 1.0).toFloat().coerceIn(0.4f, 1.8f),
                dampingPercent = obj.optInt("dampingPercent", 45).coerceIn(0, 100),
            )
        }
    }
}

/** Combined broadcast mastering stage (parametric EQ + convolution reverb/echo IR) per timeline block. */
data class LineMasteringStage(
    val eq: ParametricEqConfig = ParametricEqConfig(),
    val reverb: ReverbIrConfig = ReverbIrConfig(),
) {
    val isActive: Boolean
        get() = eq.hasEffect || reverb.hasEffect

    val isDefault: Boolean
        get() = eq == ParametricEqConfig() && reverb == ReverbIrConfig()

    fun signatureToken(): String {
        if (!isActive) return "ms:off"
        return buildString {
            append("eq:")
            if (eq.hasEffect) {
                append("${eq.clampedLowCutHz}/${(eq.clampedLowGainDb * 10).roundToInt()}/")
                append("${eq.clampedMidFreqHz}/${(eq.clampedMidGainDb * 10).roundToInt()}/${(eq.clampedMidQ * 10).roundToInt()}/")
                append("${(eq.clampedHighGainDb * 10).roundToInt()}")
            } else {
                append("off")
            }
            append(";ir:")
            if (reverb.hasEffect) {
                append("${reverb.preset.id}/${reverb.clampedMixPercent}/${reverb.clampedPreDelayMs}/")
                append("${(reverb.clampedDecayScale * 10).roundToInt()}/${reverb.clampedDampingPercent}")
            } else {
                append("dry")
            }
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("eq", eq.toJson())
        put("reverb", reverb.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): LineMasteringStage {
            if (obj == null) return LineMasteringStage()
            return LineMasteringStage(
                eq = ParametricEqConfig.fromJson(obj.optJSONObject("eq")),
                reverb = ReverbIrConfig.fromJson(obj.optJSONObject("reverb")),
            )
        }
    }
}

/**
 * Pure Kotlin broadcast DSP engine implementing:
 *  - 4-stage parametric EQ (Butterworth HPF + low shelf + sweepable peaking mid + high shelf)
 *  - Exact transfer-function frequency response curve sampling for live UI visualization
 *  - Physically modeled acoustic impulse responses (Booth, Room, Hall, Plate, Slapback Echo)
 *  - Fast radix-2 FFT overlap-add convolution engine + soft peak ceiling limiter
 */
object MasteringDspStage {

    /** Process a mono 16-bit PCM clip through the parametric EQ and IR convolution stage. */
    fun applyMasteringStage(pcm: WavPcmData, stage: LineMasteringStage): WavPcmData {
        if (pcm.samples.isEmpty() || !stage.isActive) return pcm

        val sr = pcm.sampleRate.toDouble().coerceAtLeast(8000.0)
        var buf = DoubleArray(pcm.samples.size) { pcm.samples[it].toDouble() / 32_768.0 }

        // 1. Parametric Equalizer cascade
        if (stage.eq.hasEffect) {
            val filters = buildEqFilters(stage.eq, sr)
            for (filter in filters) {
                applyBiquad(buf, filter)
            }
        }

        // 2. Reverb / Echo Impulse Response convolution stage via FFT Overlap-Add
        if (stage.reverb.hasEffect) {
            val ir = generateImpulseResponse(stage.reverb, sr)
            if (ir.isNotEmpty()) {
                val wetFull = convolveOverlapAdd(buf, ir)
                // Allow a clean natural tail ring up to 1.2s without inflating clips endlessly
                val maxTailSamples = (sr * 1.2).roundToInt()
                val tailExtra = (ir.size - 1).coerceAtMost(maxTailSamples)
                val outLen = buf.size + tailExtra
                val mixed = DoubleArray(outLen)
                val wetFraction = stage.reverb.clampedMixPercent / 100.0
                val dryGain = sqrt(1.0 - wetFraction * 0.65)
                val wetGain = wetFraction * 1.15
                for (i in 0 until outLen) {
                    val drySample = if (i < buf.size) buf[i] else 0.0
                    val wetSample = if (i < wetFull.size) wetFull[i] else 0.0
                    // Smooth cosine fade on the final 40ms of tail so no abrupt cut occurs
                    val fadeOutSamples = (sr * 0.04).roundToInt().coerceAtLeast(1)
                    val fade = if (i >= outLen - fadeOutSamples && tailExtra > 0) {
                        val pos = (outLen - i).toDouble() / fadeOutSamples
                        pos.coerceIn(0.0, 1.0)
                    } else {
                        1.0
                    }
                    mixed[i] = (drySample * dryGain + wetSample * wetGain) * fade
                }
                buf = mixed
            }
        }

        // 3. Transparent broadcast peak limiter at -0.8 dBFS (0.912)
        var maxAbs = 0.0
        for (v in buf) {
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val limiter = if (maxAbs > 0.912) 0.912 / maxAbs else 1.0
        val out = ShortArray(buf.size) { idx ->
            (buf[idx] * limiter * 32_767.0).roundToInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return WavPcmData(pcm.sampleRate, out)
    }

    /** Compute the exact composite EQ magnitude response in dB at [freqHz] for live Canvas plots. */
    fun eqMagnitudeDbAt(eq: ParametricEqConfig, freqHz: Double, sampleRate: Double = 22_050.0): Double {
        if (!eq.enabled) return 0.0
        val filters = buildEqFilters(eq, sampleRate)
        var totalDb = 0.0
        for (f in filters) {
            totalDb += f.magnitudeDbAt(freqHz, sampleRate)
        }
        return totalDb.coerceIn(-18.0, 18.0)
    }

    /** Sample normalized impulse-response energy bars (0..1) for live IR envelope preview. */
    fun sampleIrEnvelope(config: ReverbIrConfig, bars: Int = 36): List<Float> {
        if (bars <= 0 || config.preset == ImpulseResponsePreset.DRY) {
            return List(bars.coerceAtLeast(1)) { 0f }
        }
        val ir = generateImpulseResponse(config, sampleRate = 8_000.0)
        if (ir.isEmpty()) return List(bars) { 0f }
        val step = (ir.size.toFloat() / bars).coerceAtLeast(1f)
        val raw = FloatArray(bars) { b ->
            val start = (b * step).toInt().coerceIn(0, ir.size - 1)
            val end = ((b + 1) * step).toInt().coerceIn(start + 1, ir.size)
            var peak = 0.0
            for (i in start until end) {
                val a = abs(ir[i])
                if (a > peak) peak = a
            }
            peak.toFloat()
        }
        val maxVal = raw.maxOrNull()?.coerceAtLeast(1e-5f) ?: 1f
        return raw.map { (it / maxVal).coerceIn(0f, 1f) }
    }

    /** Build a synthetic physically modeled mono impulse response for the chosen room/echo preset. */
    internal fun generateImpulseResponse(config: ReverbIrConfig, sampleRate: Double): DoubleArray {
        val preset = config.preset
        if (preset == ImpulseResponsePreset.DRY) return DoubleArray(0)

        val durationSec = (preset.baseDurationSec * config.clampedDecayScale).coerceIn(0.12f, 2.2f)
        val length = (sampleRate * durationSec).roundToInt().coerceAtLeast(64)
        val preDelaySamples = ((config.clampedPreDelayMs / 1000.0) * sampleRate).roundToInt()
            .coerceIn(0, (length / 3).coerceAtLeast(0))
        val ir = DoubleArray(length)

        val damping = config.clampedDampingPercent / 100.0
        val rng = Random(preset.id.hashCode())

        fun addTap(timeMs: Double, amp: Double) {
            val idx = preDelaySamples + ((timeMs / 1000.0) * sampleRate).roundToInt()
            if (idx in ir.indices) ir[idx] += amp
        }

        when (preset) {
            ImpulseResponsePreset.DRY -> Unit

            ImpulseResponsePreset.BOOTH -> {
                val taps = listOf(4.0 to 0.72, 9.5 to -0.52, 16.0 to 0.40, 23.0 to -0.31, 31.0 to 0.22, 42.0 to 0.16)
                taps.forEach { (ms, amp) -> addTap(ms, amp) }
                fillDiffuseTail(ir, preDelaySamples + (sampleRate * 0.012).roundToInt(), 11.5, 0.30, rng)
            }

            ImpulseResponsePreset.ROOM -> {
                val taps = listOf(7.0 to 0.70, 15.0 to -0.56, 24.0 to 0.48, 36.0 to -0.36, 51.0 to 0.29, 68.0 to 0.21, 86.0 to -0.15)
                taps.forEach { (ms, amp) -> addTap(ms, amp) }
                fillDiffuseTail(ir, preDelaySamples + (sampleRate * 0.018).roundToInt(), 7.8, 0.38, rng)
            }

            ImpulseResponsePreset.HALL -> {
                val taps = listOf(14.0 to 0.65, 29.0 to -0.55, 47.0 to 0.46, 71.0 to -0.40, 99.0 to 0.34, 132.0 to -0.27, 171.0 to 0.22)
                taps.forEach { (ms, amp) -> addTap(ms, amp) }
                fillDiffuseTail(ir, preDelaySamples + (sampleRate * 0.028).roundToInt(), 4.9, 0.42, rng)
            }

            ImpulseResponsePreset.PLATE -> {
                // Dense metallic onset right after pre-delay with smooth bright tail
                val taps = listOf(2.5 to 0.65, 5.2 to -0.60, 8.7 to 0.54, 13.1 to -0.48, 19.0 to 0.40)
                taps.forEach { (ms, amp) -> addTap(ms, amp) }
                fillDiffuseTail(ir, preDelaySamples + (sampleRate * 0.004).roundToInt(), 5.8, 0.48, rng)
            }

            ImpulseResponsePreset.SLAPBACK -> {
                // Broadcast slapback echo taps spaced ~120ms apart with decaying warmth
                val stepMs = 118.0 * config.clampedDecayScale.coerceIn(0.6f, 1.5f).toDouble()
                var amp = 0.85
                var t = 0.0
                repeat(4) {
                    if (it == 0) addTap(stepMs, amp)
                    else addTap(t, amp)
                    t = if (it == 0) stepMs * 2.0 else t + stepMs
                    amp *= 0.48
                }
                // Subtle room glue beneath echo taps
                fillDiffuseTail(ir, preDelaySamples + (sampleRate * 0.015).roundToInt(), 10.5, 0.08, rng)
            }
        }

        // Apply high-frequency damping low-pass filter reflecting wall/air absorption
        val cutoffHz = when (preset) {
            ImpulseResponsePreset.PLATE -> 9200.0 - 5000.0 * damping
            ImpulseResponsePreset.HALL -> 6800.0 - 4100.0 * damping
            ImpulseResponsePreset.SLAPBACK -> 6400.0 - 3800.0 * damping
            else -> 7600.0 - 4600.0 * damping
        }.coerceIn(1400.0, sampleRate * 0.44)
        applyBiquad(ir, Biquad.lowPass(sampleRate, cutoffHz, 0.707))
        // Clean DC/mud rumble below 120Hz in the wet reverb tail so broadcasts stay articulate
        applyBiquad(ir, Biquad.highPass(sampleRate, 120.0, 0.707))

        // Energy-normalize the IR so switching presets keeps consistent perceived wet loudness
        var sumSq = 0.0
        for (v in ir) sumSq += v * v
        val rms = sqrt(sumSq).coerceAtLeast(1e-6)
        val norm = 0.65 / rms
        for (i in ir.indices) ir[i] *= norm
        return ir
    }

    private fun fillDiffuseTail(
        ir: DoubleArray,
        startIdx: Int,
        decayRate: Double,
        scale: Double,
        rng: Random,
    ) {
        val tailLen = (ir.size - startIdx).coerceAtLeast(1)
        for (i in startIdx until ir.size) {
            val normT = (i - startIdx).toDouble() / tailLen
            val env = exp(-decayRate * normT)
            val noise = rng.nextDouble() * 2.0 - 1.0
            ir[i] += noise * env * scale
        }
    }

    // --------------------------------------------------------- FFT Overlap-Add Convolution

    private fun convolveOverlapAdd(signal: DoubleArray, ir: DoubleArray): DoubleArray {
        val outLen = signal.size + ir.size - 1
        val out = DoubleArray(outLen)

        // Choose radix-2 FFT size >= 2 * ir.size clamped to practical audio blocks (1024..4096)
        val blockSize = when {
            ir.size <= 512 -> 512
            ir.size <= 1024 -> 1024
            else -> 2048
        }
        var fftSize = 1
        while (fftSize < blockSize + ir.size - 1) fftSize = fftSize shl 1

        // For very large IRs (> 16384), cap IR FFT segments via partitioned overlap-add
        if (fftSize > 16384) {
            return convolvePartitioned(signal, ir, partitionSize = 2048)
        }

        val irRe = DoubleArray(fftSize)
        val irIm = DoubleArray(fftSize)
        ir.copyInto(irRe)
        fft(irRe, irIm, inverse = false)

        val blkRe = DoubleArray(fftSize)
        val blkIm = DoubleArray(fftSize)

        var pos = 0
        while (pos < signal.size) {
            val count = (signal.size - pos).coerceAtMost(blockSize)
            blkRe.fill(0.0)
            blkIm.fill(0.0)
            signal.copyInto(blkRe, destinationOffset = 0, startIndex = pos, endIndex = pos + count)
            fft(blkRe, blkIm, inverse = false)
            for (k in 0 until fftSize) {
                val re = blkRe[k] * irRe[k] - blkIm[k] * irIm[k]
                val im = blkRe[k] * irIm[k] + blkIm[k] * irRe[k]
                blkRe[k] = re
                blkIm[k] = im
            }
            fft(blkRe, blkIm, inverse = true)
            val copyLen = (outLen - pos).coerceAtMost(fftSize)
            for (i in 0 until copyLen) {
                out[pos + i] += blkRe[i]
            }
            pos += blockSize
        }
        return out
    }

    private fun convolvePartitioned(signal: DoubleArray, ir: DoubleArray, partitionSize: Int): DoubleArray {
        val outLen = signal.size + ir.size - 1
        val out = DoubleArray(outLen)
        val fftSize = partitionSize * 2
        val irPartitions = (ir.size + partitionSize - 1) / partitionSize

        val irPartRe = Array(irPartitions) { p ->
            val re = DoubleArray(fftSize)
            val start = p * partitionSize
            val end = (start + partitionSize).coerceAtMost(ir.size)
            ir.copyInto(re, destinationOffset = 0, startIndex = start, endIndex = end)
            val im = DoubleArray(fftSize)
            fft(re, im, inverse = false)
            re
        }
        val irPartIm = Array(irPartitions) { p ->
            val re = DoubleArray(fftSize)
            val start = p * partitionSize
            val end = (start + partitionSize).coerceAtMost(ir.size)
            ir.copyInto(re, destinationOffset = 0, startIndex = start, endIndex = end)
            val im = DoubleArray(fftSize)
            fft(re, im, inverse = false)
            im
        }

        val sigRe = DoubleArray(fftSize)
        val sigIm = DoubleArray(fftSize)
        val prodRe = DoubleArray(fftSize)
        val prodIm = DoubleArray(fftSize)

        var pos = 0
        while (pos < signal.size) {
            val count = (signal.size - pos).coerceAtMost(partitionSize)
            sigRe.fill(0.0)
            sigIm.fill(0.0)
            signal.copyInto(sigRe, destinationOffset = 0, startIndex = pos, endIndex = pos + count)
            fft(sigRe, sigIm, inverse = false)

            for (p in 0 until irPartitions) {
                val outPos = pos + p * partitionSize
                if (outPos >= outLen) break
                val hRe = irPartRe[p]
                val hIm = irPartIm[p]
                for (k in 0 until fftSize) {
                    prodRe[k] = sigRe[k] * hRe[k] - sigIm[k] * hIm[k]
                    prodIm[k] = sigRe[k] * hIm[k] + sigIm[k] * hRe[k]
                }
                fft(prodRe, prodIm, inverse = true)
                val copyLen = (outLen - outPos).coerceAtMost(fftSize)
                for (i in 0 until copyLen) {
                    out[outPos + i] += prodRe[i]
                }
            }
            pos += partitionSize
        }
        return out
    }

    /** In-place iterative Cooley-Tukey radix-2 FFT. Length must be a power of 2. */
    private fun fft(re: DoubleArray, im: DoubleArray, inverse: Boolean) {
        val n = re.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = re[i]; re[i] = re[j]; re[j] = tr
                val ti = im[i]; im[i] = im[j]; im[j] = ti
            }
        }
        var len = 2
        val sign = if (inverse) 1.0 else -1.0
        while (len <= n) {
            val ang = sign * 2.0 * PI / len
            val wLenRe = cos(ang)
            val wLenIm = sin(ang)
            var i = 0
            while (i < n) {
                var wRe = 1.0
                var wIm = 0.0
                val half = len shr 1
                for (k in 0 until half) {
                    val uRe = re[i + k]
                    val uIm = im[i + k]
                    val vRe = re[i + k + half] * wRe - im[i + k + half] * wIm
                    val vIm = re[i + k + half] * wIm + im[i + k + half] * wRe
                    re[i + k] = uRe + vRe
                    im[i + k] = uIm + vIm
                    re[i + k + half] = uRe - vRe
                    im[i + k + half] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
        if (inverse) {
            val invN = 1.0 / n
            for (i in 0 until n) {
                re[i] *= invN
                im[i] *= invN
            }
        }
    }

    // --------------------------------------------------------- JSON Persistence

    fun serializeLineMasteringStages(map: Map<String, LineMasteringStage>): String {
        val root = JSONObject()
        map.forEach { (lineId, stage) ->
            if (!stage.isDefault) {
                root.put(lineId, stage.toJson())
            }
        }
        return root.toString()
    }

    fun deserializeLineMasteringStages(rawJson: String?): Map<String, LineMasteringStage> {
        if (rawJson.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(rawJson)
            val result = mutableMapOf<String, LineMasteringStage>()
            root.keys().forEach { key ->
                val obj = root.optJSONObject(key) ?: return@forEach
                result[key] = LineMasteringStage.fromJson(obj)
            }
            result
        }.getOrDefault(emptyMap())
    }

    // --------------------------------------------------------- Parametric EQ Biquads

    private fun buildEqFilters(eq: ParametricEqConfig, sampleRate: Double): List<Biquad> = buildList {
        if (eq.clampedLowCutHz > 42) {
            add(Biquad.highPass(sampleRate, eq.clampedLowCutHz.toDouble(), 0.707))
        }
        if (abs(eq.clampedLowGainDb) >= 0.05f) {
            add(Biquad.lowShelf(sampleRate, 180.0, eq.clampedLowGainDb.toDouble()))
        }
        if (abs(eq.clampedMidGainDb) >= 0.05f) {
            add(Biquad.peaking(sampleRate, eq.clampedMidFreqHz.toDouble(), eq.clampedMidQ.toDouble(), eq.clampedMidGainDb.toDouble()))
        }
        if (abs(eq.clampedHighGainDb) >= 0.05f) {
            add(Biquad.highShelf(sampleRate, 5500.0, eq.clampedHighGainDb.toDouble()))
        }
    }

    private fun applyBiquad(buf: DoubleArray, c: Biquad) {
        var x1 = 0.0
        var x2 = 0.0
        var y1 = 0.0
        var y2 = 0.0
        for (i in buf.indices) {
            val x0 = buf[i]
            val y0 = c.b0 * x0 + c.b1 * x1 + c.b2 * x2 - c.a1 * y1 - c.a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = y0
            buf[i] = y0
        }
    }

    private class Biquad(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double,
    ) {
        fun magnitudeDbAt(freqHz: Double, sampleRate: Double): Double {
            val w = 2.0 * PI * freqHz.coerceIn(10.0, sampleRate * 0.49) / sampleRate
            val cw = cos(w)
            val sw = sin(w)
            val c2w = cos(2.0 * w)
            val s2w = sin(2.0 * w)
            val numRe = b0 + b1 * cw + b2 * c2w
            val numIm = -(b1 * sw + b2 * s2w)
            val denRe = 1.0 + a1 * cw + a2 * c2w
            val denIm = -(a1 * sw + a2 * s2w)
            val magSq = (numRe * numRe + numIm * numIm) / max(denRe * denRe + denIm * denIm, 1e-18)
            return 10.0 * log10(max(magSq, 1e-12))
        }

        companion object {
            fun highPass(sr: Double, freq: Double, q: Double): Biquad {
                val w0 = 2.0 * PI * (freq.coerceIn(20.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 + cw) / 2.0) / a0,
                    b1 = (-(1.0 + cw)) / a0,
                    b2 = ((1.0 + cw) / 2.0) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }

            fun lowPass(sr: Double, freq: Double, q: Double): Biquad {
                val w0 = 2.0 * PI * (freq.coerceIn(40.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha
                return Biquad(
                    b0 = ((1.0 - cw) / 2.0) / a0,
                    b1 = (1.0 - cw) / a0,
                    b2 = ((1.0 - cw) / 2.0) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha) / a0,
                )
            }

            fun peaking(sr: Double, freq: Double, q: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(40.0, sr * 0.45)) / sr
                val alpha = sin(w0) / (2.0 * q)
                val cw = cos(w0)
                val a0 = 1.0 + alpha / a
                return Biquad(
                    b0 = (1.0 + alpha * a) / a0,
                    b1 = (-2.0 * cw) / a0,
                    b2 = (1.0 - alpha * a) / a0,
                    a1 = (-2.0 * cw) / a0,
                    a2 = (1.0 - alpha / a) / a0,
                )
            }

            fun lowShelf(sr: Double, freq: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(30.0, sr * 0.4)) / sr
                val cw = cos(w0)
                val alpha = sin(w0) / 2.0 * sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) + (a - 1.0) * cw + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) - (a - 1.0) * cw + twoSqrtAAlpha)) / a0,
                    b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cw)) / a0,
                    b2 = (a * ((a + 1.0) - (a - 1.0) * cw - twoSqrtAAlpha)) / a0,
                    a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cw)) / a0,
                    a2 = ((a + 1.0) + (a - 1.0) * cw - twoSqrtAAlpha) / a0,
                )
            }

            fun highShelf(sr: Double, freq: Double, gainDb: Double): Biquad {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * (freq.coerceIn(100.0, sr * 0.45)) / sr
                val cw = cos(w0)
                val alpha = sin(w0) / 2.0 * sqrt(2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) - (a - 1.0) * cw + twoSqrtAAlpha
                return Biquad(
                    b0 = (a * ((a + 1.0) + (a - 1.0) * cw + twoSqrtAAlpha)) / a0,
                    b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cw)) / a0,
                    b2 = (a * ((a + 1.0) + (a - 1.0) * cw - twoSqrtAAlpha)) / a0,
                    a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cw)) / a0,
                    a2 = ((a + 1.0) - (a - 1.0) * cw - twoSqrtAAlpha) / a0,
                )
            }
        }
    }
}
