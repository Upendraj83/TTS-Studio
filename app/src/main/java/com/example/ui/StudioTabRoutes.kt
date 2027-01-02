package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.SubtitleCue
import com.example.ui.screens.DialogueLabScreen
import com.example.ui.screens.SingleStudioScreen

/**
 * Holds visibility flags and transient payloads for the Chapter 29–31 studio
 * sheets so TtsStudioApp and tab routes stay compact and below the JVM 64KB
 * bytecode method-size limit.
 */
@Stable
class StudioLegacySheetState {
    var showScriptVault by mutableStateOf(false)
    var vaultIsDialogue by mutableStateOf(false)
    var showChapterSplitter by mutableStateOf(false)
    var splitterInitialText by mutableStateOf("")
    var showVoiceCompare by mutableStateOf(false)
    var compareInitialSample by mutableStateOf("")
    var showTrailerBuilder by mutableStateOf(false)
    var trailerInitialStory by mutableStateOf("")
    var showScriptDoctor by mutableStateOf(false)
    var doctorIsDialogue by mutableStateOf(false)
    var showCastSheet by mutableStateOf(false)
    var showStoryIdeas by mutableStateOf(false)
    var showCueTimeline by mutableStateOf(false)
    var showMicCheck by mutableStateOf(false)
    var showContinuitySheet by mutableStateOf(false)
    var showVoiceContrast by mutableStateOf(false)
    var showCommentReply by mutableStateOf(false)
    var showPronTest by mutableStateOf(false)
    var showPaceHeatmap by mutableStateOf(false)
    var paceIsDialogue by mutableStateOf(false)
    var showTitleScorer by mutableStateOf(false)
    var scorerIsDialogue by mutableStateOf(false)
    var showMidRollPromo by mutableStateOf(false)
    var midRollIsDialogue by mutableStateOf(false)
    var showBumperStitcher by mutableStateOf(false)
    var bumperIsDialogue by mutableStateOf(false)
    var platformExportPayload by mutableStateOf<Pair<String, String>?>(null)
    var showScriptQuality by mutableStateOf(false)
    var qualityIsDialogue by mutableStateOf(false)
    var showThumbnailStudio by mutableStateOf(false)
    var showCommunityPolls by mutableStateOf(false)
    var pollsIsDialogue by mutableStateOf(false)
    var showRetentionChecker by mutableStateOf(false)
    var retentionIsDialogue by mutableStateOf(false)
    var showTempoAdjuster by mutableStateOf(false)
    var tempoIsDialogue by mutableStateOf(false)
    var pendingMidRollText by mutableStateOf<String?>(null)
    var trimmerPayload by mutableStateOf<Triple<String, String, Long>?>(null)
    var podcastExportPayload by mutableStateOf<Triple<String, String, Pair<Long, List<SubtitleCue>>>?>(null)
}

@Composable
fun rememberLegacySheetState(): StudioLegacySheetState = remember { StudioLegacySheetState() }

