package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.TheaterComedy
import androidx.compose.material.icons.rounded.VoiceChat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

/**
 * Balanced dark studio quick-access sheet for AI Drama production:
 * launch BD/EN dramatic templates, dramatic voices, SFX/project studio,
 * Music Lab, and Voice Cloning in one tap without crowding the bottom nav.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DramaQuickToolsSheet(
    onLaunchBdDrama: () -> Unit,
    onLaunchEnThriller: () -> Unit,
    onOpenVoices: () -> Unit,
    onOpenProjects: () -> Unit,
    onOpenMusicLab: () -> Unit,
    onOpenVoiceCloning: () -> Unit,
    onOpenScriptTab: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CoralError.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TheaterComedy,
                        contentDescription = null,
                        tint = CoralError,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = "AI Drama Quick Drawer",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "One-tap drama casts, SFX studio & export tools",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            QuickToolRow(
                title = "BD AI Drama Template",
                subtitle = "Farhana, Rafiq & Kamrul with Suspense, Fear & Heartbreak DSP",
                icon = Icons.Rounded.Forum,
                accent = CoralError,
                testTag = "quick_bd_drama_button",
                onClick = {
                    onDismiss()
                    onLaunchBdDrama()
                },
            )
            QuickToolRow(
                title = "EN Thriller Drama Template",
                subtitle = "Victoria, Damian & Adrian with dark tension & heroic pacing",
                icon = Icons.Rounded.TheaterComedy,
                accent = VioletAccent,
                testTag = "quick_en_thriller_button",
                onClick = {
                    onDismiss()
                    onLaunchEnThriller()
                },
            )
            QuickToolRow(
                title = "Dramatic Voice Cast Deck",
                subtitle = "Browse bn-BD & English male/female dramatic personas",
                icon = Icons.Rounded.RecordVoiceOver,
                accent = CyanAccent,
                testTag = "quick_voices_button",
                onClick = {
                    onDismiss()
                    onOpenVoices()
                },
            )
            QuickToolRow(
                title = "Projects, SFX Beds & MP4 Export",
                subtitle = "Mix rain/drone/thunder with ducking & export 16:9 or 9:16 video",
                icon = Icons.Rounded.FolderOpen,
                accent = MintAccent,
                testTag = "quick_projects_button",
                onClick = {
                    onDismiss()
                    onOpenProjects()
                },
            )
            QuickToolRow(
                title = "AI Music Lab",
                subtitle = "Score background drama themes to attach to your timeline",
                icon = Icons.Rounded.MusicNote,
                accent = AmberWarning,
                testTag = "quick_music_lab_button",
                onClick = {
                    onDismiss()
                    onOpenMusicLab()
                },
            )
            QuickToolRow(
                title = "Voice Cloning Studio",
                subtitle = "Train custom character DSP profiles for recurring roles",
                icon = Icons.Rounded.VoiceChat,
                accent = VioletAccent,
                testTag = "quick_cloning_button",
                onClick = {
                    onDismiss()
                    onOpenVoiceCloning()
                },
            )
            QuickToolRow(
                title = "Single Studio & Script Writer",
                subtitle = "Generate Bengali or English drama monologues & AI scripts",
                icon = Icons.Rounded.AutoAwesome,
                accent = CyanAccent,
                testTag = "quick_single_studio_button",
                onClick = {
                    onDismiss()
                    onOpenScriptTab()
                },
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickToolRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.30f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
