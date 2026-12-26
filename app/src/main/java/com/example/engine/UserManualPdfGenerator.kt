package com.example.engine

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Accent palette token used both in-app and when rendering the downloadable PDF manual. */
enum class ManualAccent(val hex: Int) {
    CYAN(Color.parseColor("#00A3CC")),
    VIOLET(Color.parseColor("#7B2CBF")),
    MINT(Color.parseColor("#00A86B")),
    AMBER(Color.parseColor("#D98200")),
}

/** Single structured chapter of the TTS+Voice Studio Pro+AI user manual. */
data class ManualSection(
    val id: String,
    val number: Int,
    val category: String,
    val title: String,
    val summary: String,
    val steps: List<String>,
    val proTip: String,
    val accent: ManualAccent,
)

/** Single source of truth powering both the interactive Help screen and the exported PDF manual. */
object UserManualCatalog {

    const val APP_TITLE = "TTS+Voice Studio Pro+AI"
    const val MANUAL_SUBTITLE = "Complete User Manual & Production Guide"
    const val PDF_FILE_NAME = "TTS_Voice_Studio_Pro_AI_User_Manual.pdf"

    val sections: List<ManualSection> = listOf(
        ManualSection(
            id = "getting_started",
            number = 1,
            category = "Basics",
            title = "Getting Started, Tour & Navigation",
            summary = "Navigate the studio workspace, top-bar overflow menu, interactive tour, engine status, and cloud sync.",
            steps = listOf(
                "Sign in with your Google account when prompted to enable real-time cloud backup and cross-device sync via Firestore.",
                "On first launch, step through the 4-part First-Run Tour—or tap Load Sample Podcast Project on the final step to jump straight into a ready-to-render demo.",
                "Use the bottom navigation bar (or left navigation rail on tablets and foldables) to switch between Studio, Dialogue, AI Lab, Projects, and Voices.",
                "Check the status pill in the top bar. If the TTS engine reports an issue, tap the status pill to retry initialization immediately.",
                "Tap the overflow menu (⋮) in the top-right corner to access History, Help & User Manual, replay the First-Run Tour, or Sign Out.",
            ),
            proTip = "The mini-player bar stays docked above the navigation bar while audio plays, allowing quick pause, loop, and playback speed changes from any screen.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "studio",
            number = 2,
            category = "Studio",
            title = "Single Voice Studio & Audio Cleanup",
            summary = "Draft scripts, apply cloned speaker DSP, master output, then reduce noise and trim silence in one screen.",
            steps = listOf(
                "Type or paste your script into the editor, or use the AI Script Helper to draft new narration, rewrite tone, or translate copy.",
                "Pick a device voice or apply a built-in/custom preset. Adjust Speaking Rate, Pitch Shift, and Output Gain sliders for precise delivery.",
                "When you have saved trained models from Voice Cloning Studio, select a Cloned Speaker DSP chip inside Voice & Expression to apply its learned EQ, room IR, and breathiness during synthesis.",
                "Import or export offline TTSP1 preset share codes to back up or share vocal tuning settings with collaborators.",
                "Choose a Mastering Preset (Clean, Podcast, Broadcast, Warm, etc.) and optional loudness normalization target, then tap Generate Speech & Subtitles.",
                "After rendering, use the Noise Reduction & Trimmer panel to dial in adaptive noise reduction, toggle the 80 Hz Rumble Cut, drag Trim Start/End sliders, or tap Auto-Trim to remove dead air.",
                "Tap Apply Cleanup to render the cleaned clip, Restore Original anytime to revert non-destructively, or export WAV/M4A with synced SRT/VTT captions.",
            ),
            proTip = "Original synthesized audio is backed up automatically before your first cleanup edit, so you can experiment freely with noise reduction and trim bounds.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "dialogue",
            number = 3,
            category = "Dialogue",
            title = "Multi-Speaker Dialogue Lab",
            summary = "Script natural back-and-forth conversations across cast presets, cloned speaker models, and emotions.",
            steps = listOf(
                "Start from a built-in dialogue template, generate a script with AI Write, or add alternating speaker lines manually.",
                "Assign a distinct voice preset or neural voice profile to each character using the Speaker Casting deck.",
                "Bind any saved Cloned Speaker DSP model directly to individual speakers via the Cloned Speaker DSP chip strip so each character inherits their adapted voice tone and acoustics.",
                "Fine-tune per-turn emotion, pacing, and pauses, reorder or duplicate turns, or switch seamlessly between Conversation bubbles and Raw Script view.",
                "Render the full conversation into one balanced WAV/M4A track with synchronized SRT/VTT captions, or tap Save as Project to open it in the full timeline mixer.",
            ),
            proTip = "Combining a base device voice cast preset with a Cloned Speaker DSP chip gives each character distinct vocal EQ and acoustic space in multi-speaker mixes.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "transcribe_live",
            number = 4,
            category = "AI Lab",
            title = "Audio Transcription & Live Voice",
            summary = "Transcribe microphone recordings or audio files with timestamps, translate them, and hold live AI voice chats.",
            steps = listOf(
                "Open AI Lab and select the Transcribe tab. Enter an optional language hint and toggle timestamps/speaker labels.",
                "Tap Record to capture speech live from your microphone, or import an audio file (up to 18 MB) using the zero-permission file picker.",
                "Watch the verbatim transcript stream in real time with automatic model failover for reliability.",
                "Use Translate to convert transcripts to another language while preserving speaker labels and [MM:SS] timestamps.",
                "Send any finished transcript directly to Studio for narration or Dialogue Lab for multi-speaker editing, or delete saved cloud transcripts.",
                "Switch to the Live tab to select a voice, customize the system prompt, and start a real-time interruptible bidirectional voice conversation.",
            ),
            proTip = "All saved transcriptions sync automatically to your account so you can review or reuse them on another device.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "music_lab",
            number = 5,
            category = "AI Lab",
            title = "AI Music Lab",
            summary = "Generate custom background beds, loops, and soundtracks powered by Lyria models.",
            steps = listOf(
                "Open AI Lab > Music and pick your model: Lyria 4 (full tracks & audio references), Lyria 3.5 (image-to-music), or Lyria 3 Clip (fast 30s loops).",
                "Describe the mood, tempo, genre, and instrumentation in the prompt box. Toggle Instrumental Only for voiceover-friendly beds.",
                "Optionally attach a reference image or audio clip to guide style and atmosphere.",
                "Tap Generate Music to synthesize and preview your track inside the integrated waveform player.",
                "Reuse your latest generated music track directly as background music inside any Project timeline.",
            ),
            proTip = "Pair instrumental Lyria tracks with automatic ducking inside Projects so music smoothly dips whenever speech begins.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "voice_lab",
            number = 6,
            category = "Voice Lab",
            title = "Voice Embeddings & Acoustic Analysis",
            summary = "Record or import voice samples to extract acoustic fingerprints and match optimal neural profiles.",
            steps = listOf(
                "Open AI Lab > Voice Lab and record at least 2 seconds of clear speech, or import a WAV/MP3/M4A reference sample.",
                "Review extracted metrics including fundamental pitch (F0), spectral centroid, RMS/peak levels, voiced ratio, and overall quality score.",
                "Inspect the 16-band spectral embedding chart and compare any two saved embeddings side by side.",
                "Tap AI Analyze to run multimodal Gemini analysis for vocal persona description, accent/language detection, and recommended rate/pitch offsets.",
                "Save embeddings to your cloud library or apply their tuned parameters directly inside Studio.",
            ),
            proTip = "Record in a quiet room roughly 6–8 inches from the microphone to maximize voiced ratio and embedding accuracy.",
            accent = ManualAccent.AMBER,
        ),
        ManualSection(
            id = "cloning",
            number = 7,
            category = "Cloning",
            title = "Voice Cloning Studio",
            summary = "Train and fine-tune custom few-shot speaker models and deploy them across every production screen.",
            steps = listOf(
                "Open AI Lab > Cloning, name your custom speaker model, and pick a base device voice to adapt.",
                "Build a reference dataset of 1 to 8 clean clips by recording live takes or importing audio files. Check per-clip SNR and quality scores.",
                "Tap AI Analyze to generate persona traits, accent/cadence analysis, recording tips, and suggested warmth/breathiness offsets.",
                "Adjust adaptation controls: Steps/Epochs (4–24), Adaptation Strength, Prosody Match Weight, Chest Warmth, and Air/Breathiness.",
                "Tap Train Model and observe the live convergence loss curve, similarity gauge, target vs adapted spectrum overlay, and 5-band learned EQ curve.",
                "Enter a test sentence and tap Synthesize Preview to audition your model with its learned EQ, room IR, and breathiness DSP applied.",
                "Save your trained model (versioned and synced to Firestore across devices), reload it to fine-tune higher versions, deploy it as a preset, or select it directly inside Studio, Dialogue Lab, and Project timelines.",
            ),
            proTip = "Three or more consistent clips with high inter-clip similarity produce tighter convergence and more natural learned EQ curves.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "projects_mixer",
            number = 8,
            category = "Projects",
            title = "Projects & Timeline Mixer",
            summary = "Produce long-form episodes with sample templates, per-line clone DSP, emotions, parametric EQ, and reverb.",
            steps = listOf(
                "Create a new project, import a multi-speaker script, or tap Load Sample Podcast Project when starting out to explore a pre-configured 2-speaker episode.",
                "Use Undo and Redo freely while editing lines, emotions, mastering stages, pause gaps, or speaker gains in the interactive overview scrubber.",
                "Expand any timeline block to tune Emotional Modulation (Neutral, Joy, Anger, Sadness, Whisper), intensity, rate, pitch, and post-line pause.",
                "Bind a trained Cloned Speaker DSP model to any individual line via the Clone chip strip below each mixer block to apply its learned vocal shaping when previewing or mixing.",
                "Enable Parametric EQ (low-cut, low shelf, mid peak/Q, high shelf) and Reverb/Echo Impulse Response (Booth, Room, Hall, Plate, Slapback) per block.",
                "Run AI Auto-Director to suggest expressive emotion, pacing, EQ, and acoustic space settings automatically, then add ducked background music and render the master mix.",
                "Toggle A/B Raw vs Mastered comparison playback and generate AI Show Notes with timestamped chapters aligned to your timeline cues.",
            ),
            proTip = "Keep most narration lines on Neutral + Broadcast EQ + Booth reverb, reserving Hall, Plate, or Slapback for dramatic highlights.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "realtime_analyzer",
            number = 9,
            category = "Monitoring",
            title = "Real-Time Spectrum, Scope & VU Meters",
            summary = "Monitor live 28-band FFT frequencies, oscilloscope waveforms, and broadcast VU/Peak levels at 60 fps.",
            steps = listOf(
                "Start playing any rendered master mix or tap a timeline block to preview an individual line take—the live analyzer activates automatically inside the Project Timeline.",
                "Use the Show/Hide FFT/VU toggle chip in the Timeline header to expand or collapse the analyzer panel anytime.",
                "Switch between three hardware-styled display modes: Dual (FFT + oscilloscope ribbon), FFT (28-band logarithmic spectrum from 65 Hz to 10 kHz), and Scope (live time-domain waveform).",
                "Watch the dominant frequency readout (Hz) and floating peak-hold caps to verify vocal chest warmth, mid presence, and high-frequency clarity.",
                "Monitor the dual broadcast LED meters underneath: VU tracks smooth RMS loudness while PK tracks instantaneous peaks with peak-hold ticks and a red CLIP indicator at >= -0.5 dBFS.",
                "The same live real-time analyzer is also built directly into the audio player across Single Studio, Dialogue Lab, Voice Lab, and Cloning previews with zero microphone permissions required.",
            ),
            proTip = "If the red CLIP LED flashes during loud passages, lower Output Gain or enable a Mastering loudness target such as -16 dB (Podcast) before exporting.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "exports_sync",
            number = 10,
            category = "Exports",
            title = "Subtitles, Audiograms & Cloud Sync",
            summary = "Deliver broadcast-ready packages including SRT/VTT captions, vertical MP4 videos, ZIP bundles, and backups.",
            steps = listOf(
                "Export synchronized SRT or VTT subtitle files directly from your rendered project or single-voice synthesis output.",
                "Create a 9:16 vertical MP4 Audiogram video with animated PCM-synced waveform bars, speaker pills, progress indicator, and burned-in captions.",
                "Use the Publishing Bundle exporter to generate a single ZIP archive containing master audio, captions, and show notes.",
                "Save master M4A/WAV audio straight to your device using the system document picker with zero broad storage permissions.",
                "Export or import full JSON backups, and use Cloud Sync to reconcile offline edits with your real-time Firestore workspace.",
            ),
            proTip = "Every project, custom preset, voice embedding, and trained speaker model automatically syncs across devices signed into the same Google account.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "troubleshooting",
            number = 11,
            category = "Support",
            title = "Troubleshooting & Best Practices",
            summary = "Resolve common microphone, synthesis, analyzer, import, and sync issues quickly.",
            steps = listOf(
                "Microphone blocked: Grant the Microphone permission when prompted, or re-enable it in Android Settings > Apps > TTS+Voice Studio Pro+AI > Permissions.",
                "Recording conflicts: Stop an active recording in Transcribe, Voice Lab, or Cloning before starting another microphone capture.",
                "Audio file rejected: Inline AI uploads (transcription and voice analysis) must be 18 MB or smaller. Trim long recordings and retry.",
                "Visualizer shows idle: The real-time FFT/VU analyzer decodes uncompressed WAV playback directly. Render/play a WAV clip or line take to see live spectrum animation.",
                "No Google account found: Add a Google account in device Settings if interactive Google Sign-In reports missing credentials.",
                "TTS engine unavailable: Tap the status pill in the top bar to retry engine initialization, or verify an Android TTS voice pack is installed.",
                "Replay onboarding or PDF: Open the top-right overflow menu (⋮) anytime to replay the First-Run Tour or download a fresh copy of this PDF manual.",
            ),
            proTip = "If cloud sync shows an error badge, verify internet connectivity and tap Sync in Projects to push any offline drafts once reconnected.",
            accent = ManualAccent.AMBER,
        ),
    )
}