@Composable
fun SingleStudioTabRoute(
    viewModel: StudioViewModel,
    legacySheets: StudioLegacySheetState,
    extSheets: StudioExtendedSheetState,
) {
    val context = LocalContext.current
    val singleState by viewModel.singleState.collectAsStateWithLifecycle()
    val allPresets by viewModel.allPresets.collectAsStateWithLifecycle()
    val voices by viewModel.voices.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val savedSpeakerModels by viewModel.savedSpeakerModels.collectAsStateWithLifecycle()
    val globalPronunciationRules by viewModel.globalPronunciationRules.collectAsStateWithLifecycle()

    SingleStudioScreen(
        state = singleState,
        presets = allPresets,
        voices = voices,
        playback = playback,
        onTextChange = viewModel::updateSingleText,
        onApplyPreset = viewModel::applyPreset,
        onSelectVoice = { viewModel.selectSingleVoice(it) },
        onAuditionVoice = { viewModel.auditionVoice(it) },
        onRateChange = viewModel::updateSingleRate,
        onPitchChange = viewModel::updateSinglePitch,
        onVolumeChange = viewModel::updateSingleVolume,
        onSynthesize = viewModel::synthesizeSingle,
        onSavePreset = viewModel::saveCurrentAsPreset,
        onDeletePreset = viewModel::deleteCustomPreset,
        onUpdatePreset = viewModel::updateCustomPreset,
        onDuplicatePreset = viewModel::duplicateCustomPreset,
        onImportPresetCode = viewModel::importPresetFromShareCode,
        onSelectMasteringPreset = viewModel::selectSingleMasteringPreset,
        onSelectLoudnessTarget = viewModel::selectSingleLoudnessTarget,
        onImportScriptUri = viewModel::importSingleScriptUri,
        onAiGenerateScript = viewModel::aiGenerateSingleScript,
        onAiRewriteScript = viewModel::aiRewriteSingleScript,
        onAiTranslateScript = viewModel::aiTranslateSingleScript,
        onSendToProject = viewModel::sendSingleScriptToProject,
        onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
        onTogglePlay = { viewModel.player.togglePlay(it) },
        onSeek = viewModel.player::seekToFraction,
        onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
        onToggleLoop = viewModel.player::toggleLoop,
        onNotify = viewModel::notify,
        clonedModels = savedSpeakerModels,
        onSelectCloneModel = viewModel::selectSingleCloneModel,
        onApplyCleanup = viewModel::applySingleAudioCleanup,
        onAutoTrimSilence = viewModel::autoTrimSingleAudioSilence,
        onRestoreOriginalAudio = viewModel::restoreOriginalSingleAudio,
        onEmotionConfigChange = viewModel::updateSingleEmotionConfig,
        onSendToScenesMp4 = viewModel::sendStudioToScenesMp4,
        globalPronunciationRules = globalPronunciationRules,
        onAddGlobalRule = viewModel::addGlobalPronunciationRule,
        onDeleteGlobalRule = viewModel::deleteGlobalPronunciationRule,
        onUpdateGlobalRule = viewModel::updateGlobalPronunciationRule,
        onImportGlobalRulesJson = viewModel::importGlobalPronunciationRulesJson,
        onAddStarterGlobalRules = viewModel::addStarterGlobalPronunciationRules,
        onAddBanglaPack = viewModel::addBanglaPronunciationPack,
        onSelectAcousticFilter = viewModel::updateSingleAcousticFilter,
        onSelectVoiceMorph = viewModel::updateSingleVoiceMorph,
        onPolishPacing = viewModel::polishSinglePacing,
        onConvertNumbers = viewModel::convertSingleBanglaNumbers,
        onOpenVoiceCompare = {
            legacySheets.compareInitialSample = singleState.text
            legacySheets.showVoiceCompare = true
        },
        onOpenTrailerBuilder = {
            legacySheets.trailerInitialStory = singleState.text
            legacySheets.showTrailerBuilder = true
        },
        onOpenScriptVault = {
            legacySheets.vaultIsDialogue = false
            legacySheets.showScriptVault = true
        },
        onOpenChapterSplitter = {
            legacySheets.splitterInitialText = singleState.text
            legacySheets.showChapterSplitter = true
        },
        onOpenScriptDoctor = {
            legacySheets.doctorIsDialogue = false
            legacySheets.showScriptDoctor = true
        },
        onOpenStoryIdeas = { legacySheets.showStoryIdeas = true },
        onOpenMicCheck = { legacySheets.showMicCheck = true },
        onOpenContinuityMemory = { legacySheets.showContinuitySheet = true },
        onOpenCommentReply = { legacySheets.showCommentReply = true },
        onOpenPronunciationTest = { legacySheets.showPronTest = true },
        onApplyFadeAndTail = { viewModel.applySingleFadeAndTail() },
        onOpenClipTrimmer = { title, path, dur ->
            legacySheets.trimmerPayload = Triple(title, path, dur)
        },
        onCompactSilenceGaps = { viewModel.compactSingleSilenceGaps() },
        onOpenPaceHeatmap = {
            legacySheets.paceIsDialogue = false
            legacySheets.showPaceHeatmap = true
        },
        onOpenTitleScorer = {
            legacySheets.scorerIsDialogue = false
            legacySheets.showTitleScorer = true
        },
        onOpenMidRollPromo = {
            legacySheets.midRollIsDialogue = false
            legacySheets.showMidRollPromo = true
        },
        onOpenBumperStitcher = {
            legacySheets.bumperIsDialogue = false
            legacySheets.showBumperStitcher = true
        },
        onOpenPlatformExport = { title, path ->
            legacySheets.platformExportPayload = title to path
        },
        onOpenScriptQuality = {
            legacySheets.qualityIsDialogue = false
            legacySheets.showScriptQuality = true
        },
        onOpenThumbnailStudio = { legacySheets.showThumbnailStudio = true },
        onOpenCommunityPolls = {
            legacySheets.pollsIsDialogue = false
            legacySheets.showCommunityPolls = true
        },
        onOpenRetentionChecker = {
            legacySheets.retentionIsDialogue = false
            legacySheets.showRetentionChecker = true
        },
        onOpenTempoAdjuster = {
            legacySheets.tempoIsDialogue = false
            legacySheets.showTempoAdjuster = true
        },
        onOpenStereoPan = { extSheets.openStereoPan(false) },
        onOpenPlosiveDeBreath = { extSheets.openPlosiveDeBreath(false) },
        onOpenScriptDiff = { extSheets.openScriptDiff(false) },
        onOpenReleaseChecklist = { extSheets.openReleaseChecklist() },
        onOpenSfxCuePlanner = { extSheets.openSfxCuePlanner(false) },
        onOpenSponsorWriter = { extSheets.openSponsorWriter(false) },
        onOpenSubtitleEditor = { extSheets.openSubtitleEditor(false) },
        onOpenLoudnessAudit = { extSheets.openLoudnessAudit(false) },
        onOpenRoomTone = { extSheets.openRoomTone(false) },
        onOpenVoiceMemos = { extSheets.openVoiceMemos() },
        onOpenPromoPostPack = { extSheets.openPromoPostPack(false) },
        onOpenActorCueCard = { extSheets.openActorCueCard(false) },
        onOpenAbCompare = { extSheets.openAbCompare(false) },
        onOpenAutoDucking = { extSheets.openAutoDucking(false) },
        onOpenBleepMask = { extSheets.openBleepMask(false) },
        onOpenReadTime = { extSheets.openReadTime(false) },
        onOpenWatermark = { extSheets.openWatermark(false) },
        onOpenAudienceQuiz = { extSheets.openAudienceQuiz(false) },
        onOpenGraphicEq = { extSheets.openGraphicEq(false) },
        onOpenVoiceQuote = { extSheets.openVoiceQuote(false) },
        onOpenBrandSnippets = { extSheets.openBrandSnippets(false) },
        onOpenBeatSheet = { extSheets.openBeatSheet() },
        onOpenCreativeFx = { extSheets.openCreativeFx(false) },
        onOpenCharacterBible = { extSheets.openCharacterBible(false) },
        onOpenNoiseGate = { extSheets.openNoiseGate(false) },
        onOpenExciter = { extSheets.openExciter(false) },
        onOpenTeaserCutter = { extSheets.openTeaserCutter(false) },
        onOpenReadability = { extSheets.openReadability(false) },
        onOpenEpisodeMetadata = { extSheets.openEpisodeMetadata(false) },
        onOpenColdOpen = { extSheets.openColdOpen(false) },
        onOpenBdCartoonAvatar = { extSheets.openBdCartoonAvatar(false) },
        onOpenCartoonSfx = { extSheets.openCartoonSfx(false) },
        onOpenGestureCues = { extSheets.openGestureCues(false) },
        onOpenBdPhraseVault = { extSheets.openBdPhraseVault(false) },
        onOpenCartoonConsistency = { extSheets.openCartoonConsistency(false) },
        onOpenTeleprompter = { extSheets.openTeleprompter(false) },
        onOpenVoiceHumanizer = { extSheets.openVoiceHumanizer(false) },
        onOpenBdAmbience = { extSheets.openBdAmbience(false) },
        onOpenPresenterPersonas = { extSheets.openPresenterPersonas(false) },
        onOpenHumanProsody = { extSheets.openHumanProsody(false) },
        onOpenPhotorealHuman = { extSheets.openPhotorealHuman(false) },
        onOpenPodcastExport = { title, path, dur, cues ->
            legacySheets.podcastExportPayload = Triple(title, path, dur to cues)
        },
        onApplyProMasteringChain = viewModel::applySingleProMasteringChain,
        onAiConvertDialect = viewModel::aiConvertSingleDialect,
    )
}

