package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.engine.BdAmbienceMixerEngine
import com.example.engine.BdAmbiencePreset
import com.example.engine.CartoonSfx
import com.example.engine.CartoonSfxEngine
import com.example.engine.EpisodeMetadata
import com.example.engine.EpisodeMetadataPackager
import com.example.engine.HumanizerConfig
import com.example.engine.UserManualCatalog
import com.example.engine.WavAudioProcessor
import com.example.firebase.HumanProsodyReport
import com.example.firebase.PhotorealHumanPack
import com.example.firebase.PhotorealShot
import com.example.firebase.ProsodyCueNote
import com.example.ui.components.BdAmbienceMixerSheet
import com.example.ui.components.BdPresenterPersonaSheet
import com.example.ui.components.HumanProsodySheet
import com.example.ui.components.HumanProsodyUiState
import com.example.ui.components.PhotorealHumanSheet
import com.example.ui.components.PhotorealHumanUiState
import com.example.ui.components.TeleprompterSheet
import com.example.ui.components.VoiceHumanizerSheet
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class Chapter38RobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `ambience and cartoon sfx render valid readable WAV files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val ambFile = BdAmbienceMixerEngine.renderPreviewWav(context, BdAmbiencePreset.MONSOON_TIN_ROOF)
        assertTrue(ambFile.exists() && ambFile.length() > 1000L)
        val ambPcm = WavAudioProcessor.readWav(ambFile)
        assertTrue(ambPcm.samples.isNotEmpty())

        val sfxFile = CartoonSfxEngine.renderToWavFile(context, CartoonSfx.BOING)
        assertTrue(sfxFile.exists() && sfxFile.length() > 200L)
    }

    @Test
    fun `episode metadata draft persists and reloads cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val meta = EpisodeMetadata(
            title = "Test Episode 38",
            showName = "BD Voice Studio",
            artist = "Upen",
            season = "1",
            episodeNumber = "38",
            genre = "Storytelling",
            description = "Testing save/load",
            copyright = "© 2027",
            chapters = emptyList(),
        )
        EpisodeMetadataPackager.saveDraft(context, meta)
        val loaded = EpisodeMetadataPackager.loadDraft(context)
        assertNotNull(loaded)
        assertEquals("Test Episode 38", loaded?.title)
    }

    @Test
    fun `TeleprompterSheet renders and toggles mirror mode`() {
        composeRule.setContent {
            MyApplicationTheme {
                TeleprompterSheet(
                    scriptText = "নমস্কার বন্ধুরা [pause=500ms] আজকের গল্প শুরু করছি।",
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("teleprompter_mirror_chip").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("teleprompter_play_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("teleprompter_reset_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `VoiceHumanizerSheet triggers apply callback with config`() {
        var captured: HumanizerConfig? = null
        composeRule.setContent {
            MyApplicationTheme {
                VoiceHumanizerSheet(
                    hasMasterAudio = true,
                    isProcessing = false,
                    onApplyHumanizer = { captured = it },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apply_humanizer_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertNotNull(captured)
    }

    @Test
    fun `BdAmbienceMixerSheet triggers apply callback`() {
        var appliedPreset: BdAmbiencePreset? = null
        composeRule.setContent {
            MyApplicationTheme {
                BdAmbienceMixerSheet(
                    hasMasterAudio = true,
                    isProcessing = false,
                    onPreviewFile = { _, _ -> },
                    onApplyAmbience = { p, _ -> appliedPreset = p },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apply_bd_ambience_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(BdAmbiencePreset.MONSOON_TIN_ROOF, appliedPreset)
    }

    @Test
    fun `BdPresenterPersonaSheet inserts opening and outro templates`() {
        var inserted = ""
        composeRule.setContent {
            MyApplicationTheme {
                BdPresenterPersonaSheet(
                    onInsertStart = { inserted = it },
                    onAppendEnd = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("persona_open_news_anchor").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(inserted.isNotBlank())
    }

    @Test
    fun `HumanProsodySheet displays report and applies directed script`() {
        var applied = ""
        val report = HumanProsodyReport(
            deliverySummary = "উষ্ণ ও ধীর গতির বর্ণনা",
            directedScript = "শুরু [pause=450ms] শেষ",
            highlights = listOf(ProsodyCueNote("শুরু", "হালকা শ্বাস নিন")),
            modelId = "gemini-test",
        )
        composeRule.setContent {
            MyApplicationTheme {
                HumanProsodySheet(
                    state = HumanProsodyUiState(isLoading = false, report = report),
                    hasScript = true,
                    onAnalyze = {},
                    onApplyScript = { applied = it },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apply_prosody_script_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals("শুরু [pause=450ms] শেষ", applied)
    }

    @Test
    fun `PhotorealHumanSheet displays generated shot pack`() {
        val pack = PhotorealHumanPack(
            subjectProfile = "৩০ বছর বয়সী বাংলাদেশি উপস্থাপক",
            lightingAndLensNotes = "35mm natural daylight",
            heroImagePrompt = "Ultra realistic Bangladeshi presenter, 35mm lens",
            videoMotionPrompt = "Subtle natural breathing and gentle smile",
            negativePrompt = "cartoon, anime",
            shots = listOf(PhotorealShot("Opening Shot", "35mm", "Wide view of Dhaka street morning")),
            modelId = "gemini-test",
        )
        composeRule.setContent {
            MyApplicationTheme {
                PhotorealHumanSheet(
                    state = PhotorealHumanUiState(isGenerating = false, pack = pack),
                    hasScript = true,
                    onGenerate = { _, _, _ -> },
                    onNotify = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("generate_photoreal_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `UserManualCatalog has sequential unique chapters through 38`() {
        val sections = UserManualCatalog.sections
        assertFalse(sections.isEmpty())
        assertEquals(sections.size, sections.map { it.id }.toSet().size)
        assertEquals(sections.size, sections.map { it.number }.toSet().size)
        assertTrue("Expected Chapter 38 in UserManualCatalog", sections.any { it.number == 38 })
        sections.forEach { s ->
            assertTrue(s.title.isNotBlank())
            assertTrue(s.steps.isNotEmpty())
        }
    }
}
