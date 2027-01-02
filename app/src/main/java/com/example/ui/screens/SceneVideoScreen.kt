package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.AudiogramAspectRatio
import com.example.engine.BdStoryPresets
import com.example.engine.SceneAudioSource
import com.example.engine.SceneColorFilter
import com.example.engine.SceneMotionStyle
import com.example.engine.SceneSlide
import com.example.engine.SceneSubtitlePosition
import com.example.engine.SceneSubtitleSize
import com.example.engine.SceneSubtitleStyle
import com.example.engine.SceneVisualizerStyle
import com.example.engine.TextAnalyzer
import com.example.ui.SceneVideoUiState
import com.example.ui.components.Mp4PreviewDialog
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioSlider
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.CyanOnPrimary
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import java.io.File
import kotlin.math.roundToInt
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape

@Composable
fun SceneVideoScreen(
    state: SceneVideoUiState,
    hasStudioAudio: Boolean = false,
    hasDialogueAudio: Boolean = false,
    hasProjectAudio: Boolean = false,
    hasMusicAudio: Boolean = false,
    onPromptChange: (String) -> Unit,
    onCaptionChange: (String) -> Unit,
    onSelectAspectRatio: (AudiogramAspectRatio) -> Unit,
    onSelectMotionStyle: (SceneMotionStyle) -> Unit,
    onSelectAudioSource: (SceneAudioSource) -> Unit = {},
    onToggleSyncedSubtitles: (Boolean) -> Unit = {},
    onToggleWaveformOverlay: (Boolean) -> Unit = {},
    onToggleKaraokeHighlight: (Boolean) -> Unit = {},
    onSelectColorFilter: (SceneColorFilter) -> Unit = {},
    onSelectVisualizerStyle: (SceneVisualizerStyle) -> Unit = {},
    onToggleSafeZoneGuide: (Boolean) -> Unit = {},
    onSelectSubtitleStyle: (SceneSubtitleStyle) -> Unit = {},
    onSelectSubtitlePosition: (SceneSubtitlePosition) -> Unit = {},
    onSelectSubtitleSize: (SceneSubtitleSize) -> Unit = {},
    onWatermarkTextChange: (String) -> Unit = {},
    onIntroTitleCardChange: (String) -> Unit = {},
    onOutroCtaChange: (String) -> Unit = {},
    onAttachAiMusicBed: () -> Unit = {},
    onImportBgMusicUri: (Uri) -> Unit = {},
    onClearBgMusicBed: () -> Unit = {},
    onBgMusicGainChange: (Float) -> Unit = {},
    onBgMusicDuckDepthChange: (Float) -> Unit = {},
    onImportAudioUri: (Uri) -> Unit = {},
    onDurationChange: (Int) -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onClearPhoto: () -> Unit,
    onAddCurrentToStoryboard: () -> Unit = {},
    onPickStoryboardPhotos: (List<Uri>) -> Unit = {},
    onRemoveSlide: (String) -> Unit = {},
    onMoveSlide: (String, Int) -> Unit = { _, _ -> },
    onUpdateSlideCaption: (String, String) -> Unit = { _, _ -> },
    onClearStoryboard: () -> Unit = {},
    onGenerateSceneImage: () -> Unit,
    onExportVideo: () -> Unit,
) {
    val context = LocalContext.current
    var previewFile by remember { mutableStateOf<File?>(null) }
    var editingSlide by remember { mutableStateOf<SceneSlide?>(null) }
    var editingSlideCaption by remember { mutableStateOf("") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) onPickPhoto(uri)
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(6),
    ) { uris ->
        if (uris.isNotEmpty()) onPickStoryboardPhotos(uris)
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportAudioUri(uri)
    }

    val bgMusicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportBgMusicUri(uri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(highlighted = state.isGeneratingImage || state.isExportingVideo) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(20.dp))
                    Text(
                        text = "AI Scene & Video Animator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Generate cinematic scene artwork with gemini-nano-banana-2.1 or pick your own photo, then animate it into a smooth 9:16 or 16:9 H.264 MP4 clip with captions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = state.prompt,
                    onValueChange = onPromptChange,
                    label = { Text("Scene prompt (text-to-image or restyle)") },
                    placeholder = { Text("e.g. Moody rain-drenched Dhaka alley at midnight with neon reflections") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("scene_prompt_input"),
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Bangladesh Scene Presets (এক ট্যাপে দৃশ্য)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(BdStoryPresets.sceneArtPresets, key = { it.id }) { preset ->
                        FilterChip(
                            selected = state.prompt == preset.prompt,
                            onClick = { onPromptChange(preset.prompt) },
                            label = { Text(preset.label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintAccent.copy(alpha = 0.2f),
                                selectedLabelColor = MintAccent,
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("scene_bd_preset_${preset.id}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudiogramAspectRatio.entries.forEach { ratio ->
                        FilterChip(
                            selected = state.aspectRatio == ratio,
                            onClick = { onSelectAspectRatio(ratio) },
                            label = { Text(ratio.label) },
                            modifier = Modifier.testTag("scene_ratio_${ratio.id}"),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        enabled = !state.isGeneratingImage && !state.isExportingVideo,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scene_pick_photo_button"),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.activeBitmap != null) "Change Photo" else "Pick Photo", maxLines = 1)
                    }
                    Button(
                        onClick = onGenerateSceneImage,
                        enabled = state.prompt.isNotBlank() && !state.isGeneratingImage && !state.isExportingVideo,
                        colors = ButtonDefaults.buttonColors(containerColor = VioletAccent, contentColor = Color.White),
                        modifier = Modifier.weight(1.15f).heightIn(min = 48.dp).testTag("scene_generate_art_button"),
                    ) {
                        if (state.isGeneratingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generating…", maxLines = 1)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Generate Art", maxLines = 1, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (state.isGeneratingImage) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Synthesizing scene artwork via gemini-nano-banana-2.1 (may take 30–60s)…",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                    )
                }
            }
        }

        state.errorMessage?.let { err ->
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralContainer,
                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralError)
                        Text(text = err, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        val bmp = state.activeBitmap
        if (bmp != null) {
            item {
                StudioCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Active Scene Frame", style = MaterialTheme.typography.titleSmall)
                            if (state.sourceLabel.isNotBlank()) {
                                Text(state.sourceLabel, style = MaterialTheme.typography.labelSmall, color = MintAccent)
                            }
                        }
                        IconButton(onClick = onClearPhoto, modifier = Modifier.testTag("scene_clear_photo_button")) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear scene image")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(
                                if (state.aspectRatio == AudiogramAspectRatio.LANDSCAPE_16_9) 16f / 9f else 9f / 12f,
                            )
                            .clip(RoundedCornerShape(14.dp)),
                    ) {
                        val previewColorFilter = remember(state.colorFilter) {
                            state.colorFilter.toColorMatrixArray()?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
                        }
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Active scene frame preview",
                            contentScale = ContentScale.Crop,
                            colorFilter = previewColorFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (state.showSafeZoneGuide) {
                            val isPortrait = state.aspectRatio != AudiogramAspectRatio.LANDSCAPE_16_9
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        top = if (isPortrait) 26.dp else 14.dp,
                                        bottom = if (isPortrait) 54.dp else 24.dp,
                                        start = if (isPortrait) 14.dp else 24.dp,
                                        end = if (isPortrait) 48.dp else 24.dp,
                                    )
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CyanAccent.copy(alpha = 0.06f)),
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                                ) {
                                    Text(
                                        text = if (isPortrait) "Reels/Shorts Safe Zone" else "YouTube Safe Zone",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CyanAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onAddCurrentToStoryboard,
                        enabled = state.slides.size < 6 && !state.isExportingVideo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("scene_add_to_storyboard_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (state.slides.size >= 6) "Storyboard Full (6/6)" else "Add Frame to Storyboard (${state.slides.size}/6)",
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Multi-Scene Storyboard Slideshow Card (always accessible to pick multiple photos)
        item {
            StudioCard(highlighted = state.slides.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Collections, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                        Column {
                            Text("Storyboard Slides (${state.slides.size}/6)", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (state.slides.size > 1) {
                                    val totalSec = if (state.audioSource != SceneAudioSource.NONE && state.audioDurationMs != null) {
                                        (state.audioDurationMs / 1000f).coerceIn(3f, 60f)
                                    } else {
                                        state.durationSeconds.toFloat()
                                    }
                                    "Smooth crossfades · ~${String.format(java.util.Locale.US, "%.1f", totalSec / state.slides.size)}s per slide"
                                } else {
                                    "Pick 2–6 photos for an auto-crossfading reel slideshow"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (state.slides.isNotEmpty()) {
                        TextButton(
                            onClick = onClearStoryboard,
                            enabled = !state.isExportingVideo,
                            modifier = Modifier.testTag("scene_clear_storyboard_button"),
                        ) {
                            Text("Clear", color = CoralError)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        multiPhotoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = state.slides.size < 6 && !state.isExportingVideo && !state.isGeneratingImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("scene_pick_multiple_photos_button"),
                ) {
                    Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (state.slides.size >= 6) "Max 6 Slides Added" else "Pick Multiple Photos (up to ${6 - state.slides.size})",
                        maxLines = 1,
                    )
                }

                if (state.slides.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        state.slides.forEachIndexed { idx, slide ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.width(164.dp).testTag("scene_slide_card_$idx"),
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(8.dp)),
                                    ) {
                                        Image(
                                            bitmap = slide.bitmap.asImageBitmap(),
                                            contentDescription = "Slide ${idx + 1}: ${slide.label}",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp),
                                        ) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = slide.caption.ifBlank { slide.label },
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = if (slide.caption.isNotBlank()) MintAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        IconButton(
                                            onClick = { onMoveSlide(slide.id, -1) },
                                            enabled = idx > 0 && !state.isExportingVideo,
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move slide left", modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = {
                                                editingSlide = slide
                                                editingSlideCaption = slide.caption
                                            },
                                            enabled = !state.isExportingVideo,
                                        ) {
                                            Icon(Icons.Rounded.Edit, contentDescription = "Edit slide caption", tint = CyanAccent, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            onClick = { onMoveSlide(slide.id, 1) },
                                            enabled = idx < state.slides.lastIndex && !state.isExportingVideo,
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move slide right", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onRemoveSlide(slide.id) },
                                        enabled = !state.isExportingVideo,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    ) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralError, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Remove", style = MaterialTheme.typography.labelSmall, color = CoralError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (bmp != null || state.slides.isNotEmpty()) {
            item {
                StudioCard {
                    Text(
                        if (state.slides.size > 1) "Animate Storyboard (${state.slides.size} slides) to MP4" else "Animate Photo to MP4 Video",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SceneMotionStyle.entries.forEach { style ->
                            FilterChip(
                                selected = state.motionStyle == style,
                                onClick = { onSelectMotionStyle(style) },
                                label = { Text(style.label) },
                                modifier = Modifier.testTag("scene_motion_${style.id}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                        Text("Audio Soundtrack (Muxed into MP4)", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SceneAudioSource.entries.forEach { src ->
                            val enabled = when (src) {
                                SceneAudioSource.NONE, SceneAudioSource.IMPORTED -> true
                                SceneAudioSource.STUDIO -> hasStudioAudio
                                SceneAudioSource.DIALOGUE -> hasDialogueAudio
                                SceneAudioSource.PROJECT -> hasProjectAudio
                                SceneAudioSource.MUSIC -> hasMusicAudio
                            }
                            FilterChip(
                                selected = state.audioSource == src,
                                enabled = enabled && !state.isExportingVideo,
                                onClick = {
                                    if (src == SceneAudioSource.IMPORTED) {
                                        audioPicker.launch(arrayOf("audio/*"))
                                    } else {
                                        onSelectAudioSource(src)
                                    }
                                },
                                leadingIcon = if (src == SceneAudioSource.IMPORTED) {
                                    { Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null,
                                label = { Text(src.label) },
                                modifier = Modifier.testTag("scene_audio_${src.id}"),
                            )
                        }
                    }
                    if (state.audioSource != SceneAudioSource.NONE && !state.audioTrackLabel.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Synced: ${state.audioTrackLabel}" + (state.audioDurationMs?.let {
                                " · ${TextAnalyzer.formatShortDuration(it.coerceAtMost(60_000L))}"
                            } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MintAccent,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val cueCount = state.subtitleCues.size
                            FilterChip(
                                selected = state.showSyncedSubtitles,
                                enabled = !state.isExportingVideo,
                                onClick = { onToggleSyncedSubtitles(!state.showSyncedSubtitles) },
                                label = {
                                    Text(if (cueCount > 0) "Synced Subtitles ($cueCount)" else "Synced Subtitles")
                                },
                                modifier = Modifier.testTag("scene_toggle_synced_subtitles"),
                            )
                            FilterChip(
                                selected = state.showWaveformOverlay,
                                enabled = !state.isExportingVideo,
                                onClick = { onToggleWaveformOverlay(!state.showWaveformOverlay) },
                                label = { Text("Waveform Overlay") },
                                modifier = Modifier.testTag("scene_toggle_waveform"),
                            )
                            FilterChip(
                                selected = state.karaokeHighlight,
                                enabled = !state.isExportingVideo && state.showSyncedSubtitles,
                                onClick = { onToggleKaraokeHighlight(!state.karaokeHighlight) },
                                label = { Text("Karaoke Highlight") },
                                modifier = Modifier.testTag("scene_toggle_karaoke"),
                            )
                            FilterChip(
                                selected = state.showSafeZoneGuide,
                                enabled = !state.isExportingVideo,
                                onClick = { onToggleSafeZoneGuide(!state.showSafeZoneGuide) },
                                label = { Text("Safe-Zone Guide") },
                                modifier = Modifier.testTag("scene_toggle_safe_zone"),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Color Grade Filter", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SceneColorFilter.entries.forEach { cf ->
                                FilterChip(
                                    selected = state.colorFilter == cf,
                                    enabled = !state.isExportingVideo,
                                    onClick = { onSelectColorFilter(cf) },
                                    label = { Text(cf.label, maxLines = 1) },
                                    modifier = Modifier.testTag("scene_filter_${cf.id}"),
                                )
                            }
                        }
                        if (state.showWaveformOverlay) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("Visualizer Style", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SceneVisualizerStyle.entries.forEach { vs ->
                                    FilterChip(
                                        selected = state.visualizerStyle == vs,
                                        enabled = !state.isExportingVideo,
                                        onClick = { onSelectVisualizerStyle(vs) },
                                        label = { Text(vs.label, maxLines = 1) },
                                        modifier = Modifier.testTag("scene_viz_${vs.id}"),
                                    )
                                }
                            }
                        }
                        if (state.audioSource != SceneAudioSource.MUSIC) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                                Text("Background Music Bed (Auto-Ducked)", style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilterChip(
                                    selected = false,
                                    enabled = hasMusicAudio && !state.isExportingVideo,
                                    onClick = onAttachAiMusicBed,
                                    label = { Text("Use AI Music") },
                                    modifier = Modifier.testTag("scene_bed_use_ai_music"),
                                )
                                FilterChip(
                                    selected = false,
                                    enabled = !state.isExportingVideo,
                                    onClick = { bgMusicPicker.launch(arrayOf("audio/*")) },
                                    label = { Text("Pick Music File") },
                                    modifier = Modifier.testTag("scene_bed_pick_file"),
                                )
                                if (state.bgMusicWavPath != null) {
                                    FilterChip(
                                        selected = true,
                                        enabled = !state.isExportingVideo,
                                        onClick = onClearBgMusicBed,
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove music bed", modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text(state.bgMusicLabel ?: "Music Bed") },
                                        modifier = Modifier.testTag("scene_bed_clear"),
                                    )
                                }
                            }
                            if (state.bgMusicWavPath != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                StudioSlider(
                                    label = "Music Bed Level",
                                    valueText = "${state.bgMusicGainDb.roundToInt()} dB",
                                    value = state.bgMusicGainDb,
                                    valueRange = -24f..-2f,
                                    onValueChange = onBgMusicGainChange,
                                    accentColor = VioletAccent,
                                )
                                StudioSlider(
                                    label = "Auto-Duck Depth",
                                    valueText = "${state.bgMusicDuckDepthDb.roundToInt()} dB",
                                    value = state.bgMusicDuckDepthDb,
                                    valueRange = -24f..-4f,
                                    onValueChange = onBgMusicDuckDepthChange,
                                    accentColor = MintAccent,
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(8.dp))
                        StudioSlider(
                            label = "Silent Clip Duration",
                            valueText = "${state.durationSeconds}s",
                            value = state.durationSeconds.toFloat(),
                            valueRange = 3f..(if (state.slides.size > 1) 24f else 12f),
                            onValueChange = { onDurationChange(it.roundToInt()) },
                            accentColor = CyanAccent,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = state.captionText,
                        onValueChange = onCaptionChange,
                        label = {
                            Text(
                                if (state.audioSource != SceneAudioSource.NONE && state.showSyncedSubtitles && state.subtitleCues.isNotEmpty()) {
                                    "Fallback caption (auto-synced cues active)"
                                } else {
                                    "Burned-in caption overlay (optional, EN / বাংলা)"
                                },
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("scene_caption_input"),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = state.introTitleCardText,
                            onValueChange = onIntroTitleCardChange,
                            label = { Text("Intro Title Card") },
                            placeholder = { Text("পর্ব ১: শুরু") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("scene_intro_title_input"),
                        )
                        OutlinedTextField(
                            value = state.watermarkText,
                            onValueChange = onWatermarkTextChange,
                            label = { Text("Watermark") },
                            placeholder = { Text("@MyChannel") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("scene_watermark_input"),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = state.outroCtaText,
                        onValueChange = onOutroCtaChange,
                        label = { Text("Outro CTA End-Card (last 3s)") },
                        placeholder = { Text("পরের পর্বের জন্য Subscribe করুন!") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("scene_outro_cta_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Subtitle Style & Position",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SceneSubtitleStyle.entries.forEach { style ->
                            FilterChip(
                                selected = state.subtitleStyle == style,
                                enabled = !state.isExportingVideo,
                                onClick = { onSelectSubtitleStyle(style) },
                                label = { Text(style.label) },
                                modifier = Modifier.testTag("scene_sub_style_${style.id}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SceneSubtitlePosition.entries.forEach { pos ->
                            FilterChip(
                                selected = state.subtitlePosition == pos,
                                enabled = !state.isExportingVideo,
                                onClick = { onSelectSubtitlePosition(pos) },
                                label = { Text(pos.label) },
                                modifier = Modifier.testTag("scene_sub_pos_${pos.id}"),
                            )
                        }
                        SceneSubtitleSize.entries.forEach { sz ->
                            FilterChip(
                                selected = state.subtitleSize == sz,
                                enabled = !state.isExportingVideo,
                                onClick = { onSelectSubtitleSize(sz) },
                                label = { Text(sz.label) },
                                modifier = Modifier.testTag("scene_sub_size_${sz.id}"),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onExportVideo,
                        enabled = !state.isExportingVideo && !state.isGeneratingImage,
                        colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = CyanOnPrimary),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("scene_export_mp4_button"),
                    ) {
                        if (state.isExportingVideo) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanOnPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Rendering MP4 ${(state.exportProgress * 100).roundToInt()}%…", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (state.slides.size > 1) "Render ${state.slides.size}-Slide MP4" else "Render Animated MP4",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (state.isExportingVideo) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { state.exportProgress.coerceIn(0f, 1f) },
                            color = CyanAccent,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        )
                    }

                    state.lastVideoPath?.let { path ->
                        val f = File(path)
                        if (f.exists()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = { previewFile = f },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MintAccent.copy(alpha = 0.16f),
                                        contentColor = MintAccent,
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scene_preview_mp4_button"),
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Preview MP4")
                                }
                                OutlinedButton(
                                    onClick = {
                                        ShareUtils.shareBinaryFile(
                                            context = context,
                                            file = f,
                                            title = "AI Scene Video",
                                            mimeType = "video/mp4",
                                            chooserLabel = "Share Video",
                                        )
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("scene_share_mp4_button"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingSlide?.let { slide ->
        AlertDialog(
            onDismissRequest = { editingSlide = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Slide Caption") },
            text = {
                OutlinedTextField(
                    value = editingSlideCaption,
                    onValueChange = { editingSlideCaption = it },
                    label = { Text("Caption for \"${slide.label}\"") },
                    placeholder = { Text("Optional EN / বাংলা overlay text") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("scene_slide_caption_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSlideCaption(slide.id, editingSlideCaption.trim())
                        editingSlide = null
                    },
                    modifier = Modifier.testTag("scene_slide_caption_save"),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSlide = null }) { Text("Cancel") }
            },
        )
    }

    previewFile?.let { file ->
        Mp4PreviewDialog(
            videoFile = file,
            title = if (state.slides.size > 1) "${state.slides.size}-Slide Storyboard Reel" else "Animated Scene Clip",
            isLandscape = state.aspectRatio == AudiogramAspectRatio.LANDSCAPE_16_9,
            onDismiss = { previewFile = null },
        )
    }
}