@Composable
fun DialogueLabTabRoute(
    viewModel: StudioViewModel,
    legacySheets: StudioLegacySheetState,
    extSheets: StudioExtendedSheetState,
) {
    val context = LocalContext.current
    val singleState by viewModel.singleState.collectAsStateWithLifecycle()
    val dialogueState by viewModel.dialogueState.collectAsStateWithLifecycle()
    val allPresets by viewModel.allPresets.collectAsStateWithLifecycle()
    val voices by viewModel.voices.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    val savedSpeakerModels by viewModel.savedSpeakerModels.collectAsStateWithLifecycle()
    val globalPronunciationRules by viewModel.globalPronunciationRules.collectAsStateWithLifecycle()
    val customSounds by viewModel.customSounds.collectAsStateWithLifecycle()
    val customCharacters by viewModel.customCharacters.collectAsStateWithLifecycle()
    val mySeriesTemplates by viewModel.mySeriesTemplates.collectAsStateWithLifecycle()
    val canUndoDialogue by viewModel.canUndoDialogue.collectAsStateWithLifecycle()
    val canRedoDialogue by viewModel.canRedoDialogue.collectAsStateWithLifecycle()

    DialogueLabScreen(
        state = dialogueState,
        voices = voices,
        presets = allPresets,
        defaultVoiceId = singleState.selectedVoiceId,
        playback = playback,
        onScriptChange = viewModel::updateDialogueScript,
        onUpdateTurns = viewModel::updateDialogueTurns,
        onLoadTemplate = viewModel::loadDialogueTemplate,
        onAssignSpeakerPreset = viewModel::assignSpeakerCastPreset,
        onAddSpeaker = viewModel::addDialogueSpeaker,
        onAuditionNeuralProfile = { viewModel.previewVoiceProfile(it) },
        onAuditionCastPreset = viewModel::auditionCastPreset,
        onAuditionVoice = { viewModel.auditionVoice(it) },
        onPreviewTurn = viewModel::previewDialogueTurn,
        onSynthesizeDialogue = viewModel::synthesizeDialogue,
        onSelectMasteringPreset = viewModel::selectDialogueMasteringPreset,
        onSelectLoudnessTarget = viewModel::selectDialogueLoudnessTarget,
        onAiGenerateDialogue = viewModel::aiGenerateDialogueScript,
        onAiRewriteDialogue = viewModel::aiRewriteDialogueScript,
        onAiTranslateDialogue = viewModel::aiTranslateDialogueScript,
        onSaveAsProject = viewModel::saveDialogueAsProject,
        onShareM4a = { path, title -> viewModel.shareAsM4a(context, path, title) },
        onTogglePlay = { viewModel.player.togglePlay(it) },
        onSeek = viewModel.player::seekToFraction,
        onCycleSpeed = viewModel.player::cyclePlaybackSpeed,
        onToggleLoop = viewModel.player::toggleLoop,
        onNotify = viewModel::notify,
        clonedModels = savedSpeakerModels,
        onAssignSpeakerCloneModel = viewModel::assignDialogueSpeakerCloneModel,
        onSendToScenesMp4 = viewModel::sendDialogueToScenesMp4,
        globalPronunciationRules = globalPronunciationRules,
        onAddGlobalRule = viewModel::addGlobalPronunciationRule,
        onDeleteGlobalRule = viewModel::deleteGlobalPronunciationRule,
        onUpdateGlobalRule = viewModel::updateGlobalPronunciationRule,
        onImportGlobalRulesJson = viewModel::importGlobalPronunciationRulesJson,
        onAddStarterGlobalRules = viewModel::addStarterGlobalPronunciationRules,
        onAddBanglaPack = viewModel::addBanglaPronunciationPack,
        onSelectAmbienceBed = viewModel::selectDialogueAmbienceBed,
        onSelectOpeningSting = viewModel::selectDialogueOpeningSting,
        onUpdateAmbienceGain = viewModel::updateDialogueAmbienceGain,
        onPreviewAmbienceBed = viewModel::previewDramaAmbienceBed,
        onPreviewSfxSting = viewModel::previewDramaSfxSting,
        onAiGenerateBdStory = viewModel::aiGenerateBdStory,
        customSounds = customSounds,
        onImportCustomSound = { uri, isAmb ->
            viewModel.importCustomSound(context, uri, isAmb)
        },
        onSelectCustomAmbience = viewModel::selectDialogueCustomAmbience,
        onSelectCustomSfx = viewModel::selectDialogueCustomSfx,
        onPreviewCustomSound = viewModel::previewCustomSound,
        onDeleteCustomSound = viewModel::deleteCustomSound,
        customCharacters = customCharacters,
        canUndo = canUndoDialogue,
        canRedo = canRedoDialogue,
        onUndo = viewModel::undoDialogueEdit,
        onRedo = viewModel::redoDialogueEdit,
        onAutoDirect = viewModel::autoDirectDialogue,
        onAiConvertDialect = viewModel::aiConvertDialogueDialect,
        mySeriesTemplates = mySeriesTemplates,
        onSaveSeriesTemplate = viewModel::saveCurrentAsSeriesTemplate,
        onLoadSeriesTemplate = viewModel::loadSeriesTemplate,
        onDeleteSeriesTemplate = viewModel::deleteSeriesTemplate,
        onOpenPublishingKit = viewModel::openPublishingKit,
        onPolishPacing = viewModel::polishDialoguePacing,
        onConvertNumbers = viewModel::convertDialogueBanglaNumbers,
        onOpenVoiceCompare = {
            legacySheets.compareInitialSample = singleState.text
            legacySheets.showVoiceCompare = true
        },
        onOpenTrailerBuilder = {
            legacySheets.trailerInitialStory = dialogueState.script
            legacySheets.showTrailerBuilder = true
        },
        onOpenScriptVault = {
            legacySheets.vaultIsDialogue = true
            legacySheets.showScriptVault = true
        },
        onOpenChapterSplitter = {
            legacySheets.splitterInitialText = dialogueState.script
            legacySheets.showChapterSplitter = true
        },
        onOpenScriptDoctor = {
            legacySheets.doctorIsDialogue = true
            legacySheets.showScriptDoctor = true
        },
        onOpenCastSheet = { legacySheets.showCastSheet = true },
        onOpenStoryIdeas = { legacySheets.showStoryIdeas = true },
        onOpenCueTimeline = { legacySheets.showCueTimeline = true },
        onOpenMicCheck = { legacySheets.showMicCheck = true },
        onOpenContinuityMemory = { legacySheets.showContinuitySheet = true },
        onOpenVoiceContrast = { legacySheets.showVoiceContrast = true },
        onOpenCommentReply = { legacySheets.showCommentReply = true },
        onOpenPronunciationTest = { legacySheets.showPronTest = true },
        onApplyFadeAndTail = { viewModel.applyDialogueFadeAndTail() },
        onOpenClipTrimmer = { title, path, dur ->
            legacySheets.trimmerPayload = Triple(title, path, dur)
        },
        onCompactSilenceGaps = { viewModel.compactDialogueSilenceGaps() },
        onOpenPaceHeatmap = {
            legacySheets.paceIsDialogue = true
            legacySheets.showPaceHeatmap = true
        },
        onOpenTitleScorer = {
            legacySheets.scorerIsDialogue = true
            legacySheets.showTitleScorer = true
        },
        onOpenMidRollPromo = {
            legacySheets.midRollIsDialogue = true
            legacySheets.showMidRollPromo = true
        },
        onOpenBumperStitcher = {
            legacySheets.bumperIsDialogue = true
            legacySheets.showBumperStitcher = true
        },
        onOpenPlatformExport = { title, path ->
            legacySheets.platformExportPayload = title to path
        },
        onOpenScriptQuality = {
            legacySheets.qualityIsDialogue = true
            legacySheets.showScriptQuality = true
        },
        onOpenThumbnailStudio = { legacySheets.showThumbnailStudio = true },
        onOpenCommunityPolls = {
            legacySheets.pollsIsDialogue = true
            legacySheets.showCommunityPolls = true
        },
        onOpenRetentionChecker = {
            legacySheets.retentionIsDialogue = true
            legacySheets.showRetentionChecker = true
        },
        onOpenTempoAdjuster = {
            legacySheets.tempoIsDialogue = true
            legacySheets.showTempoAdjuster = true
        },
        onOpenStereoPan = { extSheets.openStereoPan(true) },
        onOpenPlosiveDeBreath = { extSheets.openPlosiveDeBreath(true) },
        onOpenScriptDiff = { extSheets.openScriptDiff(true) },
        onOpenReleaseChecklist = { extSheets.openReleaseChecklist() },
        onOpenSfxCuePlanner = { extSheets.openSfxCuePlanner(true) },
        onOpenSponsorWriter = { extSheets.openSponsorWriter(true) },
        onOpenSubtitleEditor = { extSheets.openSubtitleEditor(true) },
        onOpenLoudnessAudit = { extSheets.openLoudnessAudit(true) },
        onOpenRoomTone = { extSheets.openRoomTone(true) },
        onOpenVoiceMemos = { extSheets.openVoiceMemos() },
        onOpenPromoPostPack = { extSheets.openPromoPostPack(true) },
        onOpenActorCueCard = { extSheets.openActorCueCard(true) },
        onOpenAbCompare = { extSheets.openAbCompare(true) },
        onOpenAutoDucking = { extSheets.openAutoDucking(true) },
        onOpenBleepMask = { extSheets.openBleepMask(true) },
        onOpenReadTime = { extSheets.openReadTime(true) },
        onOpenWatermark = { extSheets.openWatermark(true) },
        onOpenAudienceQuiz = { extSheets.openAudienceQuiz(true) },
        onOpenGraphicEq = { extSheets.openGraphicEq(true) },
        onOpenVoiceQuote = { extSheets.openVoiceQuote(true) },
        onOpenBrandSnippets = { extSheets.openBrandSnippets(true) },
        onOpenBeatSheet = { extSheets.openBeatSheet() },
        onOpenCreativeFx = { extSheets.openCreativeFx(true) },
        onOpenCharacterBible = { extSheets.openCharacterBible(true) },
        onOpenNoiseGate = { extSheets.openNoiseGate(true) },
        onOpenExciter = { extSheets.openExciter(true) },
        onOpenTeaserCutter = { extSheets.openTeaserCutter(true) },
        onOpenReadability = { extSheets.openReadability(true) },
        onOpenEpisodeMetadata = { extSheets.openEpisodeMetadata(true) },
        onOpenColdOpen = { extSheets.openColdOpen(true) },
        onOpenBdCartoonAvatar = { extSheets.openBdCartoonAvatar(true) },
        onOpenCartoonSfx = { extSheets.openCartoonSfx(true) },
        onOpenGestureCues = { extSheets.openGestureCues(true) },
        onOpenBdPhraseVault = { extSheets.openBdPhraseVault(true) },
        onOpenCartoonConsistency = { extSheets.openCartoonConsistency(true) },
        onOpenTeleprompter = { extSheets.openTeleprompter(true) },
        onOpenVoiceHumanizer = { extSheets.openVoiceHumanizer(true) },
        onOpenBdAmbience = { extSheets.openBdAmbience(true) },
        onOpenPresenterPersonas = { extSheets.openPresenterPersonas(true) },
        onOpenHumanProsody = { extSheets.openHumanProsody(true) },
        onOpenPhotorealHuman = { extSheets.openPhotorealHuman(true) },
        onOpenPodcastExport = { title, path, dur, cues ->
            legacySheets.podcastExportPayload = Triple(title, path, dur to cues)
        },
        onApplyProMasteringChain = viewModel::applyDialogueProMasteringChain,
        onInsertSoundboardSting = viewModel::insertSoundboardStingIntoDialogue,
    )
}
