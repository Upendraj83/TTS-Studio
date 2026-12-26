package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

private data class TourStep(
    val title: String,
    val subtitle: String,
    val bullets: List<String>,
    val icon: ImageVector,
    val accent: Color,
)

/**
 * Interactive 4-step first-run walkthrough introducing TTS+Voice Studio Pro+AI,
 * with a one-tap Sample Podcast Project launcher on the final step.
 */
@Composable
fun OnboardingTourDialog(
    onDismiss: () -> Unit,
    onLoadSampleProject: () -> Unit,
) {
    val steps = remember {
        listOf(
            TourStep(
                title = "Single Voice Studio",
                subtitle = "Craft broadcast-ready voiceovers in seconds.",
                bullets = listOf(
                    "Write scripts manually or draft/rewrite with AI.",
                    "Tune speed, pitch, volume, and mastering presets.",
                    "Trim silence and reduce noise right after synthesis.",
                ),
                icon = Icons.Rounded.GraphicEq,
                accent = CyanAccent,
            ),
            TourStep(
                title = "Multi-Speaker Dialogue",
                subtitle = "Turn scripts into natural conversations.",
                bullets = listOf(
                    "Cast distinct voices or trained clone models per character.",
                    "Adjust emotion, intensity, and pauses turn by turn.",
                    "Mix everything into one track with SRT/VTT captions.",
                ),
                icon = Icons.Rounded.Forum,
                accent = VioletAccent,
            ),
            TourStep(
                title = "AI Lab & Voice Cloning",
                subtitle = "Transcribe, talk live, score music, and clone voices.",
                bullets = listOf(
                    "Stream audio transcriptions with timestamps & translation.",
                    "Train few-shot speaker models with live loss & EQ charts.",
                    "Apply cloned speaker DSP directly inside Studio, Dialogue & Projects.",
                ),
                icon = Icons.Rounded.AutoAwesome,
                accent = MintAccent,
            ),
            TourStep(
                title = "Projects, Mixer & Exports",
                subtitle = "Everything you need to ship episodes.",
                bullets = listOf(
                    "Shape each line with parametric EQ, reverb IR, and ducking.",
                    "Export SRT/VTT subtitles, 9:16 MP4 audiograms & ZIP bundles.",
                    "Open Help anytime from the top-right menu for the PDF manual.",
                ),
                icon = Icons.Rounded.FolderOpen,
                accent = AmberWarning,
            ),
        )
    }

    var stepIndex by remember { mutableIntStateOf(0) }
    val step = steps[stepIndex]
    val isLast = stepIndex == steps.lastIndex

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, step.accent.copy(alpha = 0.32f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_tour_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(step.accent.copy(alpha = 0.14f), Color.Transparent),
                        ),
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(step.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = step.icon,
                        contentDescription = null,
                        tint = step.accent,
                        modifier = Modifier.size(32.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = step.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = step.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    step.bullets.forEach { bullet ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 7.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(step.accent),
                            )
                            Text(
                                text = bullet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Step progress dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    steps.indices.forEach { idx ->
                        val active = idx == stepIndex
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 22.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) step.accent
                                    else MaterialTheme.colorScheme.outlineVariant,
                                ),
                        )
                    }
                }

                if (isLast) {
                    Button(
                        onClick = {
                            onLoadSampleProject()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintAccent,
                            contentColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tour_load_sample_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RocketLaunch,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Load Sample Podcast Project")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (stepIndex == 0) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("tour_skip_button"),
                        ) {
                            Text("Skip")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { stepIndex-- },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tour_back_button"),
                        ) {
                            Text("Back")
                        }
                    }

                    Button(
                        onClick = {
                            if (isLast) onDismiss() else stepIndex++
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = step.accent,
                            contentColor = MaterialTheme.colorScheme.background,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tour_next_button"),
                    ) {
                        Text(if (isLast) "Start Creating" else "Next")
                    }
                }
            }
        }
    }
}
