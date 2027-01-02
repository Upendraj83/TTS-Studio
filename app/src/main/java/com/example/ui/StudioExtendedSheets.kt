package com.example.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ShareUtils
import com.example.ui.components.AbCompareSheet
import com.example.ui.components.ActorCueCardSheet
import com.example.ui.components.AudienceEngagementSheet
import com.example.ui.components.AudioWatermarkSheet
import com.example.ui.components.AutoDuckingSheet
import com.example.ui.components.BdAmbienceMixerSheet
import com.example.ui.components.BdCartoonAvatarSheet
import com.example.ui.components.BdPhraseVaultSheet
import com.example.ui.components.BdPresenterPersonaSheet
import com.example.ui.components.BleepMaskSheet
import com.example.ui.components.BrandSnippetSheet
import com.example.ui.components.CartoonConsistencySheet
import com.example.ui.components.CartoonSfxSheet
import com.example.ui.components.CharacterBibleSheet
import com.example.ui.components.ColdOpenSheet
import com.example.ui.components.CreativeFxSheet
import com.example.ui.components.EpisodeMetadataSheet
import com.example.ui.components.GestureCueSheet
import com.example.ui.components.GraphicEqSheet
import com.example.ui.components.HarmonicExciterSheet
import com.example.ui.components.HumanProsodySheet
import com.example.ui.components.LoudnessAuditSheet
import com.example.ui.components.NoiseGateSheet
import com.example.ui.components.PhotorealHumanSheet
import com.example.ui.components.PlosiveDeBreathSheet
import com.example.ui.components.PromoPostPackSheet
import com.example.ui.components.ReadabilitySheet
import com.example.ui.components.TeaserCutterSheet
import com.example.ui.components.TeleprompterSheet
import com.example.ui.components.VoiceHumanizerSheet
import com.example.ui.components.ReadTimeSheet
import com.example.ui.components.ReleaseChecklistSheet
import com.example.ui.components.RoomToneSheet
import com.example.ui.components.SceneBeatSheet
import com.example.ui.components.ScriptDiffSheet
import com.example.ui.components.SfxCuePlannerSheet
import com.example.ui.components.SponsorWriterSheet
import com.example.ui.components.StereoPanSheet
import com.example.ui.components.SubtitleEditorSheet
import com.example.ui.components.VoiceMemoSheet
import com.example.ui.components.VoiceQuoteSheet
import java.io.File

/**
 * Holds visibility flags for the Chapter 32–35 studio tool sheets so
 * TtsStudioApp stays compact and well below the JVM bytecode method-size limit.
 */
@Stable
class StudioExtendedSheetState {
    // Chapter 32
    var showStereoPan by mutableStateOf(false)
    var stereoIsDialogue by mutableStateOf(false)
    var showPlosiveDeBreath by mutableStateOf(false)
    var plosiveIsDialogue by mutableStateOf(false)
    var showScriptDiff by mutableStateOf(false)
    var diffIsDialogue by mutableStateOf(false)
    var showReleaseChecklist by mutableStateOf(false)
    var showSfxCuePlanner by mutableStateOf(false)
    var cuePlannerIsDialogue by mutableStateOf(false)
    var showSponsorWriter by mutableStateOf(false)
    var sponsorIsDialogue by mutableStateOf(false)

    // Chapter 33
    var showSubtitleEditor by mutableStateOf(false)
    var subtitleIsDialogue by mutableStateOf(false)
    var showLoudnessAudit by mutableStateOf(false)
    var loudnessIsDialogue by mutableStateOf(false)
    var showRoomTone by mutableStateOf(false)
    var roomToneIsDialogue by mutableStateOf(false)
    var showVoiceMemos by mutableStateOf(false)
    var showPromoPostPack by mutableStateOf(false)
    var promoPackIsDialogue by mutableStateOf(false)
    var showActorCueCard by mutableStateOf(false)
    var cueCardIsDialogue by mutableStateOf(false)

    // Chapter 34
    var showAbCompare by mutableStateOf(false)
    var abIsDialogue by mutableStateOf(false)
    var showAutoDucking by mutableStateOf(false)
    var duckIsDialogue by mutableStateOf(false)
    var showBleepMask by mutableStateOf(false)
    var bleepIsDialogue by mutableStateOf(false)
    var showReadTime by mutableStateOf(false)
    var readTimeIsDialogue by mutableStateOf(false)
    var showWatermark by mutableStateOf(false)
    var watermarkIsDialogue by mutableStateOf(false)
    var showAudienceQuiz by mutableStateOf(false)
    var audienceIsDialogue by mutableStateOf(false)

