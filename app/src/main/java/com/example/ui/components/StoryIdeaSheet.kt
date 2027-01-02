package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.engine.VaultCategory
import com.example.firebase.StoryIdeaItem
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryIdeaSheet(
    isGenerating: Boolean,
    ideas: List<StoryIdeaItem>,
    usedModel: String,
    errorMessage: String?,
    onGenerate: (genre: String, preferBengali: Boolean) -> Unit,
    onSendToStudio: (StoryIdeaItem) -> Unit,
    onSendToDialogue: (StoryIdeaItem) -> Unit,
    onSaveToVault: (StoryIdeaItem, VaultCategory) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val genres = listOf("হরর / ভূত", "পারিবারিক", "রহস্য / থ্রিলার", "হাসির", "মোটিভেশনাল")
    var selectedGenre by remember { mutableStateOf(genres.first()) }
    var preferBengali by remember { mutableStateOf(true) }

    val vaultCategory = when (selectedGenre) {
        "হরর / ভূত" -> VaultCategory.HORROR
        "হাসির" -> VaultCategory.COMEDY
        "মোটিভেশনাল" -> VaultCategory.MOTIVATION
        "পারিবারিক" -> VaultCategory.FAMILY
        else -> VaultCategory.OTHER
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AmberWarning.copy(alpha = 0.2f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = "Story Ideas & Hooks",
                        tint = AmberWarning,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Story Idea & Hook Generator",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Get 5 fresh viral story concepts with 3-second opening hooks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                genres.forEach { g ->
                    FilterChip(
                        selected = selectedGenre == g,
                        onClick = { selectedGenre = g },
                        label = { Text(g, maxLines = 1) },
                        modifier = Modifier.testTag("idea_genre_${g.hashCode()}"),
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = preferBengali,
                    onClick = { preferBengali = true },
                    label = { Text("বাংলা") },
                    modifier = Modifier.testTag("idea_lang_bn"),
                )
                FilterChip(
                    selected = !preferBengali,
                    onClick = { preferBengali = false },
                    label = { Text("English") },
                    modifier = Modifier.testTag("idea_lang_en"),
                )
            }

            Button(
                onClick = { onGenerate(selectedGenre, preferBengali) },
                enabled = !isGenerating,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("idea_generate_btn"),
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isGenerating) "Brainstorming 5 Ideas…" else "Generate 5 Story Hooks")
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(text = errorMessage, style = MaterialTheme.typography.bodySmall, color = CoralError)
            }

            if (ideas.isNotEmpty() && usedModel.isNotBlank()) {
                Text(
                    text = "Generated via $usedModel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ideas.forEachIndexed { idx, idea ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth().testTag("idea_card_$idx"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = idea.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyanAccent,
                        )
                        Text(
                            text = "Hook: \"${idea.hook}\"",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                        )
                        if (idea.premise.isNotBlank()) {
                            Text(
                                text = idea.premise,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onSendToStudio(idea)
                                    onDismiss()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Studio")
                            }
                            Button(
                                onClick = {
                                    onSendToDialogue(idea)
                                    onDismiss()
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Dialogue")
                            }
                            OutlinedButton(
                                onClick = { onSaveToVault(idea, vaultCategory) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Vault")
                            }
                        }
                    }
                }
            }
        }
    }
}
