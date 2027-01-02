package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.CustomSoundItem
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

/** Compact reusable section allowing users to import MP3/WAV/M4A ambience or SFX files into their persistent library. */
@Composable
fun CustomSoundLibrarySection(
    items: List<CustomSoundItem>,
    selectedAmbienceId: String?,
    selectedSfxId: String?,
    onImportSound: (Uri, isAmbience: Boolean) -> Unit,
    onSelectAmbience: (CustomSoundItem?) -> Unit,
    onSelectSfx: (CustomSoundItem?) -> Unit,
    onPreviewSound: (CustomSoundItem) -> Unit,
    onDeleteSound: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ambiencePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportSound(uri, true) }

    val sfxPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onImportSound(uri, false) }

    val customBeds = items.filter { it.isAmbience }
    val customSfx = items.filterNot { it.isAmbience }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LibraryMusic,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "My Imported Sounds (${items.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { ambiencePicker.launch(arrayOf("audio/*")) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("import_custom_ambience_button"),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = MintAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ Ambience", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(
                onClick = { sfxPicker.launch(arrayOf("audio/*")) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("import_custom_sfx_button"),
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, tint = VioletAccent, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("+ SFX Clip", maxLines = 1, style = MaterialTheme.typography.labelSmall)
            }
        }

        if (customBeds.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(customBeds, key = { it.id }) { sound ->
                    val selected = selectedAmbienceId == sound.id
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) onSelectAmbience(null) else {
                                onSelectAmbience(sound)
                                onPreviewSound(sound)
                            }
                        },
                        label = { Text("♫ ${sound.name}", maxLines = 1) },
                        trailingIcon = {
                            IconButton(
                                onClick = { onDeleteSound(sound.id) },
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove ${sound.name}",
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MintAccent.copy(alpha = 0.2f),
                            selectedLabelColor = MintAccent,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        if (customSfx.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(customSfx, key = { it.id }) { sound ->
                    val selected = selectedSfxId == sound.id
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) onSelectSfx(null) else {
                                onSelectSfx(sound)
                                onPreviewSound(sound)
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        label = { Text("SFX: ${sound.name}", maxLines = 1) },
                        trailingIcon = {
                            IconButton(
                                onClick = { onDeleteSound(sound.id) },
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove ${sound.name}",
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                            selectedLabelColor = VioletAccent,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }
}
