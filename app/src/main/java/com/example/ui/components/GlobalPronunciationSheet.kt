package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.GlobalPronunciationStore
import com.example.engine.PronunciationRule
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

private val LOCALE_OPTIONS = listOf(
    "" to "All",
    "en" to "EN",
    "bn-BD" to "bn-BD",
)

private val FILTER_OPTIONS = listOf(
    "__all__" to "All",
    "" to "Universal",
    "en" to "EN",
    "bn-BD" to "bn-BD",
)

/**
 * Reusable modal editor for the global pronunciation dictionary shared across
 * Single Studio, Dialogue Lab, and Projects.
 */
@Composable
fun GlobalPronunciationSheet(
    rules: List<PronunciationRule>,
    onAddRule: (word: String, spoken: String, locale: String) -> Unit,
    onDeleteRule: (String) -> Unit,
    onAddStarterPresets: () -> Unit,
    onAddBanglaPack: () -> Unit = {},
    onUpdateRule: (ruleId: String, word: String, spoken: String, locale: String) -> Unit = { _, _, _, _ -> },
    onImportRulesJson: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var wordInput by remember { mutableStateOf("") }
    var spokenInput by remember { mutableStateOf("") }
    var selectedLocale by remember { mutableStateOf("") }
    var editingRuleId by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var localeFilter by remember { mutableStateOf("__all__") }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val parsed = GlobalPronunciationStore.deserialize(raw)
            if (parsed.isEmpty()) {
                importFeedback = "No valid pronunciation rules found in that JSON file."
            } else {
                onImportRulesJson(raw)
                importFeedback = "Imported ${parsed.size} rule(s) from JSON."
            }
        }.onFailure {
            importFeedback = "Could not read selected JSON file."
        }
    }

    val filteredRules = remember(rules, searchQuery, localeFilter) {
        val q = searchQuery.trim().lowercase()
        rules.filter { rule ->
            val matchLocale = when (localeFilter) {
                "__all__" -> true
                "" -> rule.locale.isBlank()
                else -> rule.locale.equals(localeFilter, ignoreCase = true)
            }
            val matchQuery = q.isEmpty() ||
                rule.word.lowercase().contains(q) ||
                rule.spoken.lowercase().contains(q) ||
                rule.locale.lowercase().contains(q)
            matchLocale && matchQuery
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RecordVoiceOver,
                    contentDescription = null,
                    tint = CyanAccent,
                )
                Column {
                    Text(
                        text = "Global Pronunciation Dict",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "${rules.size} rule(s) · Studio, Dialogue & Projects",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (editingRuleId != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = AmberWarning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Editing rule",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberWarning,
                                fontWeight = FontWeight.SemiBold,
                            )
                            TextButton(
                                onClick = {
                                    editingRuleId = null
                                    wordInput = ""
                                    spokenInput = ""
                                    selectedLocale = ""
                                },
                                modifier = Modifier.testTag("global_dict_cancel_edit_button"),
                            ) {
                                Text("Cancel", color = AmberWarning)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = wordInput,
                        onValueChange = { wordInput = it },
                        label = { Text("Word / Acronym") },
                        placeholder = { Text("e.g. Dr.") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("global_dict_word_input"),
                    )
                    OutlinedTextField(
                        value = spokenInput,
                        onValueChange = { spokenInput = it },
                        label = { Text("Speak As") },
                        placeholder = { Text("Doctor") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("global_dict_spoken_input"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(LOCALE_OPTIONS) { (code, label) ->
                            FilterChip(
                                selected = selectedLocale == code,
                                onClick = { selectedLocale = code },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                    selectedLabelColor = CyanAccent,
                                ),
                                modifier = Modifier.testTag("global_dict_locale_${code.ifBlank { "all" }}"),
                            )
                        }
                    }
                    val isEditing = editingRuleId != null
                    Button(
                        onClick = {
                            if (wordInput.isNotBlank() && spokenInput.isNotBlank()) {
                                val targetId = editingRuleId
                                if (targetId != null) {
                                    onUpdateRule(targetId, wordInput.trim(), spokenInput.trim(), selectedLocale)
                                    editingRuleId = null
                                } else {
                                    onAddRule(wordInput.trim(), spokenInput.trim(), selectedLocale)
                                }
                                wordInput = ""
                                spokenInput = ""
                            }
                        },
                        enabled = wordInput.isNotBlank() && spokenInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isEditing) AmberWarning else CyanAccent,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("global_dict_add_button"),
                    ) {
                        Icon(
                            imageVector = if (isEditing) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isEditing) "Update" else "Add")
                    }
                }

                // Quick presets + standalone JSON import/export row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            TextButton(
                                onClick = onAddStarterPresets,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("global_dict_presets_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = VioletAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Presets", color = VioletAccent, maxLines = 1)
                            }
                        }
                        item {
                            TextButton(
                                onClick = onAddBanglaPack,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("global_dict_bangla_pack_button"),
                            ) {
                                Text("বাংলা Pack", color = MintAccent, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("global_dict_import_json_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = "Import dictionary JSON",
                            tint = MintAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val json = GlobalPronunciationStore.serialize(rules)
                            ShareUtils.shareSubtitleFile(
                                context = context,
                                content = json,
                                fileName = "global_pronunciation_dict.json",
                                mimeType = "application/json",
                            )
                        },
                        enabled = rules.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("global_dict_export_json_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Export dictionary JSON",
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export", maxLines = 1)
                    }
                }

                importFeedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MintAccent,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (rules.isNotEmpty()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search word or replacement…") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("global_dict_clear_search"),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("global_dict_search_input"),
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(FILTER_OPTIONS) { (code, label) ->
                            FilterChip(
                                selected = localeFilter == code,
                                onClick = { localeFilter = code },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintAccent.copy(alpha = 0.16f),
                                    selectedLabelColor = MintAccent,
                                ),
                                modifier = Modifier.testTag("global_dict_filter_${code.ifBlank { "universal" }}"),
                            )
                        }
                    }
                }

                if (rules.isEmpty()) {
                    Text(
                        text = "No global rules yet. Add abbreviations, names, or Bengali terms above to standardize pronunciation everywhere.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else if (filteredRules.isEmpty()) {
                    Text(
                        text = "No rules match your search or locale filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filteredRules, key = { it.id }) { rule ->
                            val isBeingEdited = editingRuleId == rule.id
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    if (isBeingEdited) AmberWarning else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "${rule.word} → ${rule.spoken}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            if (rule.locale.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = MintAccent.copy(alpha = 0.14f),
                                                ) {
                                                    Text(
                                                        text = rule.locale,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MintAccent,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            editingRuleId = rule.id
                                            wordInput = rule.word
                                            spokenInput = rule.spoken
                                            selectedLocale = rule.locale
                                        },
                                        modifier = Modifier.testTag("global_dict_edit_${rule.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "Edit rule ${rule.word}",
                                            tint = AmberWarning,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (editingRuleId == rule.id) {
                                                editingRuleId = null
                                                wordInput = ""
                                                spokenInput = ""
                                                selectedLocale = ""
                                            }
                                            onDeleteRule(rule.id)
                                        },
                                        modifier = Modifier.testTag("global_dict_delete_${rule.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete rule ${rule.word}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("global_dict_done_button"),
            ) {
                Text("Done")
            }
        },
    )
}