/**
 * Generates a professionally typeset, printable multi-page US Letter PDF user manual
 * using Android's native [PdfDocument] API with zero external dependencies.
 */
object UserManualPdfGenerator {

    private const val PAGE_WIDTH = 612   // 8.5 in * 72 pt
    private const val PAGE_HEIGHT = 792  // 11 in * 72 pt
    private const val MARGIN_X = 46f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2f)
    private const val TOP_Y = 58f
    private const val BOTTOM_Y = PAGE_HEIGHT - 54f

    private val darkBg = Color.parseColor("#0B0F17")
    private val darkCard = Color.parseColor("#141A29")
    private val cyan = Color.parseColor("#00D2FF")
    private val violet = Color.parseColor("#9D4EDD")
    private val mint = Color.parseColor("#00F59B")
    private val inkPrimary = Color.parseColor("#111827")
    private val inkSecondary = Color.parseColor("#4B5563")
    private val inkMuted = Color.parseColor("#6B7280")
    private val ruleColor = Color.parseColor("#E5E7EB")
    private val tipBg = Color.parseColor("#F3F6FB")

    suspend fun generatePdf(context: Context): File = withContext(Dispatchers.IO) {
        val outDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outFile = File(outDir, UserManualCatalog.PDF_FILE_NAME)

        val dateLabel = SimpleDateFormat("MMMM d, yyyy", Locale.US).format(Date())
        val document = PdfDocument()

        try {
            // Render cover page first
            renderCoverPage(document, dateLabel)

            // Render content pages dynamically with proper pagination
            var pageNumber = 2
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas
            drawContentHeader(canvas)
            var cursorY = TOP_Y + 12f

            fun startNewPage() {
                drawFooter(canvas, pageNumber)
                document.finishPage(page)
                pageNumber++
                pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                page = document.startPage(pageInfo)
                canvas = page.canvas
                drawContentHeader(canvas)
                cursorY = TOP_Y + 12f
            }

            UserManualCatalog.sections.forEach { section ->
                val estimatedMinHeight = 140f
                if (cursorY + estimatedMinHeight > BOTTOM_Y) {
                    startNewPage()
                }

                // Accent bar + Chapter badge + Title
                val accentColor = section.accent.hex
                val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
                canvas.drawRoundRect(
                    RectF(MARGIN_X, cursorY, MARGIN_X + 26f, cursorY + 20f),
                    5f,
                    5f,
                    badgePaint,
                )
                val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 10f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(
                    section.number.toString().padStart(2, '0'),
                    MARGIN_X + 13f,
                    cursorY + 13.5f,
                    badgeTextPaint,
                )

                val catPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    letterSpacing = 0.08f
                }
                canvas.drawText(section.category.uppercase(Locale.US), MARGIN_X + 36f, cursorY + 7f, catPaint)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkPrimary
                    textSize = 14.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                canvas.drawText(section.title, MARGIN_X + 36f, cursorY + 21f, titlePaint)
                cursorY += 32f

                // Summary
                val summaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkSecondary
                    textSize = 9.8f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
                }
                val summaryLines = wrapText(section.summary, summaryPaint, CONTENT_WIDTH)
                summaryLines.forEach { line ->
                    if (cursorY > BOTTOM_Y - 20f) startNewPage()
                    canvas.drawText(line, MARGIN_X, cursorY, summaryPaint)
                    cursorY += 13.5f
                }
                cursorY += 6f

                // Divider under header
                val dividerPaint = Paint().apply {
                    color = ruleColor
                    strokeWidth = 0.8f
                }
                canvas.drawLine(MARGIN_X, cursorY, MARGIN_X + CONTENT_WIDTH, cursorY, dividerPaint)
                cursorY += 12f

                // Steps
                val stepNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = 9.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkPrimary
                    textSize = 9.6f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }

                section.steps.forEachIndexed { idx, step ->
                    val stepLines = wrapText(step, bodyPaint, CONTENT_WIDTH - 22f)
                    val needed = stepLines.size * 13.5f + 5f
                    if (cursorY + needed > BOTTOM_Y) {
                        startNewPage()
                    }
                    canvas.drawText("${idx + 1}.", MARGIN_X + 2f, cursorY, stepNumPaint)
                    stepLines.forEach { line ->
                        canvas.drawText(line, MARGIN_X + 20f, cursorY, bodyPaint)
                        cursorY += 13.5f
                    }
                    cursorY += 4.5f
                }

                // Pro Tip callout box
                val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = inkSecondary
                    textSize = 8.9f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                }
                val tipLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    textSize = 8.5f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                }
                val tipLines = wrapText(section.proTip, tipPaint, CONTENT_WIDTH - 24f)
                val boxHeight = 20f + (tipLines.size * 12.2f) + 6f
                if (cursorY + boxHeight > BOTTOM_Y) {
                    startNewPage()
                }
                val tipRect = RectF(MARGIN_X, cursorY + 2f, MARGIN_X + CONTENT_WIDTH, cursorY + boxHeight + 2f)
                val tipBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tipBg }
                canvas.drawRoundRect(tipRect, 6f, 6f, tipBgPaint)
                canvas.drawRoundRect(
                    RectF(MARGIN_X, cursorY + 2f, MARGIN_X + 4f, cursorY + boxHeight + 2f),
                    2f,
                    2f,
                    badgePaint,
                )
                canvas.drawText("PRO TIP", MARGIN_X + 13f, cursorY + 16f, tipLabelPaint)
                var tipY = cursorY + 28f
                tipLines.forEach { line ->
                    canvas.drawText(line, MARGIN_X + 13f, tipY, tipPaint)
                    tipY += 12.2f
                }
                cursorY += boxHeight + 24f
            }

            drawFooter(canvas, pageNumber)
            document.finishPage(page)

            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }

        outFile
    }

    private fun renderCoverPage(document: PdfDocument, dateLabel: String) {
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = document.startPage(pageInfo)
        val c = page.canvas

        // Full dark obsidian cover background
        c.drawColor(darkBg)

        // Subtle gradient glow header band
        val bandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, PAGE_WIDTH.toFloat(), 260f,
                intArrayOf(Color.parseColor("#132038"), Color.parseColor("#1D1633"), darkBg),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 320f, bandPaint)

        // Brand emblem bar
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                MARGIN_X, 86f, MARGIN_X + 54f, 140f,
                intArrayOf(cyan, violet),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        c.drawRoundRect(RectF(MARGIN_X, 86f, MARGIN_X + 54f, 140f), 14f, 14f, accentPaint)

        // Stylized waveform bars inside emblem
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkBg }
        val heights = listOf(14f, 26f, 34f, 20f, 12f)
        heights.forEachIndexed { idx, h ->
            val bx = MARGIN_X + 11f + idx * 7f
            val by = 113f - h / 2f
            c.drawRoundRect(RectF(bx, by, bx + 4f, by + h), 2f, 2f, barPaint)
        }

        val kickerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mint
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        c.drawText("OFFICIAL USER MANUAL", MARGIN_X, 178f, kickerPaint)

        val heroTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 31f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText(UserManualCatalog.APP_TITLE, MARGIN_X, 222f, heroTitlePaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B8C4D9")
            textSize = 14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        c.drawText(UserManualCatalog.MANUAL_SUBTITLE, MARGIN_X, 250f, subtitlePaint)

        // Thin cyan accent line
        val linePaint = Paint().apply {
            color = cyan
            strokeWidth = 2f
        }
        c.drawLine(MARGIN_X, 276f, MARGIN_X + 110f, 276f, linePaint)

        // Table of Contents card
        val tocRect = RectF(MARGIN_X, 308f, PAGE_WIDTH - MARGIN_X, 682f)
        val tocBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = darkCard }
        c.drawRoundRect(tocRect, 14f, 14f, tocBgPaint)

        val tocTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#9AA8C1")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        c.drawText("CONTENTS", MARGIN_X + 24f, 338f, tocTitlePaint)

        val tocNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = cyan
            textSize = 10f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val tocItemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val tocCatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7D8CA6")
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val tocDivider = Paint().apply {
            color = Color.parseColor("#222C42")
            strokeWidth = 0.75f
        }

        // Dynamic spacing so all chapters fit cleanly inside the Table of Contents card
        val rowStep = (300f / UserManualCatalog.sections.size.coerceAtLeast(1)).coerceIn(22f, 30f)
        var ty = 362f
        UserManualCatalog.sections.forEachIndexed { idx, s ->
            c.drawText(s.number.toString().padStart(2, '0'), MARGIN_X + 24f, ty, tocNumPaint)
            c.drawText(s.title, MARGIN_X + 54f, ty, tocItemPaint)
            c.drawText(s.category, PAGE_WIDTH - MARGIN_X - 24f, ty, tocCatPaint)
            if (idx < UserManualCatalog.sections.lastIndex) {
                c.drawLine(MARGIN_X + 24f, ty + 9f, PAGE_WIDTH - MARGIN_X - 24f, ty + 9f, tocDivider)
            }
            ty += rowStep
        }

        // Cover footer metadata
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7D8CA6")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        c.drawText("Generated $dateLabel  ·  ${UserManualCatalog.sections.size} Chapters", MARGIN_X, 738f, metaPaint)

        val rightMetaPaint = Paint(metaPaint).apply { textAlign = Paint.Align.RIGHT }
        c.drawText("Android Studio Edition", PAGE_WIDTH - MARGIN_X, 738f, rightMetaPaint)

        document.finishPage(page)
    }

    private fun drawContentHeader(canvas: Canvas) {
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.06f
        }
        canvas.drawText(UserManualCatalog.APP_TITLE.uppercase(Locale.US), MARGIN_X, 34f, headerPaint)
        val rightPaint = Paint(headerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("USER MANUAL", PAGE_WIDTH - MARGIN_X, 34f, rightPaint)
        val rulePaint = Paint().apply {
            color = ruleColor
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_X, 42f, PAGE_WIDTH - MARGIN_X, 42f, rulePaint)
    }

    private fun drawFooter(canvas: Canvas, pageNumber: Int) {
        val rulePaint = Paint().apply {
            color = ruleColor
            strokeWidth = 0.7f
        }
        canvas.drawLine(MARGIN_X, PAGE_HEIGHT - 38f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 38f, rulePaint)
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkMuted
            textSize = 8f
        }
        canvas.drawText(UserManualCatalog.MANUAL_SUBTITLE, MARGIN_X, PAGE_HEIGHT - 24f, footerPaint)
        val pagePaint = Paint(footerPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas.drawText("Page $pageNumber", PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 24f, pagePaint)
    }

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isBlank()) return emptyList()
        val words = text.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
