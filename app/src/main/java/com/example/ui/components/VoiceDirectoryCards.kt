package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.EmotionalTone
import com.example.engine.NeuralVoiceProfile
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent
import kotlin.math.sin

fun profileAccentColor(colorSlot: Int): Color = when (colorSlot % 5) {
    0 -> CyanAccent
    1 -> VioletAccent
    2 -> MintAccent
    3 -> AmberWarning
    else -> CoralError
}

fun toneColor(tone: EmotionalTone): Color = when (tone) {
    EmotionalTone.ALL -> CyanAccent
    EmotionalTone.WARM -> AmberWarning
    EmotionalTone.ENERGETIC -> CoralError
    EmotionalTone.CALM -> MintAccent
    EmotionalTone.DRAMATIC -> VioletAccent
    EmotionalTone.AUTHORITATIVE -> CyanAccent
    EmotionalTone.STORYTELLING -> VioletAccent
    EmotionalTone.FUTURISTIC -> MintAccent
}

/** Compact spotlight card for featured neural voice profiles carousel. */
@Composable
fun FeaturedVoiceSpotlightCard(
    profile: NeuralVoiceProfile,
    isPlaying: Boolean,
    isSelected: Boolean,
    onPreviewToggle: () -> Unit,
    onUseProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = profileAccentColor(profile.colorSlot)
    val borderColor by animateColorAsState(
        targetValue = when {
            isPlaying -> MintAccent.copy(alpha = 0.75f)
            isSelected -> accent.copy(alpha = 0.7f)
            else -> accent.copy(alpha = 0.28f)
        },
        label = "spotlightBorder",
    )

    Surface(
        modifier = modifier
            .width(236.dp)
            .clickable { onUseProfile() }
            .testTag("featured_voice_${profile.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp,
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            accent.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    VoiceAvatarOrb(
                        initials = profile.initials,
                        accent = accent,
                        isPlaying = isPlaying,
                        sizeDp = 42,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = profile.accent.flagCode,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = accent,
                            )
                        }
                    }
                }

                Column {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = profile.roleTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                MiniProfileWaveform(
                    bars = profile.signatureWaveform,
                    accent = if (isPlaying) MintAccent else accent,
                    isAnimating = isPlaying,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = onPreviewToggle,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isPlaying) CoralError.copy(alpha = 0.2f) else accent.copy(alpha = 0.16f),
                            contentColor = if (isPlaying) CoralError else accent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("featured_preview_${profile.id}"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Stop preview" else "Preview voice",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPlaying) "Stop" else "Sample", maxLines = 1)
                    }
                }
            }
        }
    }
}