    // Chapter 35
    var showGraphicEq by mutableStateOf(false)
    var eqIsDialogue by mutableStateOf(false)
    var showVoiceQuote by mutableStateOf(false)
    var quoteIsDialogue by mutableStateOf(false)
    var showBrandSnippets by mutableStateOf(false)
    var snippetIsDialogue by mutableStateOf(false)
    var showBeatSheet by mutableStateOf(false)
    var showCreativeFx by mutableStateOf(false)
    var creativeFxIsDialogue by mutableStateOf(false)
    var showCharacterBible by mutableStateOf(false)
    var charBibleIsDialogue by mutableStateOf(false)

    // Chapter 36
    var showNoiseGate by mutableStateOf(false)
    var noiseGateIsDialogue by mutableStateOf(false)
    var showExciter by mutableStateOf(false)
    var exciterIsDialogue by mutableStateOf(false)
    var showTeaserCutter by mutableStateOf(false)
    var teaserIsDialogue by mutableStateOf(false)
    var showReadability by mutableStateOf(false)
    var readabilityIsDialogue by mutableStateOf(false)
    var showEpisodeMetadata by mutableStateOf(false)
    var metadataIsDialogue by mutableStateOf(false)
    var showColdOpen by mutableStateOf(false)
    var coldOpenIsDialogue by mutableStateOf(false)

    // Chapter 37 BD Cartoon Suite
    var showBdCartoonAvatar by mutableStateOf(false)
    var bdAvatarIsDialogue by mutableStateOf(false)
    var showCartoonSfx by mutableStateOf(false)
    var cartoonSfxIsDialogue by mutableStateOf(false)
    var showGestureCues by mutableStateOf(false)
    var gestureIsDialogue by mutableStateOf(false)
    var showBdPhraseVault by mutableStateOf(false)
    var bdVaultIsDialogue by mutableStateOf(false)
    var showCartoonConsistency by mutableStateOf(false)
    var consistencyIsDialogue by mutableStateOf(false)

    // Chapter 38 Lifelike Bangladeshi Human Suite
    var showTeleprompter by mutableStateOf(false)
    var teleprompterIsDialogue by mutableStateOf(false)
    var showVoiceHumanizer by mutableStateOf(false)
    var humanizerIsDialogue by mutableStateOf(false)
    var showBdAmbience by mutableStateOf(false)
    var bdAmbienceIsDialogue by mutableStateOf(false)
    var showPresenterPersonas by mutableStateOf(false)
    var personasIsDialogue by mutableStateOf(false)
    var showHumanProsody by mutableStateOf(false)
    var prosodyIsDialogue by mutableStateOf(false)
    var showPhotorealHuman by mutableStateOf(false)
    var photorealIsDialogue by mutableStateOf(false)

    fun openStereoPan(isDialogue: Boolean) { stereoIsDialogue = isDialogue; showStereoPan = true }
    fun openPlosiveDeBreath(isDialogue: Boolean) { plosiveIsDialogue = isDialogue; showPlosiveDeBreath = true }
    fun openScriptDiff(isDialogue: Boolean) { diffIsDialogue = isDialogue; showScriptDiff = true }
    fun openReleaseChecklist() { showReleaseChecklist = true }
    fun openSfxCuePlanner(isDialogue: Boolean) { cuePlannerIsDialogue = isDialogue; showSfxCuePlanner = true }
    fun openSponsorWriter(isDialogue: Boolean) { sponsorIsDialogue = isDialogue; showSponsorWriter = true }

    fun openSubtitleEditor(isDialogue: Boolean) { subtitleIsDialogue = isDialogue; showSubtitleEditor = true }
    fun openLoudnessAudit(isDialogue: Boolean) { loudnessIsDialogue = isDialogue; showLoudnessAudit = true }
    fun openRoomTone(isDialogue: Boolean) { roomToneIsDialogue = isDialogue; showRoomTone = true }
    fun openVoiceMemos() { showVoiceMemos = true }
    fun openPromoPostPack(isDialogue: Boolean) { promoPackIsDialogue = isDialogue; showPromoPostPack = true }
    fun openActorCueCard(isDialogue: Boolean) { cueCardIsDialogue = isDialogue; showActorCueCard = true }

    fun openAbCompare(isDialogue: Boolean) { abIsDialogue = isDialogue; showAbCompare = true }
    fun openAutoDucking(isDialogue: Boolean) { duckIsDialogue = isDialogue; showAutoDucking = true }
    fun openBleepMask(isDialogue: Boolean) { bleepIsDialogue = isDialogue; showBleepMask = true }
    fun openReadTime(isDialogue: Boolean) { readTimeIsDialogue = isDialogue; showReadTime = true }
    fun openWatermark(isDialogue: Boolean) { watermarkIsDialogue = isDialogue; showWatermark = true }
    fun openAudienceQuiz(isDialogue: Boolean) { audienceIsDialogue = isDialogue; showAudienceQuiz = true }

