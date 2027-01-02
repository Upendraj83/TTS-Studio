package com.example

import com.example.engine.BdAmbienceMixerEngine
import com.example.engine.BdAmbiencePreset
import com.example.engine.BdPresenterPersonas
import com.example.engine.CartoonSfx
import com.example.engine.CartoonSfxEngine
import com.example.engine.ExciterConfig
import com.example.engine.HarmonicExciterEngine
import com.example.engine.HumanizerConfig
import com.example.engine.HumanizerPreset
import com.example.engine.NoiseGateConfig
import com.example.engine.NoiseGateEngine
import com.example.engine.ReadabilityAnalyzer
import com.example.engine.TeaserCutterEngine
import com.example.engine.VoiceHumanizerEngine
import com.example.engine.WavPcmData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class StudioEnginesUnitTest {

    private fun sineWave(sampleRate: Int = 24000, seconds: Float = 1.0f, freqHz: Double = 220.0, amp: Float = 0.5f): WavPcmData {
        val len = (sampleRate * seconds).toInt()
        val samples = ShortArray(len) { i ->
            (sin(2.0 * PI * freqHz * i / sampleRate) * amp * 32767f).toInt().toShort()
        }
        return WavPcmData(sampleRate, samples)
    }

    @Test
    fun `VoiceHumanizerEngine handles empty PCM and all presets without overflow`() {
        val empty = WavPcmData(24000, ShortArray(0))
        assertEquals(0, VoiceHumanizerEngine.applyHumanizer(empty, HumanizerConfig()).samples.size)

        val pcm = sineWave(seconds = 1.2f, amp = 0.95f)
        for (preset in HumanizerPreset.entries) {
            val out = VoiceHumanizerEngine.applyHumanizer(pcm, preset.config)
            assertEquals(pcm.sampleRate, out.sampleRate)
            assertEquals(pcm.samples.size, out.samples.size)
            assertTrue("Preset ${preset.label} produced silent output", out.samples.any { abs(it.toInt()) > 500 })
        }
    }

    @Test
    fun `VoiceHumanizerEngine injects gentle breath before speech after silence`() {
        val sr = 24000
        val silence = ShortArray(sr) // 1s silence (> 420ms)
        val tone = ShortArray(sr / 2) { i -> (sin(2.0 * PI * 300.0 * i / sr) * 18000).toInt().toShort() }
        val combined = WavPcmData(sr, silence + tone)

        val out = VoiceHumanizerEngine.applyHumanizer(
            combined,
            HumanizerConfig(microPitchDepth = 0.2f, proximityWarmthDb = 2f, breathAmount = 0.8f, softDriftRateHz = 0.35f),
        )
        // Region right before speech starts (~0.80s - 0.94s) should have subtle breath energy > 0
        val breathSlice = out.samples.slice((sr * 0.78).toInt() until (sr * 0.94).toInt())
        assertTrue("Expected subtle inhale breath air before speech", breathSlice.any { abs(it.toInt()) > 5 })
    }

    @Test
    fun `BdAmbienceMixerEngine synthesizes and mixes all 6 presets cleanly`() {
        val empty = WavPcmData(24000, ShortArray(0))
        assertEquals(0, BdAmbienceMixerEngine.mixOntoMaster(empty, BdAmbiencePreset.MONSOON_TIN_ROOF).samples.size)

        val voice = sineWave(seconds = 2.0f, amp = 0.7f)
        val ids = BdAmbiencePreset.entries.map { it.id }.toSet()
        assertEquals(6, ids.size)

        for (preset in BdAmbiencePreset.entries) {
            val bed = BdAmbienceMixerEngine.synthesizeBed(preset, 24000, 24000)
            assertTrue("Bed ${preset.label} contains NaN/Infinite", bed.all { it.isFinite() })
            assertTrue("Bed ${preset.label} is silent", bed.any { abs(it) > 0.001f })

            val mixed = BdAmbienceMixerEngine.mixOntoMaster(voice, preset, levelDb = -18f)
            assertEquals(voice.sampleRate, mixed.sampleRate)
            assertEquals(voice.samples.size, mixed.samples.size)
            assertTrue(mixed.samples.any { abs(it.toInt()) > 1000 })
        }
    }

    @Test
    fun `BdAmbienceMixerEngine soft limiter prevents wraparound on hot input`() {
        val hot = WavPcmData(24000, ShortArray(24000) { Short.MAX_VALUE })
        val mixed = BdAmbienceMixerEngine.mixOntoMaster(hot, BdAmbiencePreset.DHAKA_RICKSHAW_BELL, levelDb = -6f)
        assertTrue("Soft limiter should keep hot signal positive", mixed.samples.all { it >= 0 })
    }

    @Test
    fun `BdPresenterPersonas has 7 unique complete Bangladeshi roles`() {
        val all = BdPresenterPersonas.all
        assertEquals(7, all.size)
        assertEquals(7, all.map { it.id }.toSet().size)
        all.forEach { p ->
            assertTrue(p.title.isNotBlank())
            assertTrue(p.bnTitle.isNotBlank())
            assertTrue(p.toneGuide.isNotBlank())
            assertTrue(p.recommendedSettings.isNotBlank())
            assertTrue(p.openingTemplate.isNotBlank())
            assertTrue(p.closingTemplate.isNotBlank())
        }
    }

    @Test
    fun `CartoonSfxEngine synthesizes all cartoon SFX presets`() {
        CartoonSfx.entries.forEach { sfx ->
            val pcm = CartoonSfxEngine.synthesize(sfx)
            assertTrue("SFX ${sfx.name} should not be empty", pcm.samples.isNotEmpty())
            assertTrue("SFX ${sfx.name} should be audible", pcm.samples.any { abs(it.toInt()) > 100 })
        }
    }

    @Test
    fun `NoiseGateEngine, HarmonicExciterEngine, TeaserCutterEngine and ReadabilityAnalyzer work`() {
        val sr = 24000
        val noise = ShortArray(sr) { if (it % 2 == 0) 20 else -20 }
        val speech = ShortArray(sr * 3) { i -> (sin(2.0 * PI * 440.0 * i / sr) * 18000).toInt().toShort() }
        val pcm = WavPcmData(sr, noise + speech)

        val gated = NoiseGateEngine.applyNoiseGate(pcm, NoiseGateConfig())
        assertEquals(pcm.samples.size, gated.pcm.samples.size)

        val excited = HarmonicExciterEngine.applyExciter(pcm, ExciterConfig())
        assertEquals(pcm.samples.size, excited.samples.size)

        val highlights = TeaserCutterEngine.detectHighlights(pcm, clipDurationSec = 1, maxCandidates = 2)
        assertTrue(highlights.isNotEmpty())
        val first = highlights.first()
        val sliced = TeaserCutterEngine.sliceWithFades(pcm, first.startMs, first.durationMs)
        assertTrue(sliced.samples.isNotEmpty())

        val report = ReadabilityAnalyzer.analyze("আজ আমরা খুব সহজভাবে একটি সুন্দর গল্প শুনব। এটি সবার ভালো লাগবে।")
        assertTrue(report.totalWords > 5)
        assertTrue(report.sentenceCount >= 2)
    }
}
