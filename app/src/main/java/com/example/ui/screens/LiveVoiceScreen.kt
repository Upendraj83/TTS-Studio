package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.ShareUtils
import com.example.engine.LivePhraseEntry
import com.example.ui.LiveTurn
import com.example.ui.LiveVoiceUiState
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.StudioCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

private val liveVoices = listOf("PUCK", "AOEDE", "KORE", "CHARON", "FENRIR")
private val translateSourceLanguages = listOf("Auto", "English", "Bengali (BD)", "Hindi", "Spanish", "French", "Arabic", "Japanese", "German", "Korean")
private val translateTargetLanguages = listOf("Bengali (BD)", "English", "Hindi", "Spanish", "French", "Arabic", "Japanese", "German", "Korean")

@Composable
fun LiveVoiceScreen(
    state: LiveVoiceUiState,
    onSelectVoice: (String) -> Unit,
    onSystemPromptChange: (String) -> Unit,
    onToggleTranslateMode: (Boolean) -> Unit = {},
    onSelectSourceLanguage: (String) -> Unit = {},
    onSelectTargetLanguage: (String) -> Unit = {},
    onSwapLanguages: () -> Unit = {},
    onStartConversation: () -> Unit,
    onStopConversation: () -> Unit,
    onSaveTranscript: () -> Unit,
    onSendToDialogue: () -> Unit,
    onSpeakTranslation: (String) -> Unit = {},
    phrasebook: List<LivePhraseEntry> = emptyList(),
    onSaveTurnToPhrasebook: (LiveTurn) -> Unit = {},
    onTogglePhraseFavorite: (String) -> Unit = {},
    onDeletePhrase: (String) -> Unit = {},
    onSendPhraseToStudio: (String) -> Unit = {},
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    var showFavoritesOnly by remember { mutableStateOf(false) }
    var phrasebookQuery by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartConversation()
        } else {
            onNotify("Microphone permission is required for live voice conversations.")
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "liveOrb")
    val orbScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state.isActive) 1.14f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (state.isActive) 850 else 1800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orbScale",
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            StudioCard(highlighted = state.isActive) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .scale(if (state.isActive) orbScale else 1f)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = if (state.isActive) {
                                        listOf(MintAccent.copy(alpha = 0.35f), CyanAccent.copy(alpha = 0.14f), Color.Transparent)
                                    } else {
                                        listOf(VioletAccent.copy(alpha = 0.28f), CyanAccent.copy(alpha = 0.10f), Color.Transparent)
                                    },
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        if (state.isActive) listOf(MintAccent, CyanAccent)
                                        else listOf(CyanAccent, VioletAccent),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (state.isActive) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                                contentDescription = if (state.isActive) "Live conversation active" else "Start live voice",
                                tint = Color(0xFF04101A),
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = !state.isTranslateMode,
                            onClick = { onToggleTranslateMode(false) },
                            enabled = !state.isActive && !state.isConnecting,
                            label = { Text("Voice Chat") },
                            leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("live_mode_chat_chip"),
                        )
                        FilterChip(
                            selected = state.isTranslateMode,
                            onClick = { onToggleTranslateMode(true) },
                            enabled = !state.isActive && !state.isConnecting,
                            label = { Text("Live Translate") },
                            leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("live_mode_translate_chip"),
                        )
                    }

                    Text(
                        text = when {
                            state.isActive && state.isTranslateMode -> "Live Translation Active (${state.sourceLanguage} → ${state.targetLanguage})"
                            state.isActive -> "Live Conversation Active"
                            state.isConnecting -> "Connecting to gemini-4-live…"
                            state.isTranslateMode -> "Live Speech Translator"
                            else -> "Live Voice Studio"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (state.isTranslateMode) {
                            "Speak naturally into your mic — gemini-4-live listens and immediately speaks back the live translation with dual transcripts."
                        } else {
                            "Full-duplex real-time speech with interruptions and live transcripts powered by gemini-4-live."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (state.isActive) {
                        Button(
                            onClick = onStopConversation,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralError,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("live_voice_end_button"),
                        ) {
                            Icon(Icons.Rounded.CallEnd, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("End Conversation", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO,
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    onStartConversation()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !state.isConnecting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintAccent,
                                contentColor = Color(0xFF04101A),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("live_voice_start_button"),
                        ) {
                            if (state.isConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF04101A),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Connecting…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Live Voice", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        if (state.isTranslateMode) {
            item {
                StudioCard(highlighted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Translation Pair", style = MaterialTheme.typography.titleSmall)
                        IconButton(
                            onClick = onSwapLanguages,
                            enabled = !state.isActive && !state.isConnecting && state.sourceLanguage != "Auto",
                            modifier = Modifier.testTag("live_swap_languages_button"),
                        ) {
                            Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap source and target language", tint = CyanAccent)
                        }
                    }
                    Text("Speak in", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        translateSourceLanguages.forEach { lang ->
                            FilterChip(
                                selected = state.sourceLanguage == lang,
                                onClick = { onSelectSourceLanguage(lang) },
                                enabled = !state.isActive && !state.isConnecting,
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = CyanAccent,
                                ),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Translate & speak in", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        translateTargetLanguages.forEach { lang ->
                            FilterChip(
                                selected = state.targetLanguage == lang,
                                onClick = { onSelectTargetLanguage(lang) },
                                enabled = !state.isActive && !state.isConnecting,
                                label = { Text(lang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = MintAccent,
                                ),
                            )
                        }
                    }
                }
            }
        }

        item {
            StudioCard {
                Text(
                    text = "Voice Persona",
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    liveVoices.forEach { voice ->
                        val selected = state.selectedVoice == voice
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectVoice(voice) },
                            enabled = !state.isActive && !state.isConnecting,
                            label = { Text(voice.lowercase().replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                selectedLabelColor = CyanAccent,
                            ),
                            modifier = Modifier.testTag("live_voice_chip_${voice.lowercase()}"),
                        )
                    }
                }

                if (!state.isTranslateMode) {
                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.systemPrompt,
                        onValueChange = onSystemPromptChange,
                        enabled = !state.isActive && !state.isConnecting,
                        label = { Text("System instruction") },
                        minLines = 2,
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanAccent,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedLabelColor = CyanAccent,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("live_voice_prompt_input"),
                    )
                }
            }
        }

        if (!state.goAwayNotice.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AmberWarning.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = AmberWarning,
                        )
                        Text(
                            text = state.goAwayNotice,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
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
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = CoralError,
                        )
                        Text(
                            text = state.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Live Transcript",
                    style = MaterialTheme.typography.titleSmall,
                )
                if (state.turns.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onSaveTranscript,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MintAccent.copy(alpha = 0.16f),
                                contentColor = MintAccent,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("live_save_transcript_button"),
                        ) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = onSendToDialogue,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = VioletAccent.copy(alpha = 0.2f),
                                contentColor = VioletAccent,
                            ),
                            modifier = Modifier
                                .weight(1.3f)
                                .height(48.dp)
                                .testTag("live_send_dialogue_button"),
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send to Dialogue", maxLines = 1)
                        }
                    }
                }
            }
        }

        if (state.turns.isEmpty()) {
            item {
                EmptyStudioPlaceholder(
                    title = "Ready to talk",
                    subtitle = "Tap Start Live Voice and speak naturally. Both sides of the conversation appear here in real time.",
                )
            }
        } else {
            items(state.turns, key = { it.id }) { turn ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (turn.isUser) {
                        CyanAccent.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        1.dp,
                        if (turn.isUser) CyanAccent.copy(alpha = 0.4f)
                        else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = turn.speaker,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (turn.isUser) CyanAccent else MintAccent,
                                fontWeight = FontWeight.Bold,
                            )
                            if (!turn.isUser && turn.text.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onSaveTurnToPhrasebook(turn) },
                                        modifier = Modifier.testTag("live_bookmark_turn_${turn.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BookmarkAdd,
                                            contentDescription = "Save to Phrasebook",
                                            tint = AmberWarning,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSpeakTranslation(turn.text) },
                                        modifier = Modifier.testTag("live_speak_turn_${turn.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RecordVoiceOver,
                                            contentDescription = "Speak in Studio or cloned voice",
                                            tint = MintAccent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = turn.text,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }

        if (phrasebook.isNotEmpty()) {
            val q = phrasebookQuery.trim().lowercase()
            val filtered = phrasebook.filter { entry ->
                val favOk = !showFavoritesOnly || entry.isFavorite
                val qOk = q.isEmpty() ||
                    entry.sourceText.lowercase().contains(q) ||
                    entry.translatedText.lowercase().contains(q) ||
                    entry.sourceLanguage.lowercase().contains(q) ||
                    entry.targetLanguage.lowercase().contains(q)
                favOk && qOk
            }
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Saved Phrasebook (${phrasebook.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                fun esc(v: String) = "\"" + v.replace("\"", "\"\"") + "\""
                                val csv = buildString {
                                    append("Source Language,Target Language,Source Text,Translated Text,Favorite\n")
                                    phrasebook.forEach { e ->
                                        append(esc(e.sourceLanguage)).append(',')
                                        append(esc(e.targetLanguage)).append(',')
                                        append(esc(e.sourceText)).append(',')
                                        append(esc(e.translatedText)).append(',')
                                        append(if (e.isFavorite) "Yes" else "No").append('\n')
                                    }
                                }
                                ShareUtils.shareSubtitleFile(
                                    context = context,
                                    content = csv,
                                    fileName = "live_phrasebook.csv",
                                    mimeType = "text/csv",
                                )
                            },
                            modifier = Modifier.testTag("phrasebook_export_csv"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = "Export phrasebook CSV", tint = MintAccent)
                        }
                        FilterChip(
                            selected = !showFavoritesOnly,
                            onClick = { showFavoritesOnly = false },
                            label = { Text("All") },
                            modifier = Modifier.testTag("phrasebook_filter_all"),
                        )
                        FilterChip(
                            selected = showFavoritesOnly,
                            onClick = { showFavoritesOnly = true },
                            label = { Text("Favs") },
                            modifier = Modifier.testTag("phrasebook_filter_fav"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = phrasebookQuery,
                    onValueChange = { phrasebookQuery = it },
                    placeholder = { Text("Search phrases or languages…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = if (phrasebookQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { phrasebookQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("phrasebook_search_input"),
                )
            }

            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = if (phrasebookQuery.isNotBlank()) "No phrases match \"$phrasebookQuery\"."
                        else "No starred phrases yet. Tap the star on any saved translation to favorite it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(filtered, key = { "pb_${it.id}" }) { entry ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (entry.isFavorite) AmberWarning.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${entry.sourceLanguage} → ${entry.targetLanguage}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { onTogglePhraseFavorite(entry.id) },
                                        modifier = Modifier.testTag("phrasebook_fav_${entry.id}"),
                                    ) {
                                        Icon(
                                            imageVector = if (entry.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = if (entry.isFavorite) "Remove favorite" else "Favorite phrase",
                                            tint = if (entry.isFavorite) AmberWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Translation", entry.translatedText))
                                            onNotify("Copied translation")
                                        },
                                        modifier = Modifier.testTag("phrasebook_copy_${entry.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy translation",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeletePhrase(entry.id) },
                                        modifier = Modifier.testTag("phrasebook_delete_${entry.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete phrase",
                                            tint = CoralError,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            if (entry.sourceText.isNotBlank()) {
                                Text(
                                    text = entry.sourceText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = entry.translatedText,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = { onSpeakTranslation(entry.translatedText) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MintAccent.copy(alpha = 0.16f),
                                        contentColor = MintAccent,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("phrasebook_speak_${entry.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Speak", maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = { onSendPhraseToStudio(entry.translatedText) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = VioletAccent.copy(alpha = 0.16f),
                                        contentColor = VioletAccent,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("phrasebook_studio_${entry.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("To Studio", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