    fun openGraphicEq(isDialogue: Boolean) { eqIsDialogue = isDialogue; showGraphicEq = true }
    fun openVoiceQuote(isDialogue: Boolean) { quoteIsDialogue = isDialogue; showVoiceQuote = true }
    fun openBrandSnippets(isDialogue: Boolean) { snippetIsDialogue = isDialogue; showBrandSnippets = true }
    fun openBeatSheet() { showBeatSheet = true }
    fun openCreativeFx(isDialogue: Boolean) { creativeFxIsDialogue = isDialogue; showCreativeFx = true }
    fun openCharacterBible(isDialogue: Boolean) { charBibleIsDialogue = isDialogue; showCharacterBible = true }

    fun openNoiseGate(isDialogue: Boolean) { noiseGateIsDialogue = isDialogue; showNoiseGate = true }
    fun openExciter(isDialogue: Boolean) { exciterIsDialogue = isDialogue; showExciter = true }
    fun openTeaserCutter(isDialogue: Boolean) { teaserIsDialogue = isDialogue; showTeaserCutter = true }
    fun openReadability(isDialogue: Boolean) { readabilityIsDialogue = isDialogue; showReadability = true }
    fun openEpisodeMetadata(isDialogue: Boolean) { metadataIsDialogue = isDialogue; showEpisodeMetadata = true }
    fun openColdOpen(isDialogue: Boolean) { coldOpenIsDialogue = isDialogue; showColdOpen = true }

    fun openBdCartoonAvatar(isDialogue: Boolean) { bdAvatarIsDialogue = isDialogue; showBdCartoonAvatar = true }
    fun openCartoonSfx(isDialogue: Boolean) { cartoonSfxIsDialogue = isDialogue; showCartoonSfx = true }
    fun openGestureCues(isDialogue: Boolean) { gestureIsDialogue = isDialogue; showGestureCues = true }
    fun openBdPhraseVault(isDialogue: Boolean) { bdVaultIsDialogue = isDialogue; showBdPhraseVault = true }
    fun openCartoonConsistency(isDialogue: Boolean) { consistencyIsDialogue = isDialogue; showCartoonConsistency = true }

    fun openTeleprompter(isDialogue: Boolean) { teleprompterIsDialogue = isDialogue; showTeleprompter = true }
    fun openVoiceHumanizer(isDialogue: Boolean) { humanizerIsDialogue = isDialogue; showVoiceHumanizer = true }
    fun openBdAmbience(isDialogue: Boolean) { bdAmbienceIsDialogue = isDialogue; showBdAmbience = true }
    fun openPresenterPersonas(isDialogue: Boolean) { personasIsDialogue = isDialogue; showPresenterPersonas = true }
    fun openHumanProsody(isDialogue: Boolean) { prosodyIsDialogue = isDialogue; showHumanProsody = true }
    fun openPhotorealHuman(isDialogue: Boolean) { photorealIsDialogue = isDialogue; showPhotorealHuman = true }
}

@Composable
fun rememberExtendedSheetState(): StudioExtendedSheetState = remember { StudioExtendedSheetState() }

