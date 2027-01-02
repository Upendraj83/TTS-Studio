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
        ManualSection(
            id = "ai_drama_video_studio",
            number = 12,
            category = "AI Drama",
            title = "AI Drama Voices, 10 Emotions, SFX & Video",
            summary = "Produce cinematic Bengali (BD) and English audio dramas with emotion DSP, ambient beds, per-line SFX, and branded MP4 export.",
            steps = listOf(
                "Tap the theater icon in the top bar anytime to open the AI Drama Quick Drawer for one-tap access to BD AI Drama, EN Thriller Drama, Dramatic Voices, Music Lab, Voice Cloning, and Projects.",
                "Choose from 12 dramatic emotion voice personas in Voices—6 Bangladeshi Bengali (bn-BD, Male & Female) and 6 English (Male & Female)—and search by Bangla, BD, Dhaka, or Drama.",
                "Apply any of 10 expressive emotions (Neutral, Joy, Anger, Sadness, Whisper, Fear, Heartbreak, Suspense, Heroic, Shout) with intensity sliders in both Single Studio and Project Timeline lines.",
                "Inside Projects > Background Music & Ducking, attach procedural ambient beds (Night Rain, Dark Drone, Storm Wind, Tense Pulse, Warm Room) with automatic speech ducking plus an opening SFX sting.",
                "Attach per-line SFX stings (Boom Hit, Thunder, Riser, Door Creak, Eerie Chime, Footsteps, Distant Siren, Heartbeat) directly on any timeline block—all drama mixer and video export settings save automatically per project.",
                "Under Publish & Video Export, choose 9:16 Reels or 16:9 YouTube, Live FFT or Wave Bars, Bottom or Center captions, optional cover photo, and a custom channel watermark, then tap Preview to watch the MP4 inside the app before sharing.",
            ),
            proTip = "Use AI Director on a BD AI Drama or EN Thriller project to automatically assign all 10 dramatic emotions, pauses, EQ, and reverb across every line in one tap.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "ai_lab_pro_tools",
            number = 13,
            category = "AI Lab",
            title = "AI Lab Hub, Live Translate, Docs & Scenes MP4",
            summary = "Explore grouped AI Lab tools for guided voice cloning, real-time speech translation, PDF/Office analysis, and audio-synced animated MP4 videos.",
            steps = listOf(
                "Open AI Lab to browse the categorized Quick-Launch Hub: Voice & Translation (Transcribe, Live / Translate), Content & Video (Docs, Scenes MP4, Music), and Voice Engineering (Voice Lab, Cloning).",
                "Guided Voice Cloning Wizard: Inside AI Lab > Cloning, tap Guided Recording Wizard to record 5 phonetically balanced English or Bengali (BD) phrases with live waveform, SNR/quality checks, instant retake, tuning presets, live training curve, and audition preview.",
                "Live Speech-to-Speech Translation: Switch Live / Translate to Live Translate mode, pick your Source and Target language pair (supports English, Bengali BD, Hindi, Spanish, French, Arabic, Japanese, German, Korean) with one-tap Swap, and tap the speaker icon on any translated bubble to replay it in your Studio or cloned voice.",
                "Analyze Docs & Files: Upload PDF (.pdf), Word (.docx), Excel (.xlsx), PowerPoint (.pptx), CSV, or text files (up to 18 MB) for executive summaries, key takeaways, extracted figures, grounded Q&A, saved history, and one-tap Convert to Podcast in Dialogue Lab.",
                "AI Scene Art & Animated MP4 Video: Generate or restyle 9:16 or 16:9 artwork via gemini-nano-banana-2.1 (or pick a photo), choose a Ken Burns motion style and burned-in caption, attach an audio soundtrack (Studio Voice, Project Mix, AI Music, or imported audio), then render and preview your synced H.264/AAC MP4.",
            ),
            proTip = "Use Docs > Convert to Podcast to turn a PDF report straight into a ready-to-render multi-speaker show in Dialogue Lab, then pair its rendered mix inside Scenes MP4.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "reels_and_phrasebook",
            number = 14,
            category = "Workflow",
            title = "Synced MP4 Captions, Inline Tags & Phrasebook",
            summary = "Turn Studio and Dialogue renders into captioned waveform videos, direct pacing with inline script tags, and save reusable Live translations.",
            steps = listOf(
                "Inline Pause & Expression Chips: In Single Studio, tap Pause 0.5s, Pause 1s, Whisper, Excited, or Dramatic below the script box to insert real silence pauses and per-segment emotion shifts automatically stripped from subtitles.",
                "One-Tap Send to Scenes MP4: After synthesizing audio in Single Studio or Dialogue Lab, tap Send to Scenes MP4 on the output card to open AI Lab > Scenes MP4 with your audio track, waveform peaks, and synced subtitle cues preloaded.",
                "Synced Captions & Waveform Overlay: Inside Scenes MP4, pick Studio Voice, Dialogue Mix, Project Mix, AI Music, or an imported file, then toggle Synced Subtitles and Waveform Overlay to burn time-coded captions and animated bars into your H.264/AAC MP4.",
                "Saved Live Translation Phrasebook: While using Live Translate, spoken user-to-translation pairs auto-save to your Phrasebook (up to 30 entries). You can also tap the bookmark icon on any Gemini reply to save it, filter Favorites, copy text, or tap Speak to replay it instantly in your Studio voice.",
            ),
            proTip = "Combine [pause 0.5s] and [whisper] tags in a dramatic intro, render in Single Studio, and tap Send to Scenes MP4 for a ready-to-post Reel with live animated captions.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "pro_recorder_videos_dict_backups",
            number = 15,
            category = "Pro Tools",
            title = "FFT Recorder, Videos Gallery, Global Dict & Backups",
            summary = "Monitor live 512-point FFT spectrum telemetry everywhere you record, browse rendered MP4 reels in History, standardize pronunciation globally, and back up custom voice models as JSON.",
            steps = listOf(
                "Unified FFT Studio Recorder: Both Voice Lab and AI Transcribe now feature the same real-time 512-point FFT spectrum analyzer, Dual/FFT/Scope views, peak-hold caps, dBFS VU/clip meters, live SNR/pitch telemetry, rolling timeline ribbon, and instant Discard controls.",
                "Exported Videos Gallery: Open History and tap the Videos filter chip to browse all rendered Scene MP4 reels and project audiograms stored on device with aspect ratio, duration, and file size—then preview inside the app, share as MP4, or delete.",
                "Global Pronunciation Dictionary: Tap Dict (N) in Single Studio or Dialogue Lab to manage shared spelling-to-spoken overrides across All, EN, or bn-BD voices. Load EN & Bengali starter presets in one tap; project-level rules automatically override matching global rules.",
                "Voice Clone JSON Backup & Restore: Inside AI Lab > Cloning > Saved Custom Speaker Models, tap Export on any model card or Export All to share a portable JSON backup. Tap Import JSON to restore or merge models across devices.",
            ),
            proTip = "Load the EN & Bengali starter presets in the Global Dict before rendering bilingual dramas so acronyms like AI, TTS, and BD pronounce consistently across every Studio clip, dialogue turn, and project mix.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "storyboard_history_projects_dict",
            number = 16,
            category = "Pro Tools",
            title = "Multi-Scene Storyboards, History Reels & Dict Overrides",
            summary = "Build crossfading 2–6 slide storyboards in Scenes MP4, turn any saved History clip into a captioned video, and track global pronunciation overrides inside Projects.",
            steps = listOf(
                "Multi-Scene Storyboard Slideshow: Inside AI Lab > Scenes MP4, pick 2 to 6 photos at once (zero storage permission needed) or tap Add Frame to Storyboard on any AI-generated scene. Reorder slides left/right, set optional EN / বাংলা per-slide captions, and render smooth crossfaded Ken Burns H.264/AAC MP4 reels.",
                "History Audio to Scenes MP4: Open History and tap the movie-creation icon on any saved audio render to preload its audio, waveform peaks, and parsed SRT subtitle cues straight into AI Lab > Scenes MP4.",
                "Projects Global Dict & Override Badges: Inside any Project's Pronunciation accordion, see combined Project & Global rule counts, tap Edit Global Dict to manage shared rules without leaving your timeline, and spot amber Overrides global badges on any project rule that replaces a global entry.",
            ),
            proTip = "Generate 3 matching AI art frames in Scenes MP4, add each to the storyboard, then jump to History to pull any past narrated take in with synced SRT captions.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "scenes_styles_music_backup_v2",
            number = 17,
            category = "Pro Tools",
            title = "Subtitle Styles, Music Lab Handoff & Full Backup v2",
            summary = "Customize Scenes MP4 caption styles, positions, and font sizes, bridge AI Music Lab tracks straight into video reels, and back up your entire studio in one JSON file.",
            steps = listOf(
                "Scenes MP4 Subtitle Styles: Inside AI Lab > Scenes MP4, pick a Subtitle Style (Classic Pill, Cinema Outline, Neon Cyan, Neon Violet, or Minimal), select a Position (Bottom, Center, or Top), and choose a Size (Compact, Normal, or Large) before rendering.",
                "Music Lab Mood Chips & Scenes MP4 Handoff: Tap any quick mood/genre chip to jumpstart a Lyria prompt, tap Use in Scenes MP4 below a generated track to load it directly as a synced MP4 soundtrack, or tap the reload icon on any saved Firestore track to bring its prompt and model back into the editor.",
                "Full Studio Backup & Restore (v2): Export in Projects now bundles Projects, Custom Presets, Global Pronunciation Dictionary rules, Live Voice Phrasebook entries, and Custom Voice Clone Models in one portable JSON file. Importing merges all five collections cleanly and remains backward-compatible with v1 backups.",
            ),
            proTip = "Export a single Studio Backup JSON periodically so your custom voice clones, bilingual pronunciation overrides, and favorite translated phrases stay portable across devices.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "ducked_bed_docs_srt_phrasebook",
            number = 18,
            category = "Pro Tools",
            title = "Ducked Music Beds, Docs Reports, SRT & Phrasebook Tools",
            summary = "Mix auto-ducked background music under voice in Scenes MP4, export Docs reports as Markdown, save timestamped SRT from Transcribe, and export/search your Live Phrasebook.",
            steps = listOf(
                "Scenes MP4 Ducked Music Bed: When Studio, Dialogue, Project, or History audio is selected in AI Lab > Scenes MP4, attach an AI Music track or imported audio file under Background Music Bed. Fine-tune Bed Level and Duck Depth so music dips automatically whenever speech plays.",
                "Docs Analyzer Markdown & Scenes Handoff: Tap the download icon on any document analysis card to share a clean Markdown (.md) report containing the summary, key takeaways, and extracted facts, or tap To Scenes MP4 to prefill a visual prompt and caption.",
                "Transcribe SRT Export & Cloud Search: Tap the Subtitles icon on any active or saved transcript to export standard .SRT subtitles parsed from timestamps. Use the search bar above Cloud Transcripts to filter saved recordings by title or content.",
                "Live Phrasebook Search, CSV & Send to Studio: Search saved translations by text or language pair, tap the download icon to export flashcards as CSV, or tap To Studio on any phrase card to master and render it with Studio voices.",
            ),
            proTip = "Pair a -10 dB Lo-Fi Chill AI Music bed with -14 dB duck depth inside Scenes MP4 for crisp, broadcast-ready narrated reels.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "scripts_presets_history_embeddings",
            number = 19,
            category = "Pro Tools",
            title = "Script I/O, Preset Editing, History Sort & Voice JSON",
            summary = "Import/export Dialogue scripts as TXT, rename/update/duplicate custom Studio presets, sort and manage History storage, and export Voice Lab acoustic fingerprints.",
            steps = listOf(
                "Dialogue Lab Script Import, Export & Copy: Open the Raw Script view to import a .txt dialogue script directly from device storage, export your current script as .txt, or copy it to the clipboard in one tap.",
                "Studio Custom Preset Management: Select any custom preset chip in Single Studio and tap Edit to rename it, update its description, optionally overwrite it with your current voice and slider tuning, duplicate it, or delete it.",
                "History Sorting & Video Storage Cleanup: Sort audio renders by Newest, Oldest, Longest, or Title A–Z. In Videos mode, view total MP4 storage footprint on device, sort by Newest, Oldest, Largest, or Name, and tap Clear Videos to free space.",
                "Voice Lab Fingerprint Export: After analyzing a voice sample, tap Copy Report to copy its acoustic metrics summary or Export JSON to back up and share the portable fingerprint file.",
            ),
            proTip = "Duplicate a favorite custom preset before tweaking pitch and rate for a new character so you always keep the original tuning intact.",
            accent = ManualAccent.AMBER,
        ),
        ManualSection(
            id = "dict_embeddings_pacing_casting",
            number = 20,
            category = "Workflow",
            title = "Dict Pro, Embeddings Library, Pacing & Casting",
            summary = "Search, edit, and share the Global Dictionary, manage saved voice embeddings in bulk, hit reel/podcast pacing targets, and cast directly from Voices.",
            steps = listOf(
                "Global Pronunciation Dict Pro: Open Dict from Studio, Dialogue Lab, or Projects to search rules, filter by All/Universal/EN/bn-BD, tap Edit to revise any rule in place, or Import/Export standalone JSON dictionary files.",
                "Saved Voice Embeddings Library: Inside AI Lab > Voice Lab, tap Import JSON to load shared voice fingerprints, Export All to back up your entire library in one JSON file, or tap Edit on any saved embedding to rename it (synced with Firestore when signed in).",
                "Script Copy, TXT Export & Pacing Targets: In Single Studio's Script Composer, copy the active script or export it as a plain .txt file. Toggle 30s Reel, 60s Short, 3m Pod, or 10m Ep chips to track estimated speaking time against your target with a live color-coded progress bar.",
                "Cast in Dialogue Lab from Voices: Tap Cast in Dialogue Lab on any Neural Voice Profile card (or the Dialogue icon on any Device Voice card) to add that voice straight into the Dialogue Lab cast deck and jump to your multi-speaker script.",
            ),
            proTip = "Use the 30s Reel or 60s Short pacing target chip while drafting scripts with inline tags so your narration lands cleanly in the green on-target zone before synthesis.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "bd_family_voices_soundscapes",
            number = 21,
            category = "BD Studio",
            title = "Bangladeshi Family Cast & Environment Soundscapes",
            summary = "Create authentic urban and rural Bangladesh stories using dedicated family character voices and offline procedural background scenes for nature, homes, roads, and schools.",
            steps = listOf(
                "Bangladeshi Family Voice Cast: Open Voices or Dialogue Lab Cast Picker and filter by Bengali / BD Family to find tuned bn-BD profiles for Mother (মা), Father (বাবা), Brother (ভাই), Sister (বোন), Grandfather (দাদা), Grandmother (দাদি), Boy Child (শিশুপুত্র), Girl Child (কণ্যাশিশু), Teacher (শিক্ষক), and Urban Aunt/Neighbor (খালা).",
                "Village & City Starter Templates: In Dialogue Lab, tap the গ্রামবাংলার পরিবার (Rural Village Family) or শহরের পরিবার (Urban Dhaka Family) template chips to load ready-made multi-speaker Bengali scenes with each family member pre-cast.",
                "Offline Background Ambience Beds: Inside Dialogue Lab (Scene Soundscape) or Projects Mixer, choose procedural looping beds categorized under Nature (Village Morning & Birds, Night Crickets, River & Boat, Monsoon Rain on Tin Roof), Home (Ceiling Fan & Clock, Courtyard/Kitchen Simmer), Street (Dhaka Road & Rickshaws, Village Bazar Crowd), and School/College (Campus Courtyard Murmur).",
                "One-Tap Scene SFX Stings: Overlay authentic procedural stings—Koel Bird Chirp, Porcelain Tea Cup Clink, Wooden Door Knock, Rickshaw Bell, Traffic Horn, Distant Train Whistle, Brass School Bell, or Classroom Applause—at the opening of Dialogue Lab renders or per line in Projects.",
            ),
            proTip = "All Bangladesh ambience beds and SFX stings are synthesized locally in pure Kotlin PCM with automatic speech ducking, so they work 100% offline with zero extra downloads.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "bd_story_studio_pro_suite",
            number = 22,
            category = "BD Studio",
            title = "BD Story Wizard, Custom Sounds, Characters & MP4 Scenes",
            summary = "Produce complete Bangladeshi audio dramas with mid-dialogue scene switching, custom imported sounds, saved family characters, 1-tap AI stories, BD MP4 visuals, and the Bangla Pronunciation Pack.",
            steps = listOf(
                "Per-Line SFX & Scene Switching: Expand Voice & Pace on any turn in Dialogue Lab to trigger a line-specific SFX cue or switch the looping background scene mid-story (synced to raw script via sfx= and scene= tokens). Save as Project preserves every ambience bed, opening sting, gain setting, and per-line SFX cue.",
                "Custom Sound Library: Inside Dialogue Lab > Scene Soundscape, tap + Ambience or + SFX Clip to import your own MP3/WAV/M4A files via the system document picker (zero storage permissions). Preview, reuse, or delete imported clips at any time.",
                "1-Tap BD Story Wizard: Tap BD Story Wizard in Dialogue Lab, pick a Bangladeshi scene vibe (Village Morning, Monsoon Home, Dhaka Road & College, School Campus, or Grandma's Night Tale), and let AI write the Bengali dialogue, auto-cast matching family voices, and pre-select ambience and opening SFX.",
                "Custom Character Builder & Bangla Pack: In Voices, tap + নতুন চরিত্র to build and save custom characters (age preset, pitch, rate, role, sample line) usable in Dialogue Lab. In Global Dict (Studio, Dialogue, or Projects), tap বাংলা Pack to load practical Bangladeshi pronunciation rules (ড., প্রফেসর, কি.মি., নং, BDT, ৳, SSC, HSC, ঢাবি, বুয়েট).",
                "Bangladesh Scene Presets in Scenes MP4: Open AI Lab > Scenes MP4 and pick one-tap Bangladeshi scene art presets (Village River, Monsoon Tin Roof, Courtyard, Dhaka Rickshaw, School Campus, Night Village) to render synced subtitle videos.",
            ),
            proTip = "Combine BD Story Wizard with per-line scene switching and Save as Project to move seamlessly from an AI-written draft to a fully mastered multi-scene drama.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "auto_direct_merger_favorites_festival",
            number = 23,
            category = "BD Studio",
            title = "Auto-Direct, Favorites, Episode Merger & Festival Pack",
            summary = "Speed up Bengali and English audio drama production with 1-tap offline direction, Dialogue Undo/Redo, custom sounds in Projects, character JSON sharing, new BD personas and festival ambience, History Favorites, and Multi-Episode Merging.",
            steps = listOf(
                "1-Tap Auto-Direct & Undo/Redo: Tap Auto-Direct in Dialogue Lab to instantly assign emotions, smart pauses, contextual SFX cues, and scene switches across Bengali or English scripts (100% offline). Use the Undo and Redo icon buttons in the header to step safely through edits.",
                "Custom Sounds in Projects Timeline: Inside Projects Mixer, import and select your own MP3/WAV/M4A ambience beds alongside procedural Bangladesh soundscapes with automatic speech ducking.",
                "New Bangladeshi Characters & Festival/Night Soundscapes: Cast six new bn-BD voices—Uncle (চাচা), Maternal Uncle (মামা), Paternal Aunt (ফুপু), Best Friend (বন্ধু), Shopkeeper (দোকানদার), and Street Hawker (হকার). Filter Scene Soundscape by Festival (উৎসব) for Village Mela & Dhol Beat, plus Cricket Field, Deep Night Owl, and Evening Dhaka beds.",
                "Custom Character JSON Import & Export: Inside Voices under আমার চরিত্রসমূহ, tap Export JSON to back up or share your saved characters and Import JSON to merge shared packs cleanly.",
                "History Favorites & Multi-Episode Merger: Star favorite audio renders in Exports & History and filter by Favorites. Tap Merge Episodes to check 2 or more renders and stitch them sequentially (with 600ms chapter pauses and combined time-shifted SRT/VTT subtitles) into a single Full Episode WAV.",
            ),
            proTip = "Use Auto-Direct on a freshly drafted Bengali dialogue, adjust any single turn with Undo/Redo protection, then stitch finished scenes together in History > Merge Episodes to build a complete multi-part audiobook.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "acoustic_filters_dialect_pubkit_audiobook",
            number = 24,
            category = "Pro Studio",
            title = "Acoustic Filters, Dialects, Series Templates & Publishing Kit",
            summary = "Shape realistic phone/radio/dream acoustics per line, convert Bengali scripts into regional dialects via AI, save reusable series templates, enhance merged episodes with YouTube chapters, listen with Audiobook Player Mode, and generate complete YouTube/Reels publishing kits.",
            steps = listOf(
                "Acoustic Voice Filters (DSP): Select Off, Telephone, Old Radio, Dream Echo, Hall Reverb, or Open Field in Single Studio or per line inside Dialogue Lab (synced via fx= script token). Applied purely offline in Kotlin PCM DSP.",
                "Bengali Regional Dialect Converter (AI): Tap the Translate/Dialect icon in Single Studio or Dialogue Lab to convert standard Bengali into পুরান ঢাকা (Old Dhaka), সিলেটি (Sylheti), চাটগাঁইয়া (Chittagonian), বরিশাল (Barishali), নোয়াখালী (Noakhali), or গ্রাম্য কথ্য (Rural Village).",
                "Episode Enhancer & YouTube Chapters: In History > Merge Mode, choose a transition SFX sting between parts, toggle Auto Intro & Outro Chime, and receive copy-ready YouTube Chapter Timestamps (00:00 পর্ব ১...) automatically.",
                "Audiobook Player Mode: The persistent MiniPlayerBar now includes -10s / +10s skip buttons, a Sleep Timer pill (5m / 15m / 30m), and automatic Resume Position saved per track so long stories continue where you left off.",
                "My Series Templates: Save your active Dialogue Lab cast, voices, presets, ambience bed, opening SFX, and script as a reusable named series template chip for effortless episodic production.",
                "YouTube & Reels Publishing Kit: Tap the sparkles icon on any History item or after Dialogue synthesis to generate Bengali or English titles, a 3-second hook, SEO description, hashtags, and 16:9 / 9:16 AI thumbnail artwork ready to copy or share.",
            ),
            proTip = "Combine Telephone or Dream Echo per-line filters with a regional dialect rewrite and save the cast as a Series Template to produce weekly Bengali audio drama episodes in minutes.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "voice_morph_vault_splitter_polisher_soundboard",
            number = 25,
            category = "Creator Kit",
            title = "Voice Changer, Script Vault, Chapter Splitter & Video Branding",
            summary = "Morph character voices offline with pure-Kotlin DSP, organize drafts in a categorized Script Vault, split long stories into episodes, auto-polish Bengali pacing, play live SFX on a Soundboard, and brand Scenes MP4 videos with Watermarks and Intro Title Cards.",
            steps = listOf(
                "DSP Voice Changer / Morphing: Choose Ghost/Demon (ভূত/দানব), Robot (রোবট), Kid/Cartoon (শিশু/কার্টুন), or Whisper (ফিসফিসানি) in Single Studio or per line in Dialogue Lab (synced via morph= script token).",
                "Script Vault (গল্পের ভল্ট): Save ideas and drafts tagged by category (ভূতের গল্প, পারিবারিক, হাসির, মোটিভেশনাল, তথ্য/নিউজ, অন্যান্য), search instantly, and open any item in Single Studio or Dialogue Lab with 1 tap.",
                "Auto Chapter Splitter: Paste a long story or import a .txt file to split cleanly by headings (পর্ব, অধ্যায়, Chapter, ---) or balanced word counts (120w / 180w / 320w). Load any episode or Save All to Script Vault.",
                "Smart Bengali Pacing Polisher: Tap Polish in Single Studio or Dialogue Lab to fix spacing around দাড়ি/কমা, normalize ellipses (…), add natural breath commas to long clauses, and tune per-line pauses offline.",
                "Instant SFX Soundboard: Open Soundboard inside Dialogue Lab for big tactile pads to preview any built-in or imported SFX immediately and tap + to attach a cue to the last line.",
                "Video Watermark & Intro Title Card: Inside AI Lab > Scenes MP4, add an optional fading Intro Title Card (first 2.6 seconds) and a persistent top-right Channel Watermark pill burned right into the exported MP4.",
            ),
            proTip = "Split a full story into chapters, save all parts to the Script Vault, polish each episode before rendering with Voice Morph + Acoustic Filters, and brand the final MP4 with your channel watermark.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "bangla_numbers_batch_karaoke_compare_trailer_backup",
            number = 26,
            category = "Creator Kit",
            title = "Bangla Numbers, Batch Queue, Karaoke MP4, A/B Compare & Backup",
            summary = "Convert Bengali numbers and abbreviations to spoken words, batch-render entire episode lists sequentially, export word-by-word karaoke MP4 subtitles, audition voices side by side, generate AI promo trailers, and back up your entire studio in one JSON.",
            steps = listOf(
                "Bangla Number-to-Words (১২→কথা): Tap ১২→কথা in Single Studio or Dialogue Lab to convert Bengali/ASCII digits, currency (৳৫০০), percentages (৫০%), decimals, and abbreviations (কি.মি., ড., মো., নং) into natural spoken Bengali while keeping speaker tags intact.",
                "Multi-Episode Batch Render Queue: Inside Auto Chapter Splitter, tap Render All to synthesize every split episode sequentially into mastered WAV + SRT files saved straight to History with a live progress banner and Cancel button.",
                "Dynamic Karaoke Word-by-Word Subtitles: In AI Lab > Scenes MP4, enable Karaoke Highlight alongside Synced Subtitles to light up the currently spoken word in glowing Cyan or Gold inside exported Reels/Shorts.",
                "A/B Voice Compare Mode: Tap A/B in Single Studio or Dialogue Lab to audition two voice + Acoustic FX + Voice Morph combinations side by side on the same sample line, then apply A or B directly to Studio.",
                "AI Trailer & Teaser Builder: Tap Trailer in Single Studio or Dialogue Lab to turn any story into a punchy 15–30 second hook-driven Bengali or English teaser script (Suspense/Thriller, Emotional, or Funny/High-Energy) with Copy, Studio, Dialogue, and Vault actions.",
                "One-Tap Full Studio Backup & Restore: Open the top-right overflow menu (⋮) > Studio Backup & Restore to Share/Copy or Import/Restore a single JSON file bundling Custom Characters, Series Templates, Script Vault items, and Global Pronunciation Rules.",
            ),
            proTip = "Run ১২→কথা and Polish before launching Batch Render All on a multi-chapter story, then create a 15-second AI Trailer with Karaoke Highlight subtitles for Reels and Shorts promotion.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "pro_mastering_doctor_color_cast_stems_ideas",
            number = 27,
            category = "Pro Studio",
            title = "Pro Mastering Chain, Script Doctor, Color Grade, Cast Bible & Stems",
            summary = "Finish audio with offline De-Esser/Gate/Compressor DSP, optimize hooks and timing with AI Script Doctor, color-grade MP4s with Safe-Zone previews, export Series Cast Bibles and isolated stems, and spark episodes with Story Ideas.",
            steps = listOf(
                "Pro Audio Mastering Chain (DSP): After rendering in Single Studio or Dialogue Lab, tap Clean Voice, Podcast Warm, or Broadcast Pro to run pure-Kotlin Noise Gate, De-Esser (sibilance control), Soft-Knee Compressor, and Limiter.",
                "AI Script Doctor & Time-Fitter: Tap Doctor in Single Studio or Dialogue Lab to get a Hook & Pacing Score (/100), actionable bullets, and a rewritten script tightened to 30s Reel, 60s Short, or 3m Episode.",
                "Scenes MP4 Color Grading & Safe-Zone Guide: Pick Natural, Warm Golden, Midnight, Noir B&W, Horror Tint, or Vintage (applied live in preview and burned into the MP4). Toggle Safe-Zone Guide to align subtitles outside Reels/Shorts or YouTube UI buttons.",
                "Series Cast Bible Card: Tap Cast Card in Dialogue Lab to view, copy, or share every character's voice, locale, rate/pitch, emotion, Acoustic FX, Voice Morph, and clone model binding.",
                "Separate Stems Export: Dialogue Lab renders automatically save an isolated Dry Voice WAV stem and Ambience Bed WAV stem—tap Voice Stem or Bed Stem below the output player to share into CapCut or Premiere.",
                "Story Idea & Hook Generator: Tap Ideas in Single Studio or Dialogue Lab to brainstorm 5 genre-matched Bengali or English concepts with 3-second spoken hooks ready for Studio, Dialogue Lab, or Script Vault.",
            ),
            proTip = "Run Story Ideas → Script Doctor (60s Short) → Render Master Dialogue → Broadcast Pro Mastering → Export Voice/Bed Stems for an end-to-end professional audio drama pipeline.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "visualizer_cue_podcast_miccheck_continuity",
            number = 28,
            category = "Pro Studio",
            title = "Visualizers, Cue Timeline, Podcast RSS, Mic Check & Continuity AI",
            summary = "Customize Scenes MP4 audio visualizers, sculpt turn pauses and SFX in a visual timeline, export Podcasting 2.0 JSON & RSS XML, verify room noise before recording, and track multi-episode story canon with AI.",
            steps = listOf(
                "Pro Audio Visualizer Styles (Scenes MP4): Inside AI Lab > Scenes MP4 (with Waveform Overlay enabled), choose Classic Bars, Pulse Ring, Mirror Bars, or Ambient Floating Particles to animate right inside your exported H.264 MP4.",
                "Visual Cue & Pause Timeline Editor: Tap Cue Line in Dialogue Lab to adjust every speaker turn's pause (0–3000 ms), preview and attach per-line SFX stings, and switch scene ambience beds before applying cleanly back to the script.",
                "Podcast RSS & Chapter Exporter: After synthesizing in Single Studio or Dialogue Lab, tap RSS & Chapters to generate copy/share-ready YouTube Timestamps, Podcasting 2.0 Chapters JSON, and valid RSS 2.0 <item> XML.",
                "Mic Check & Room Quality Lab: Tap Mic Check in Single Studio or Dialogue Lab to run a real 5-second microphone check measuring Noise Floor (dB), Peak Headroom, Clipping Warnings, Dynamic Range, and a /100 Room Quality Score.",
                "Series Continuity & Memory Sheet (AI): Tap Memory in Single Studio or Dialogue Lab to extract canon characters, plot facts, and open cliffhangers from your script, then generate Episode N+1 strictly honoring every saved fact.",
            ),
            proTip = "Run Mic Check before recording voice clone samples, and save a Series Continuity Memory Sheet after every episode so AI-generated sequels never contradict character names or past twists.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "outro_fade_contrast_reply_trimmer_prontest",
            number = 29,
            category = "Creator Kit",
            title = "Outro CTA, Smooth Fade, Contrast Check, Reply AI & Clip Trimmer",
            summary = "Close Reels with animated End-Cards, polish WAV endings with cosine fades, verify multi-speaker separation, convert viewer comments into reply scripts, trim shareable hook clips, and test pronunciation rules live.",
            steps = listOf(
                "Outro End-Card / CTA Builder (Scenes MP4): Add an optional Outro CTA message inside AI Lab > Scenes MP4 to burn a smooth fade-in closing card with your channel watermark into the final 3 seconds of exported MP4 videos (5s or longer).",
                "Smooth Fade-In / Fade-Out & Tail Polish (DSP): After rendering in Single Studio or Dialogue Lab, tap Smooth Fade to apply pure-Kotlin cosine fade-in (1.0s), fade-out (1.5s), and gentle trailing silence (0.4s) right on the WAV master.",
                "Voice Contrast Checker (Dialogue Lab): Tap Contrast in Dialogue Lab to analyze every speaker pair (/100 separation score), flag similar voice/pitch/rate combinations, and auto-separate speaker pitch and pacing with 1 tap.",
                "Comment-to-Reel Reply Script (AI): Tap Reply in Single Studio or Dialogue Lab to paste any viewer comment and generate a punchy 15–30 second Bengali or English spoken reply script tailored to your chosen tone.",
                "Audio Hook & Status Clip Trimmer: Tap Trim Clip after rendering in Single Studio or Dialogue Lab to slice precise Start/End excerpts (with First 15s, First 30s, and Last 15s presets) and share polished WAV clips directly.",
                "Pronunciation Dictionary Test Bench: Tap Test Dict in Single Studio or Dialogue Lab to preview live global rule substitutions, inspect matched entries, and audition the resolved text immediately through your selected TTS voice.",
            ),
            proTip = "After rendering a Dialogue episode, run Smooth Fade → Trim Clip (First 15s) to cut a clean WhatsApp/Reels teaser hook, then brand the full Scenes MP4 with both an Intro Title Card and Outro CTA End-Card.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "compactor_bumpers_pace_titles_midroll_platform",
            number = 30,
            category = "Pro Studio",
            title = "Gap Compactor, Bumpers, WPM Heatmap, Title AI & Export Profiles",
            summary = "Tighten dead-air pauses offline, stitch custom intro/outro jingles, inspect line-by-line speaking pace, rank titles/hooks with AI, drop mid-roll promos into scripts, and export ready files per platform.",
            steps = listOf(
                "Silence & Gap Auto-Compactor (DSP): Tap Compact Gaps after rendering in Single Studio or Dialogue Lab to detect internal dead-air pauses longer than ~0.9s and smoothly tighten them with anti-click micro-fades.",
                "Custom Intro / Outro Bumper Stitcher: Tap Bumpers to pick any WAV/MP3/M4A jingle for the start and end of your show, preview both clips, tune the crossfade overlap (0–900 ms), and stitch them onto your master WAV.",
                "Speaking Pace & WPM Heatmap: Tap Pace in Single Studio or Dialogue Lab to inspect estimated WPM per speaker and per line with color-coded bars (Slow / Ideal / Fast) plus total speech vs pause timing.",
                "Title & Hook A/B Scorer (AI): Tap Titles AI to evaluate up to 5 YouTube/Reels titles or hooks, receive ranked CTR/retention scores (/100) with reasoning, copy upgrades, or insert the winner at the top of your script.",
                "Mid-Roll Promo / Ad-Read Injector: Tap Mid-Roll to insert preset Subscribe CTAs, next-episode teasers, or sponsor reads at the Opening, Mid-Roll, or Outro of your script (with optional chime SFX cue in Dialogue Lab).",
                "1-Tap Platform Export Profiles: Tap Export Pack after rendering to auto-master, tighten gaps when needed, and share YouTube Long (-14 dB WAV), Reels/Shorts (tight WAV), WhatsApp Voice M4A, or Audiobook (-18 dB WAV).",
            ),
            proTip = "Check Pace before rendering to spot rushed lines, attach your channel's Intro/Outro Bumpers once, then finish every episode with Export Pack → WhatsApp Voice M4A for instant sharing and Reels/Shorts for vertical video.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "sanitizer_repeats_coverart_tempo_polls_retention",
            number = 31,
            category = "Creator Kit",
            title = "Script Cleaner, Cover Art Studio, Tempo DSP, Polls & Retention AI",
            summary = "Polish copied text offline, spot repeated/filler words, design branded episode thumbnails, shift audio tempo without changing pitch, draft community polls, and catch listener drop-off risks with AI.",
            steps = listOf(
                "One-Tap Script Sanitizer & Repeat Checker: Tap Clean & Dup in Single Studio or Dialogue Lab to strip emojis, links, hashtags, markdown, and invisible chars (keeping speaker & pause tags safe), flag repeated/filler words, and remove consecutive duplicate words.",
                "Episode Cover Art & Thumbnail Studio: Tap Cover Art to combine your Scenes MP4 artwork or any gallery photo with bold EN/বাংলা headlines, Episode Badge pill, Watermark, dark gradient scrim, and export high-res 16:9, 9:16, or 1:1 PNG.",
                "Pitch-Safe Tempo / Speed Adjuster (DSP): Tap Tempo DSP after rendering in Single Studio or Dialogue Lab to slow down (0.85x Horror) or speed up (1.20x Reels) master WAV files offline using Hann-windowed WSOLA time-stretching without changing pitch.",
                "Community Poll & Quiz Generator (AI): Tap Polls AI to turn any script into 3 engaging YouTube Community, Facebook, or Telegram poll posts with options and comment prompts ready to copy.",
                "Listener Retention & Drop-Off Risk AI: Tap Retention to score your script (/100) and pinpoint High/Medium/Low skip-risk moments with actionable pattern-interrupt fixes.",
            ),
            proTip = "Before publishing any episode, run Clean & Dup → Retention Check → Export Cover Art PNG + Polls AI to boost click-through rate, watch time, and community engagement together.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "stereo_plosive_diff_checklist_cue_sponsor",
            number = 32,
            category = "Pro Studio",
            title = "3D Stereo Pan, De-Pop DSP, Diff, Checklist, Cue AI & Sponsor AI",
            summary = "Position speakers in a headphone 3D stage, remove mic pops & breaths offline, compare script drafts side by side, track episode launches, design AI sound cue sheets, and write host-read sponsor spots.",
            steps = listOf(
                "Stereo Pan & 3D Audio Stage (Offline DSP): Tap 3D Stereo after rendering in Single Studio or Dialogue Lab to pan speakers Left/Center/Right with equal-power audio depth, room crossfeed width, and live visual stage arc, then play or share a stereo WAV.",
                "Plosive & De-Breath Softener (Offline DSP): Tap De-Pop/Breath to apply a Butterworth high-pass filter, low-band mic pop transient ducking, and a gentle breath-tail gate using Subtle, Podcast, or Broadcast Pop-Cut presets.",
                "Script Diff & Version Comparator: Tap Diff in Single Studio or Dialogue Lab to compare your current script against a pinned baseline or pasted draft with color-coded +added / -removed lines, match %, and 1-tap Revert.",
                "Episode Release Checklist & Scheduler: Tap Checklist to manage episode launch plans offline across Script, Clean, Voice, Master, SRT, Cover Art, Polls & Titles, and Published Live steps with progress bars and target dates.",
                "AI SFX & Music Cue Planner: Tap Cue Sheet AI to generate a beat-by-beat ambience, SFX sting, silence, and ducking plan from your script, copy the full cue sheet, or insert suggested tags directly into the script.",
                "AI Sponsor & Ad-Read Writer: Tap Sponsor AI to write natural 15s, 30s, or 60s host-read sponsor/affiliate spots in বাংলা or English, then send straight into Mid-Roll Promo in 1 tap.",
            ),
            proTip = "Use Diff after running Script Doctor or Clean & Dup to verify every word change, then export 3D Stereo WAV for headphone listeners and track upload readiness in Checklist.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "subtitles_lufs_roomtone_memos_promo_cuecard",
            number = 33,
            category = "Pro Studio",
            title = "Subtitle Editor, LUFS Audit, Room Tone, Memos, Promo AI & Cue Card",
            summary = "Edit and re-time captions, verify YouTube/Spotify/ACX loudness, warm dead silence with Room Tone DSP, capture vocal memos, generate pinned comments & broadcast alerts, and print actor cue cards.",
            steps = listOf(
                "Subtitle Editor & Time-Shifter (.SRT/.VTT): Tap Edit SRT after rendering to fix caption spelling, shift all timestamps forward/backward (-2.5s to +2.5s), apply updated cues back to the master, or export clean .SRT/.VTT files.",
                "Broadcast Loudness (LUFS) & ACX Audit: Tap LUFS Audit to measure gated Integrated LUFS, Peak dBFS, RMS, Crest Factor, DC Offset, and digital clips with Pass/Warn/Fail badges for YouTube, Spotify, Podcast, and Audiobook/ACX.",
                "Room Tone & Analog Warmth (Offline DSP): Tap Room Tone to blend Studio Room, Warm Tape, Soft Vinyl, or Open Air comfort noise (-46 dB to -26 dB) with optional soft analog saturation so pauses feel organic and human.",
                "Voice Memo Scratchpad Recorder: Tap Memos in Single Studio or Dialogue Lab to record quick vocal ideas offline, replay/share them, or send straight to AI Transcribe in 1 tap.",
                "Pinned Comment & Broadcast AI: Tap Promo AI to generate a YouTube pinned comment, Facebook caption, and Telegram/WhatsApp broadcast alert in বাংলা or English ready to copy.",
                "Director's Delivery Cue Card: Tap Cue Card to view speaker-filtered emotion, pause, FX, pace hints, and tricky pronunciation words—then copy or share as a printable .TXT guide.",
            ),
            proTip = "Before publishing, run Room Tone (Studio Room -38 dB) → LUFS Audit → Edit SRT so your audio passes broadcast checks and captions stay perfectly synced.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "ab_ducking_bleep_readtime_watermark_quiz",
            number = 34,
            category = "Pro Studio",
            title = "A/B Compare, Auto-Ducking, Bleep Mask, Read-Time, Watermark & Quiz AI",
            summary = "Compare Dry vs. Master audio side-by-side, mix sidechain auto-ducked BGM, mask words with 1000 Hz bleep or mute, fit scripts to broadcast slots, stamp preview watermarks, and generate listener quizzes, FAQs & CTAs.",
            steps = listOf(
                "Master A/B Comparator: Tap A/B Compare after running Room Tone, Auto-Ducking, Bleep/Mute, or Watermark to switch playback at the exact same position between Raw (A) and Master (B), inspect RMS/Peak/Crest deltas, or revert back to Raw.",
                "Auto-Ducking & BGM Sidechain (Offline DSP): Tap Auto-Duck to blend built-in Warm Lo-fi Pad, Cinematic Pulse, Newsroom Bed, Calm Drone, or an imported audio track with configurable Duck Depth, Threshold, Attack, and Release.",
                "Bleep Censor & Timestamp Muter (Offline DSP): Tap Bleep/Mute to queue one or more time ranges and replace them with a 1000 Hz broadcast bleep, soft harmonic chime, or smooth tapered silence.",
                "Read-Time & Slot Fit Calculator: Tap Read Time before synthesis to check Slow (110), Normal (140), Fast (175), or custom WPM duration, Bengali/English syllable readability, and fit against 15s/30s/60s/3m/5m/10m slots.",
                "Audio Watermark & Sonic Logo (Offline DSP): Tap Watermark to embed a subtle Sonic Chime, Two-Tone Tag, Broadcast Ping, or custom sonic logo periodically or at Intro+Outro to protect client previews.",
                "AI Listener Quiz, FAQ & CTA: Tap Quiz AI to generate 3 multiple-choice quiz questions, episode trivia, 3 listener FAQs, and 2 spoken CTA scripts in বাংলা or English—copy or append CTAs straight into your script.",
            ),
            proTip = "Run Read Time first to lock your target length, apply Auto-Ducking for polished storytelling polish, then check A/B Compare before exporting or sending a Watermarked client preview.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "eq_quote_snippets_beatsheet_fx_charbible",
            number = 35,
            category = "Pro Studio",
            title = "5-Band EQ, Client Quote, Snippets, Beat Sheet, Creative FX & Cast AI",
            summary = "Shape voice tone with a live 5-band RBJ biquad EQ, calculate freelance BDT/USD quotes, reuse brand intros/outros, log timestamped beat markers, apply reverse/tape-stop/horror FX, and generate AI character bibles.",
            steps = listOf(
                "5-Band Graphic EQ & Tone Shaper (Offline DSP): Tap 5-Band EQ to preview the live frequency curve, pick Podcast Warm / Radio Crisp / Deep Narrator / Airy Vocal / De-Muddy presets, or dial 80Hz–9kHz sliders.",
                "Client Quote & Rate Card Calculator: Tap Quote to calculate word/minute/flat fees in ৳ BDT or $ USD with usage-rights multipliers (Social, YouTube, Paid Ad, Broadcast, Full Buyout) and copy the client quote sheet.",
                "Brand Snippet Vault: Tap Snippets to save reusable Intros, Outros, Disclaimers, Sponsor Plugs, and Social Links and insert them at the Start or End of any script in 1 tap.",
                "Production Beat Sheet: Tap Beat Sheet to log timestamped Hook, Setup, Twist, Climax, Ad Break, SFX Cue, and Outro markers with direction notes and copy the full beat sheet.",
                "Reverse, Tape-Stop & Horror FX (Offline DSP): Tap Creative FX to apply Reverse Audio, Tape-Stop Slowdown, Underwater Muffle, Glitch Stutter, or Eerie Tremolo (auto-saves Raw A/B snapshot).",
                "AI Character Bible & Casting Guide: Tap Cast AI to generate backstories, personalities, catchphrases, and recommended pitch, speed, and stereo pan settings in বাংলা or English.",
            ),
            proTip = "Use Cast AI before recording dialogue episodes to lock each speaker's tone and pan, then finish the master with 5-Band EQ (Podcast Warm) and check A/B Compare.",
            accent = ManualAccent.VIOLET,
        ),
        ManualSection(
            id = "noisegate_exciter_teaser_readability_metadata_coldopen",
            number = 36,
            category = "Pro Studio",
            title = "Noise Gate, Exciter, Teaser Cut, Readability, Metadata & Cold Open AI",
            summary = "Clean pauses with a smart noise gate, boost speaker clarity with harmonic air sheen, auto-cut peak teaser clips, grade script readability, package episode metadata, and write cold-open hooks with AI.",
            steps = listOf(
                "Smart Noise Gate & Silence Polisher (Offline DSP): Tap Noise Gate to pick Gentle / Podcast Clean / Studio Tight / Breath Strip presets or dial Threshold, Reduction, Attack, Hold, and Release sliders.",
                "Harmonic Exciter & Clarity Booster (Offline DSP): Tap Exciter to add crisp upper harmonics, 3.8 kHz presence, and 7.6 kHz air sheen tuned for smartphone speakers.",
                "Auto High-Energy Teaser Cutter (Offline DSP): Tap Teaser Cut, choose 15s / 30s / 60s, scan peak RMS energy windows, and export fade-smoothed clips ready to play or share as Shorts/Reels/ringtones.",
                "Readability & Listening Grade Analyzer: Tap Readability to inspect Bengali/English breath load, average sentence length, dense words, and flagged lines needing shorter phrasing.",
                "Episode Metadata & Chapter Packager: Tap Metadata to edit Title, Show, Host, Season/Episode, Genre, Description, Copyright, auto-refresh chapters, and copy formatted Show Notes or JSON manifests.",
                "AI Cold Open & Cliffhanger Writer: Tap Cold Open to generate 3 dramatic opening hook styles plus a cliffhanger closing in বাংলা or English and prepend/append directly to your script.",
            ),
            proTip = "Run Readability and Cold Open AI before rendering, apply Noise Gate + Exciter to the master, then cut a 30s peak highlight with Teaser Cut for promo.",
            accent = ManualAccent.MINT,
        ),
        ManualSection(
            id = "bd_cartoon_avatar_scenes_sfx_gestures_vault_consistency",
            number = 37,
            category = "BD Cartoon Studio",
            title = "Bangladeshi 2D Avatar, Scenes, SFX, Gestures, Phrases & Lock AI",
            summary = "Design human-like Bangladeshi cartoon characters with talking lip-sync, compose traditional local backdrops, trigger synthesized cartoon SFX, direct gestures & camera shots, insert regional dialect phrases, and generate AI consistency prompts.",
            steps = listOf(
                "BD 2D Cartoon Avatar & Scene Studio: Tap BD Avatar to pick presets (Dada, Dadi, Cha-Dokani Mama, Rickshaw Bhai, College Student, Office Bhai), customize Panjabi/Saree/Fotua-Lungi/Gamcha/Teep/Glasses/Beard, choose 6 local backdrops (Village Home, Cha Tong, River Ghat, Old Dhaka, Paddy Field, City Street) with 5 lighting moods, test talking lip-sync with audio, and export a PNG poster.",
                "Cartoon & BD Drama SFX Pack (Offline Synth): Tap Cartoon SFX to preview, share, or insert [sfx=...] tags for Boing, Pop, Whoosh, Door Knock, Tea Pour & Clink, Clock Tick, Shock Sting, and Comedy Rimshot.",
                "Gesture & Camera Direction Sheet: Tap Gestures to assign facial emotions, body gestures (Hand Gesture, Scratch Head, Eyes Wide, Facepalm, etc.), and camera shots (Close-Up, Wide, Crash Zoom) per line and copy the full direction sheet.",
                "BD Character & Dialect Phrase Vault: Tap BD Phrases to browse 6 Bangladeshi cartoon archetypes and authentic phrases across Old Dhaka, Chatgaiya, Sylheti, Noakhailla, Barishali, and North Bengal tones.",
                "AI Character Consistency & Storyboard Pack: Tap Lock AI to generate locked English prompts (plus negative & expression-sheet prompts) and 4–6 sequential storyboard panels keeping character faces and outfits consistent across scenes.",
            ),
            proTip = "Build your character look in BD Avatar first, pair it with BD Phrases for authentic regional dialogue, and copy Lock AI prompts for matching storyboard art.",
            accent = ManualAccent.CYAN,
        ),
        ManualSection(
            id = "teleprompter_humanizer_bdambience_personas_prosody_photoreal",
            number = 38,
            category = "Lifelike Human Studio",
            title = "Teleprompter, Voice Humanizer, BD Ambience, Personas, Prosody AI & Photoreal AI",
            summary = "Turn scripts and masters into lifelike Bangladeshi human performances using a live Bangla teleprompter, organic voice humanizer DSP, local ambient soundscape mixer, real-life presenter personas, AI prosody direction, and photorealistic cinema video prompts.",
            steps = listOf(
                "Smart Bangla Teleprompter & Live Reading Coach: Tap Teleprompter to auto-scroll with 3-2-1 countdown, adjustable speed and font size, mirror mode for teleprompter glass, and highlighted [pause]/[sfx] cues.",
                "Voice Humanizer & Natural Breath Engine (Offline DSP): Tap Humanizer on any master WAV to pick presets or dial micro-pitch drift, proximity warmth, and subtle organic breath cues so TTS reads like a real living speaker.",
                "Bangladeshi Real-Life Ambience & Foley Mixer (Offline DSP): Tap BD Ambience to audition and mix 6 synthesized local soundscapes (Village Morning Birds, Monsoon Tin Roof, River Waves, Dhaka Rickshaw Bell, Tea Stall Murmur, Night Crickets) underneath your master.",
                "Bangladeshi Real-Life Presenter Personas: Tap Personas to browse 7 authentic Bangladeshi roles with tone guidance, recommended voice settings, and one-tap opening/closing line inserts.",
                "AI Human Emotion, Pause & Prosody Director: Tap Prosody AI to insert natural [pause=...] breath markers and delivery notes tailored in বাংলা or English, then apply the directed script in one tap.",
                "AI Photorealistic BD Human & Cinematic Video Prompt Studio: Tap Photoreal AI with a subject hint and lens style (35mm Cinematic, 85mm Portrait, Handheld Doc, Golden Hour) to generate locked live-action prompts and shot lists ready for video/image generators.",
            ),
            proTip = "Run Prosody AI before synthesis, apply Humanizer + subtle BD Ambience (-20 dB) to the master, and export Photoreal AI shot prompts for matching live-action visuals.",
            accent = ManualAccent.MINT,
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

        // Dynamic layout: single column for <= 16 chapters, crisp 2-column grid for 17+
        val sections = UserManualCatalog.sections
        if (sections.size <= 16) {
            val rowStep = (308f / sections.size.coerceAtLeast(1)).coerceIn(18f, 30f)
            var ty = 362f
            sections.forEachIndexed { idx, s ->
                c.drawText(s.number.toString().padStart(2, '0'), MARGIN_X + 24f, ty, tocNumPaint)
                c.drawText(s.title, MARGIN_X + 54f, ty, tocItemPaint)
                c.drawText(s.category, PAGE_WIDTH - MARGIN_X - 24f, ty, tocCatPaint)
                if (idx < sections.lastIndex) {
                    c.drawLine(MARGIN_X + 24f, ty + 9f, PAGE_WIDTH - MARGIN_X - 24f, ty + 9f, tocDivider)
                }
                ty += rowStep
            }
        } else {
            val split = (sections.size + 1) / 2
            val leftCol = sections.take(split)
            val rightCol = sections.drop(split)
            val colWidth = (PAGE_WIDTH - MARGIN_X * 2f - 48f - 18f) / 2f
            val leftX = MARGIN_X + 24f
            val rightX = leftX + colWidth + 18f
            val rowStep = (304f / split.coerceAtLeast(1)).coerceIn(22f, 30f)
            val compactItemPaint = Paint(tocItemPaint).apply { textSize = 9.0f }
            val compactNumPaint = Paint(tocNumPaint).apply { textSize = 8.5f }
            val compactCatPaint = Paint(tocCatPaint).apply {
                textSize = 7.2f
                textAlign = Paint.Align.LEFT
            }

            fun drawEntry(s: ManualSection, baseX: Float, y: Float, drawDivider: Boolean) {
                c.drawText(s.number.toString().padStart(2, '0'), baseX, y, compactNumPaint)
                val maxTitleW = colWidth - 24f
                var label = s.title
                if (compactItemPaint.measureText(label) > maxTitleW) {
                    while (label.length > 4 && compactItemPaint.measureText("$label…") > maxTitleW) {
                        label = label.dropLast(1)
                    }
                    label = "$label…"
                }
                c.drawText(label, baseX + 22f, y, compactItemPaint)
                c.drawText(s.category.uppercase(Locale.US), baseX + 22f, y + 9.5f, compactCatPaint)
                if (drawDivider) {
                    c.drawLine(baseX, y + 14.5f, baseX + colWidth, y + 14.5f, tocDivider)
                }
            }

            leftCol.forEachIndexed { idx, s ->
                drawEntry(s, leftX, 360f + idx * rowStep, idx < leftCol.lastIndex)
            }
            rightCol.forEachIndexed { idx, s ->
                drawEntry(s, rightX, 360f + idx * rowStep, idx < rightCol.lastIndex)
            }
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