/** Full casting-deck profile card for the Neural Voice Directory. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NeuralVoiceProfileCard(
    profile: NeuralVoiceProfile,
    isPlaying: Boolean,
    isSelected: Boolean,
    isFavorite: Boolean,
    isCompared: Boolean,
    customPreviewText: String,
    onToggleFavorite: () -> Unit,
    onToggleCompare: () -> Unit,
    onPreviewToggle: () -> Unit,
    onUseProfile: () -> Unit,
    onSendToDialogue: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val accent = profileAccentColor(profile.colorSlot)
    val effectiveSample = customPreviewText.trim().ifBlank { profile.previewSampleText }
    val borderColor by animateColorAsState(
        targetValue = when {
            isPlaying -> MintAccent.copy(alpha = 0.72f)
            isCompared -> VioletAccent.copy(alpha = 0.72f)
            isSelected -> CyanAccent.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        label = "profileCardBorder",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("voice_profile_card_${profile.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (isPlaying || isSelected) 3.dp else 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VoiceAvatarOrb(
                    initials = profile.initials,
                    accent = accent,
                    isPlaying = isPlaying,
                    sizeDp = 50,
                )

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = profile.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active voice profile",
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = profile.roleTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Accent pill badge + quick favorite/compare actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("profile_fav_${profile.id}"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove favorite" else "Favorite ${profile.name}",
                            tint = if (isFavorite) CoralError else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onToggleCompare,
                        modifier = Modifier.testTag("profile_compare_${profile.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = if (isCompared) "Remove from compare" else "Compare ${profile.name}",
                            tint = if (isCompared) VioletAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = "${profile.accent.flagCode} · ${profile.accent.label}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = profile.localeTag,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = profile.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Emotional tone, gender & quality badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (profile.gender == "Female" || profile.gender == "Male") {
                    VoiceBadgePill(
                        text = profile.gender,
                        color = if (profile.gender == "Female") CoralError else CyanAccent,
                    )
                }
                profile.tones.forEach { tone ->
                    VoiceBadgePill(text = tone.label, color = toneColor(tone))
                }
                VoiceBadgePill(
                    text = profile.qualityBadge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Preview audio sample quote + live waveform strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    1.dp,
                    if (isPlaying) MintAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onPreviewToggle() }
                    .testTag("voice_sample_strip_${profile.id}"),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.VolumeUp else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = if (isPlaying) MintAccent else accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isPlaying) "Playing preview sample…" else if (customPreviewText.isNotBlank()) "Custom preview" else "Preview sample",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPlaying) MintAccent else accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "Rate ${signedPercent(profile.ratePercent)} · Pitch ${signedPercent(profile.pitchPercent)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "\"$effectiveSample\"",
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MiniProfileWaveform(
                        bars = profile.signatureWaveform,
                        accent = if (isPlaying) MintAccent else accent,
                        isAnimating = isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Best-for tags + Action buttons
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                profile.bestFor.forEach { use ->
                    Text(
                        text = "#$use",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onPreviewToggle,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isPlaying) CoralError.copy(alpha = 0.18f) else accent.copy(alpha = 0.14f),
                        contentColor = if (isPlaying) CoralError else accent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("profile_preview_${profile.id}"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Stop preview" else "Preview ${profile.name}",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isPlaying) "Stop" else "Preview", maxLines = 1)
                }

                Button(
                    onClick = onUseProfile,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyanAccent,
                        contentColor = Color(0xFF04101A),
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("profile_use_${profile.id}"),
                ) {
                    Text(
                        text = if (isSelected) "Active in Studio" else "Use in Studio",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            if (onSendToDialogue != null) {
                Spacer(modifier = Modifier.height(6.dp))
                FilledTonalButton(
                    onClick = onSendToDialogue,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = VioletAccent.copy(alpha = 0.14f),
                        contentColor = VioletAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_send_dialogue_${profile.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forum,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cast in Dialogue Lab", maxLines = 1, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun VoiceAvatarOrb(
    initials: String,
    accent: Color,
    isPlaying: Boolean,
    sizeDp: Int,
) {
    val ringColor = if (isPlaying) MintAccent else accent
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.32f),
                        MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                ),
            )
            .border(
                width = if (isPlaying) 2.dp else 1.2.dp,
                color = ringColor.copy(alpha = if (isPlaying) 0.9f else 0.5f),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMono,
                fontWeight = FontWeight.Bold,
            ),
            color = if (isPlaying) MintAccent else accent,
        )
    }
}

@Composable
fun MiniProfileWaveform(
    bars: List<Float>,
    accent: Color,
    isAnimating: Boolean,
    modifier: Modifier = Modifier,
) {
    val phase by if (isAnimating) {
        val transition = rememberInfiniteTransition(label = "eqWave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (Math.PI * 2).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "eqPhase",
        )
    } else {
        androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    }

    Canvas(modifier = modifier) {
        val data = if (bars.isEmpty()) List(16) { 0.35f } else bars
        val count = data.size
        val step = size.width / count
        val barWidth = (step * 0.52f).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f

        data.forEachIndexed { idx, baseAmp ->
            val dynamicAmp = if (isAnimating) {
                val mod = 0.55f + 0.45f * kotlin.math.abs(sin(phase + idx * 0.65f))
                (baseAmp * mod).coerceIn(0.18f, 1f)
            } else {
                baseAmp.coerceIn(0.14f, 0.95f)
            }
            val barH = (dynamicAmp * size.height * 0.92f).coerceAtLeast(3.dp.toPx())
            val x = idx * step + (step - barWidth) / 2f
            val y = centerY - barH / 2f
            drawRoundRect(
                color = if (isAnimating) accent else accent.copy(alpha = 0.55f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}

@Composable
fun VoiceBadgePill(
    text: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.32f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

private fun signedPercent(value: Int): String = if (value > 0) "+$value%" else "$value%"

/** Side-by-side A/B comparison panel for auditioning two neural voice profiles directly. */
@Composable
fun VoiceComparePanel(
    profiles: List<NeuralVoiceProfile>,
    activeAuditionKey: String?,
    onPreviewProfile: (NeuralVoiceProfile) -> Unit,
    onStopAudition: () -> Unit,
    onUseProfile: (NeuralVoiceProfile) -> Unit,
    onRemove: (NeuralVoiceProfile) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, VioletAccent.copy(alpha = 0.5f)),
        tonalElevation = 3.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null,
                        tint = VioletAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "A/B Voice Compare (${profiles.size}/2)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "Clear",
                    style = MaterialTheme.typography.labelLarge,
                    color = VioletAccent,
                    modifier = Modifier
                        .clickable { onClear() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("voices_compare_clear"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                profiles.forEach { profile ->
                    val accent = profileAccentColor(profile.colorSlot)
                    val isPlaying = activeAuditionKey == profile.id
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemove(profile) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove ${profile.name} from compare",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${profile.accent.flagCode} · ${profile.gender}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = accent,
                            )
                            Text(
                                text = "R ${signedPercent(profile.ratePercent)} · P ${signedPercent(profile.pitchPercent)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            MiniProfileWaveform(
                                bars = profile.signatureWaveform,
                                accent = if (isPlaying) MintAccent else accent,
                                isAnimating = isPlaying,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp),
                            )
                            FilledTonalButton(
                                onClick = { if (isPlaying) onStopAudition() else onPreviewProfile(profile) },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isPlaying) CoralError.copy(alpha = 0.2f) else accent.copy(alpha = 0.16f),
                                    contentColor = if (isPlaying) CoralError else accent,
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPlaying) "Stop" else "Play", maxLines = 1)
                            }
                            Button(
                                onClick = { onUseProfile(profile) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CyanAccent,
                                    contentColor = Color(0xFF04101A),
                                ),
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Text("Use", maxLines = 1, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (profiles.size == 1) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(
                            modifier = Modifier.padding(16.dp).height(160.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Tap the compare icon on a second voice",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