@Composable
fun StudioExtendedSheetsHost(
    context: Context,
    viewModel: StudioViewModel,
    sheetState: StudioExtendedSheetState,
    selectedTab: StudioTab,
    singleState: SingleStudioUiState,
    dialogueState: DialogueLabUiState,
    onSendSponsorToMidRoll: (copy: String, isDialogue: Boolean) -> Unit,
) {
    // Chapter 32 flows
    val isRenderingStereo by viewModel.isRenderingStereo.collectAsStateWithLifecycle()
    val lastStereoPath by viewModel.lastStereoPath.collectAsStateWithLifecycle()
    val isCleaningPlosives by viewModel.isCleaningPlosives.collectAsStateWithLifecycle()
    val lastPlosiveStats by viewModel.lastPlosiveStats.collectAsStateWithLifecycle()
    val singleBaselineScript by viewModel.singleBaselineScript.collectAsStateWithLifecycle()
    val dialogueBaselineScript by viewModel.dialogueBaselineScript.collectAsStateWithLifecycle()
    val releasePlans by viewModel.releasePlans.collectAsStateWithLifecycle()
    val sfxCueState by viewModel.sfxCueState.collectAsStateWithLifecycle()
    val sponsorWriterState by viewModel.sponsorWriterState.collectAsStateWithLifecycle()

    // Chapter 33 flows
    val promoPostState by viewModel.promoPostState.collectAsStateWithLifecycle()
    val isApplyingRoomTone by viewModel.isApplyingRoomTone.collectAsStateWithLifecycle()
    val voiceMemos by viewModel.voiceMemos.collectAsStateWithLifecycle()

    // Chapter 34 & 35 flows
    val audienceEngagementState by viewModel.audienceEngagementState.collectAsStateWithLifecycle()
    val isApplyingDucking by viewModel.isApplyingDucking.collectAsStateWithLifecycle()
    val isApplyingBleepMasks by viewModel.isApplyingBleepMasks.collectAsStateWithLifecycle()
    val isApplyingWatermark by viewModel.isApplyingWatermark.collectAsStateWithLifecycle()
    val singleRawSnapshotPath by viewModel.singleRawSnapshotPath.collectAsStateWithLifecycle()
    val dialogueRawSnapshotPath by viewModel.dialogueRawSnapshotPath.collectAsStateWithLifecycle()
    val isApplyingEq by viewModel.isApplyingEq.collectAsStateWithLifecycle()
    val isApplyingCreativeFx by viewModel.isApplyingCreativeFx.collectAsStateWithLifecycle()
    val brandSnippets by viewModel.brandSnippets.collectAsStateWithLifecycle()
    val beatMarkers by viewModel.beatMarkers.collectAsStateWithLifecycle()
    val characterBibleState by viewModel.characterBibleState.collectAsStateWithLifecycle()
    val isApplyingNoiseGate by viewModel.isApplyingNoiseGate.collectAsStateWithLifecycle()
    val lastGatedPercent by viewModel.lastGatedPercent.collectAsStateWithLifecycle()
    val isApplyingExciter by viewModel.isApplyingExciter.collectAsStateWithLifecycle()
    val teaserCutterState by viewModel.teaserCutterState.collectAsStateWithLifecycle()
    val coldOpenState by viewModel.coldOpenState.collectAsStateWithLifecycle()
    val cartoonConsistencyState by viewModel.cartoonConsistencyState.collectAsStateWithLifecycle()
    val isApplyingHumanizer by viewModel.isApplyingHumanizer.collectAsStateWithLifecycle()
    val isMixingBdAmbience by viewModel.isMixingBdAmbience.collectAsStateWithLifecycle()
    val humanProsodyState by viewModel.humanProsodyState.collectAsStateWithLifecycle()
    val photorealHumanState by viewModel.photorealHumanState.collectAsStateWithLifecycle()

    if (sheetState.showStereoPan) {
        val activeScript = if (sheetState.stereoIsDialogue) dialogueState.script else singleState.text
        val hasMaster = if (sheetState.stereoIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        StereoPanSheet(
            script = activeScript,
            hasMasterAudio = hasMaster,
            isRendering = isRenderingStereo,
            lastStereoPath = lastStereoPath,
            onRenderStereo = { pans, width, autoPlay ->
                viewModel.renderStereoStage(pans, width, sheetState.stereoIsDialogue, autoPlay)
            },
            onShareStereo = { path ->
                ShareUtils.shareAudioFile(context, path, "3D Stereo Master", mimeType = "audio/wav")
            },
            onDismiss = { sheetState.showStereoPan = false },
        )
    }

    if (sheetState.showPlosiveDeBreath) {
        val hasMaster = if (sheetState.plosiveIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        PlosiveDeBreathSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isCleaningPlosives,
            lastStats = lastPlosiveStats,
            onApply = { hpf, ratio, deBreath, db ->
                viewModel.applyPlosiveDeBreath(hpf, ratio, deBreath, db, sheetState.plosiveIsDialogue)
            },
            onDismiss = { sheetState.showPlosiveDeBreath = false },
        )
    }

    if (sheetState.showScriptDiff) {
        val curText = if (sheetState.diffIsDialogue) dialogueState.script else singleState.text
        val baseText = if (sheetState.diffIsDialogue) dialogueBaselineScript else singleBaselineScript
        LaunchedEffect(sheetState.diffIsDialogue, baseText.isEmpty()) {
            if (baseText.isEmpty() && curText.isNotEmpty()) {
                viewModel.pinScriptBaseline(curText, sheetState.diffIsDialogue)
            }
        }
        ScriptDiffSheet(
            currentScript = curText,
            baselineScript = baseText,
            onPinBaseline = { text -> viewModel.pinScriptBaseline(text, sheetState.diffIsDialogue) },
            onRevertToBaseline = { baseline -> viewModel.revertScriptToBaseline(baseline, sheetState.diffIsDialogue) },
            onDismiss = { sheetState.showScriptDiff = false },
        )
    }

    if (sheetState.showReleaseChecklist) {
        val defTitle = if (selectedTab == StudioTab.DIALOGUE) {
            dialogueState.script.lineSequence().firstOrNull()?.substringAfter(":")?.trim().orEmpty()
        } else {
            singleState.text.lineSequence().firstOrNull()?.trim().orEmpty()
        }.ifBlank { "New Episode" }
        ReleaseChecklistSheet(
            plans = releasePlans,
            defaultTitle = defTitle,
            onCreatePlan = viewModel::createReleasePlan,
            onToggleStep = viewModel::toggleReleaseStep,
            onDeletePlan = viewModel::deleteReleasePlan,
            onDismiss = { sheetState.showReleaseChecklist = false },
        )
    }

    if (sheetState.showSfxCuePlanner) {
        val activeSource = if (sheetState.cuePlannerIsDialogue) dialogueState.script else singleState.text
        SfxCuePlannerSheet(
            scriptText = activeSource,
            isPlanning = sfxCueState.isPlanning,
            report = sfxCueState.report,
            errorMessage = sfxCueState.errorMessage,
            onPlanCues = { preferBn -> viewModel.planSfxMusicCues(activeSource, preferBn) },
            onInsertTag = { tag -> viewModel.insertTagIntoActiveScript(tag, sheetState.cuePlannerIsDialogue) },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showSfxCuePlanner = false },
        )
    }

    if (sheetState.showSponsorWriter) {
        SponsorWriterSheet(
            isGenerating = sponsorWriterState.isGenerating,
            result = sponsorWriterState.result,
            errorMessage = sponsorWriterState.errorMessage,
            onGenerate = { brand, pitch, dur, tone, preferBn ->
                viewModel.generateSponsorAdRead(brand, pitch, dur, tone, preferBn)
            },
            onSendToMidRoll = { copy ->
                onSendSponsorToMidRoll(copy, sheetState.sponsorIsDialogue)
            },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showSponsorWriter = false },
        )
    }

    if (sheetState.showSubtitleEditor) {
        val res = if (sheetState.subtitleIsDialogue) dialogueState.lastResult else singleState.lastResult
        val raw = if (sheetState.subtitleIsDialogue) dialogueState.script else singleState.text
        SubtitleEditorSheet(
            title = if (sheetState.subtitleIsDialogue) "Dialogue Episode" else "Studio Narration",
            initialCues = res?.cues.orEmpty(),
            fallbackScript = raw,
            durationMs = res?.durationMs ?: 0L,
            onApplyCues = { cues, srt -> viewModel.applyEditedSubtitles(cues, srt, sheetState.subtitleIsDialogue) },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showSubtitleEditor = false },
        )
    }

    if (sheetState.showLoudnessAudit) {
        val res = if (sheetState.loudnessIsDialogue) dialogueState.lastResult else singleState.lastResult
        val path = res?.audioPath.orEmpty()
        if (path.isNotBlank()) {
            LoudnessAuditSheet(
                audioPath = path,
                label = if (sheetState.loudnessIsDialogue) "Dialogue Master WAV" else "Single Studio Master WAV",
                onDismiss = { sheetState.showLoudnessAudit = false },
            )
        } else {
            sheetState.showLoudnessAudit = false
        }
    }

    if (sheetState.showRoomTone) {
        val hasMaster = if (sheetState.roomToneIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        RoomToneSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingRoomTone,
            onApplyRoomTone = { preset, levelDb, sat ->
                viewModel.applyRoomToneToMaster(preset, levelDb, sat, sheetState.roomToneIsDialogue)
            },
            onDismiss = { sheetState.showRoomTone = false },
        )
    }

    if (sheetState.showVoiceMemos) {
        VoiceMemoSheet(
            memos = voiceMemos,
            onSaveMemo = viewModel::saveVoiceMemo,
            onDeleteMemo = viewModel::deleteVoiceMemo,
            onPlayMemo = viewModel::playVoiceMemo,
            onTranscribeMemo = viewModel::transcribeVoiceMemo,
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showVoiceMemos = false },
        )
    }

    if (sheetState.showPromoPostPack) {
        val activeSource = if (sheetState.promoPackIsDialogue) dialogueState.script else singleState.text
        PromoPostPackSheet(
            scriptText = activeSource,
            isGenerating = promoPostState.isGenerating,
            pack = promoPostState.pack,
            errorMessage = promoPostState.errorMessage,
            onGenerate = { preferBn -> viewModel.generatePromoPostPack(activeSource, preferBn) },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showPromoPostPack = false },
        )
    }

    if (sheetState.showActorCueCard) {
        val activeSource = if (sheetState.cueCardIsDialogue) dialogueState.script else singleState.text
        ActorCueCardSheet(
            scriptText = activeSource,
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showActorCueCard = false },
        )
    }

    if (sheetState.showAbCompare) {
        val rawPath = if (sheetState.abIsDialogue) dialogueRawSnapshotPath else singleRawSnapshotPath
        val masterPath = if (sheetState.abIsDialogue) dialogueState.lastResult?.audioPath else singleState.lastResult?.audioPath
        AbCompareSheet(
            rawSnapshotFile = rawPath?.let { File(it) },
            masterAudioFile = masterPath?.let { File(it) },
            onRevertToRaw = {
                viewModel.revertMasterToRawSnapshot(sheetState.abIsDialogue)
                sheetState.showAbCompare = false
            },
            onDismiss = { sheetState.showAbCompare = false },
        )
    }

    if (sheetState.showAutoDucking) {
        val hasMaster = if (sheetState.duckIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        AutoDuckingSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingDucking,
            onApplyDucking = { bed, uri, config ->
                viewModel.applyAutoDuckingToMaster(bed, uri, config, sheetState.duckIsDialogue)
            },
            onDismiss = { sheetState.showAutoDucking = false },
        )
    }

    if (sheetState.showBleepMask) {
        val res = if (sheetState.bleepIsDialogue) dialogueState.lastResult else singleState.lastResult
        BleepMaskSheet(
            hasMasterAudio = res != null,
            totalDurationMs = res?.durationMs ?: 5000L,
            isProcessing = isApplyingBleepMasks,
            onApplyMasks = { segs, vol ->
                viewModel.applyBleepMasksToMaster(segs, vol, sheetState.bleepIsDialogue)
            },
            onDismiss = { sheetState.showBleepMask = false },
        )
    }

    if (sheetState.showReadTime) {
        val activeSource = if (sheetState.readTimeIsDialogue) dialogueState.script else singleState.text
        ReadTimeSheet(
            scriptText = activeSource,
            onDismiss = { sheetState.showReadTime = false },
        )
    }

    if (sheetState.showWatermark) {
        val hasMaster = if (sheetState.watermarkIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        AudioWatermarkSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingWatermark,
            onApplyWatermark = { config, uri ->
                viewModel.applyWatermarkToMaster(config, uri, sheetState.watermarkIsDialogue)
            },
            onDismiss = { sheetState.showWatermark = false },
        )
    }

    if (sheetState.showAudienceQuiz) {
        val activeSource = if (sheetState.audienceIsDialogue) dialogueState.script else singleState.text
        val titleHint = if (sheetState.audienceIsDialogue) "Dialogue Episode" else singleState.text.take(40)
        AudienceEngagementSheet(
            state = audienceEngagementState,
            hasScript = activeSource.isNotBlank(),
            onGenerate = { preferBn ->
                viewModel.generateAudienceEngagementPack(activeSource, titleHint, preferBn)
            },
            onInsertCta = { cta ->
                viewModel.appendCtaToScript(cta, sheetState.audienceIsDialogue)
            },
            onDismiss = { sheetState.showAudienceQuiz = false },
        )
    }

    if (sheetState.showGraphicEq) {
        val hasMaster = if (sheetState.eqIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        GraphicEqSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingEq,
            onApplyEq = { cfg -> viewModel.applyGraphicEqToMaster(cfg, sheetState.eqIsDialogue) },
            onDismiss = { sheetState.showGraphicEq = false },
        )
    }

    if (sheetState.showVoiceQuote) {
        val activeSource = if (sheetState.quoteIsDialogue) dialogueState.script else singleState.text
        VoiceQuoteSheet(
            scriptText = activeSource,
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showVoiceQuote = false },
        )
    }

    if (sheetState.showBrandSnippets) {
        BrandSnippetSheet(
            snippets = brandSnippets,
            onAddSnippet = viewModel::addBrandSnippet,
            onDeleteSnippet = viewModel::deleteBrandSnippet,
            onInsertStart = { txt ->
                viewModel.insertBrandSnippet(txt, atStart = true, isDialogue = sheetState.snippetIsDialogue)
                sheetState.showBrandSnippets = false
            },
            onAppendEnd = { txt ->
                viewModel.insertBrandSnippet(txt, atStart = false, isDialogue = sheetState.snippetIsDialogue)
                sheetState.showBrandSnippets = false
            },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showBrandSnippets = false },
        )
    }

    if (sheetState.showBeatSheet) {
        SceneBeatSheet(
            markers = beatMarkers,
            onAddMarker = viewModel::addBeatMarker,
            onDeleteMarker = viewModel::deleteBeatMarker,
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showBeatSheet = false },
        )
    }

    if (sheetState.showCreativeFx) {
        val hasMaster = if (sheetState.creativeFxIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        CreativeFxSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingCreativeFx,
            onApplyFx = { mode, intensity ->
                viewModel.applyCreativeFxToMaster(mode, intensity, sheetState.creativeFxIsDialogue)
            },
            onDismiss = { sheetState.showCreativeFx = false },
        )
    }

    if (sheetState.showCharacterBible) {
        val activeSource = if (sheetState.charBibleIsDialogue) dialogueState.script else singleState.text
        CharacterBibleSheet(
            state = characterBibleState,
            hasScript = activeSource.isNotBlank(),
            onGenerate = { preferBn -> viewModel.generateCharacterBible(activeSource, preferBn) },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showCharacterBible = false },
        )
    }

    if (sheetState.showNoiseGate) {
        val hasMaster = if (sheetState.noiseGateIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        NoiseGateSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingNoiseGate,
            lastGatedPercent = lastGatedPercent,
            onApplyGate = { cfg -> viewModel.applyNoiseGateToMaster(cfg, sheetState.noiseGateIsDialogue) },
            onDismiss = { sheetState.showNoiseGate = false },
        )
    }

    if (sheetState.showExciter) {
        val hasMaster = if (sheetState.exciterIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        HarmonicExciterSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingExciter,
            onApplyExciter = { cfg -> viewModel.applyExciterToMaster(cfg, sheetState.exciterIsDialogue) },
            onDismiss = { sheetState.showExciter = false },
        )
    }

    if (sheetState.showTeaserCutter) {
        val hasMaster = if (sheetState.teaserIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        TeaserCutterSheet(
            hasMasterAudio = hasMaster,
            isScanning = teaserCutterState.isScanning,
            highlights = teaserCutterState.highlights,
            lastExportedPath = teaserCutterState.lastExportedPath,
            onScanHighlights = { sec -> viewModel.scanTeaserHighlights(sec, sheetState.teaserIsDialogue) },
            onExportHighlight = { h -> viewModel.exportTeaserHighlight(h, sheetState.teaserIsDialogue) },
            onPlayPath = { path -> viewModel.player.playFile(path, label = "Teaser Clip") },
            onSharePath = { path -> ShareUtils.shareAudioFile(context, path, "Teaser Clip", mimeType = "audio/wav") },
            onDismiss = { sheetState.showTeaserCutter = false },
        )
    }

    if (sheetState.showReadability) {
        val activeSource = if (sheetState.readabilityIsDialogue) dialogueState.script else singleState.text
        ReadabilitySheet(
            scriptText = activeSource,
            onDismiss = { sheetState.showReadability = false },
        )
    }

    if (sheetState.showEpisodeMetadata) {
        val activeSource = if (sheetState.metadataIsDialogue) dialogueState.script else singleState.text
        val durMs = if (sheetState.metadataIsDialogue) dialogueState.lastResult?.durationMs ?: 0L else singleState.lastResult?.durationMs ?: 0L
        EpisodeMetadataSheet(
            scriptText = activeSource,
            durationMs = durMs,
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showEpisodeMetadata = false },
        )
    }

    if (sheetState.showColdOpen) {
        val activeSource = if (sheetState.coldOpenIsDialogue) dialogueState.script else singleState.text
        ColdOpenSheet(
            state = coldOpenState,
            hasScript = activeSource.isNotBlank(),
            onGenerate = { preferBn -> viewModel.generateColdOpenPack(activeSource, preferBn) },
            onInsertOpening = { txt ->
                viewModel.insertBrandSnippet(txt, atStart = true, isDialogue = sheetState.coldOpenIsDialogue)
                sheetState.showColdOpen = false
            },
            onAppendCliffhanger = { txt ->
                viewModel.insertBrandSnippet(txt, atStart = false, isDialogue = sheetState.coldOpenIsDialogue)
                sheetState.showColdOpen = false
            },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showColdOpen = false },
        )
    }

    if (sheetState.showBdCartoonAvatar) {
        val masterPath = if (sheetState.bdAvatarIsDialogue) dialogueState.lastResult?.audioPath else singleState.lastResult?.audioPath
        BdCartoonAvatarSheet(
            hasMasterAudio = !masterPath.isNullOrBlank(),
            onPlayMasterAudio = {
                masterPath?.let { viewModel.player.playFile(it, label = "Cartoon Lip-Sync") }
            },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showBdCartoonAvatar = false },
        )
    }

    if (sheetState.showCartoonSfx) {
        CartoonSfxSheet(
            onPlayFile = { path, label -> viewModel.player.playFile(path, label = label) },
            onInsertTag = { tag ->
                viewModel.insertTagIntoActiveScript(tag, sheetState.cartoonSfxIsDialogue)
                sheetState.showCartoonSfx = false
            },
            onDismiss = { sheetState.showCartoonSfx = false },
        )
    }

    if (sheetState.showGestureCues) {
        val activeSource = if (sheetState.gestureIsDialogue) dialogueState.script else singleState.text
        GestureCueSheet(
            scriptText = activeSource,
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showGestureCues = false },
        )
    }

    if (sheetState.showBdPhraseVault) {
        BdPhraseVaultSheet(
            onInsertLine = { line ->
                viewModel.insertBrandSnippet(line, atStart = false, isDialogue = sheetState.bdVaultIsDialogue)
                sheetState.showBdPhraseVault = false
            },
            onDismiss = { sheetState.showBdPhraseVault = false },
        )
    }

    if (sheetState.showCartoonConsistency) {
        val activeSource = if (sheetState.consistencyIsDialogue) dialogueState.script else singleState.text
        CartoonConsistencySheet(
            state = cartoonConsistencyState,
            hasScript = activeSource.isNotBlank(),
            onGenerate = { charName, preferBn ->
                viewModel.generateCartoonConsistencyPack(activeSource, charName, preferBn)
            },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showCartoonConsistency = false },
        )
    }

    if (sheetState.showTeleprompter) {
        val activeSource = if (sheetState.teleprompterIsDialogue) dialogueState.script else singleState.text
        TeleprompterSheet(
            scriptText = activeSource,
            onDismiss = { sheetState.showTeleprompter = false },
        )
    }

    if (sheetState.showVoiceHumanizer) {
        val hasMaster = if (sheetState.humanizerIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        VoiceHumanizerSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isApplyingHumanizer,
            onApplyHumanizer = { cfg ->
                viewModel.applyHumanizerToMaster(cfg, sheetState.humanizerIsDialogue)
            },
            onDismiss = { sheetState.showVoiceHumanizer = false },
        )
    }

    if (sheetState.showBdAmbience) {
        val hasMaster = if (sheetState.bdAmbienceIsDialogue) dialogueState.lastResult != null else singleState.lastResult != null
        BdAmbienceMixerSheet(
            hasMasterAudio = hasMaster,
            isProcessing = isMixingBdAmbience,
            onPreviewFile = { path, label -> viewModel.player.playFile(path, label = label) },
            onApplyAmbience = { preset, levelDb ->
                viewModel.mixBdAmbienceToMaster(preset, levelDb, sheetState.bdAmbienceIsDialogue)
            },
            onDismiss = { sheetState.showBdAmbience = false },
        )
    }

    if (sheetState.showPresenterPersonas) {
        BdPresenterPersonaSheet(
            onInsertStart = { txt ->
                viewModel.insertBrandSnippet(txt, atStart = true, isDialogue = sheetState.personasIsDialogue)
                sheetState.showPresenterPersonas = false
            },
            onAppendEnd = { txt ->
                viewModel.insertBrandSnippet(txt, atStart = false, isDialogue = sheetState.personasIsDialogue)
                sheetState.showPresenterPersonas = false
            },
            onDismiss = { sheetState.showPresenterPersonas = false },
        )
    }

    if (sheetState.showHumanProsody) {
        val activeSource = if (sheetState.prosodyIsDialogue) dialogueState.script else singleState.text
        HumanProsodySheet(
            state = humanProsodyState,
            hasScript = activeSource.isNotBlank(),
            onAnalyze = { preferBn ->
                viewModel.generateHumanProsody(activeSource, preferBn)
            },
            onApplyScript = { directed ->
                if (sheetState.prosodyIsDialogue) {
                    viewModel.updateDialogueScript(directed)
                } else {
                    viewModel.updateSingleText(directed)
                }
                viewModel.notify("Applied prosody-directed script")
                sheetState.showHumanProsody = false
            },
            onDismiss = { sheetState.showHumanProsody = false },
        )
    }

    if (sheetState.showPhotorealHuman) {
        val activeSource = if (sheetState.photorealIsDialogue) dialogueState.script else singleState.text
        PhotorealHumanSheet(
            state = photorealHumanState,
            hasScript = activeSource.isNotBlank(),
            onGenerate = { subject, lens, preferBn ->
                viewModel.generatePhotorealBdHumanPack(activeSource, subject, lens, preferBn)
            },
            onNotify = viewModel::notify,
            onDismiss = { sheetState.showPhotorealHuman = false },
        )
    }
}
