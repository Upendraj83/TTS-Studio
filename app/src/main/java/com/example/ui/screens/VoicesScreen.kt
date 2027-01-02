package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.ui.platform.LocalContext
import com.example.data.ShareUtils
import com.example.engine.CustomCharacter
import com.example.engine.CustomCharacterStore
import com.example.ui.components.CustomCharacterBuilderDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.engine.AccentTag
import com.example.engine.DeviceVoiceInfo
import com.example.engine.EmotionalTone
import com.example.engine.NeuralVoiceProfile
import com.example.engine.VoiceDirectoryCatalog
import com.example.ui.components.EmptyStudioPlaceholder
import com.example.ui.components.FeaturedVoiceSpotlightCard
import com.example.ui.components.NeuralVoiceProfileCard
import com.example.ui.components.StudioCard
import com.example.ui.components.VoiceBadgePill
import com.example.ui.components.VoiceComparePanel
import com.example.ui.components.toneColor
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import com.example.ui.theme.VioletAccent

private enum class DirectoryViewMode(val label: String) {
    PROFILES("Neural Profiles"),
    DEVICE("Device Voices"),
}

@Composable
fun VoicesScreen(
    voices: List<DeviceVoiceInfo>,
    selectedVoiceId: String,
    activeProfileId: String?,
    activeAuditionKey: String?,
    favoriteProfileIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onPreviewProfile: (NeuralVoiceProfile, String) -> Unit,
    onUseProfileInStudio: (NeuralVoiceProfile) -> Unit,
    onSendProfileToDialogue: ((NeuralVoiceProfile) -> Unit)? = null,
    onAuditionVoice: (DeviceVoiceInfo) -> Unit,
    onStopAudition: () -> Unit,
    onUseInStudio: (DeviceVoiceInfo) -> Unit,
    onSendDeviceVoiceToDialogue: ((DeviceVoiceInfo) -> Unit)? = null,
    onOpenVoiceLab: (() -> Unit)? = null,
    customCharacters: List<CustomCharacter> = emptyList(),
    onSaveCustomCharacter: (CustomCharacter) -> Unit = {},
    onDeleteCustomCharacter: (String) -> Unit = {},
    onSendCustomCharacterToDialogue: (CustomCharacter) -> Unit = {},
    onImportCustomCharactersJson: (String) -> Unit = {},
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val importCharsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (raw.isNotBlank()) {
                onImportCustomCharactersJson(raw)
            } else {
                onNotify("Selected JSON file is empty.")
            }
        }.onFailure {
            onNotify("Could not read JSON file.")
        }
    }
    var mode by rememberSaveable { mutableStateOf(DirectoryViewMode.PROFILES) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedTone by rememberSaveable { mutableStateOf(EmotionalTone.ALL) }
    var selectedAccent by rememberSaveable { mutableStateOf(AccentTag.ALL) }
    var genderFilter by rememberSaveable { mutableStateOf("All") }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var showCustomSample by rememberSaveable { mutableStateOf(false) }
    var customSampleText by rememberSaveable { mutableStateOf("") }
    var showCharBuilder by remember { mutableStateOf(false) }
    var comparedIds by rememberSaveable { mutableStateOf(listOf<String>()) }
    var localeFilter by rememberSaveable { mutableStateOf("All") }
    var offlineOnly by rememberSaveable { mutableStateOf(false) }

    val allProfiles = VoiceDirectoryCatalog.profiles
    val featuredProfiles = remember(allProfiles) { allProfiles.filter { it.isFeatured } }
    val comparedProfiles = remember(allProfiles, comparedIds) {
        comparedIds.mapNotNull { id -> allProfiles.firstOrNull { it.id == id } }
    }

    val toggleCompare: (String) -> Unit = { id ->
        comparedIds = when {
            id in comparedIds -> comparedIds - id
            comparedIds.size >= 2 -> listOf(comparedIds.last(), id)
            else -> comparedIds + id
        }
    }

    val filteredProfiles = remember(allProfiles, query, selectedTone, selectedAccent, genderFilter, favoritesOnly, favoriteProfileIds) {
        val q = query.trim().lowercase()
        allProfiles.filter { p ->
            val matchQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.roleTitle.lowercase().contains(q) ||
                p.tagline.lowercase().contains(q) ||
                p.accent.label.lowercase().contains(q) ||
                p.localeTag.lowercase().contains(q) ||
                p.gender.lowercase().contains(q) ||
                ((q.contains("bangla") || q.contains("bengali") || q.contains("বাংলা")) && p.accent == AccentTag.BENGALI) ||
                ((q == "bd" || q.contains("bangladesh") || q.contains("dhaka") || q.contains("বাংলাদেশ") || q.contains("ঢাকা")) && p.localeTag.equals("bn-BD", ignoreCase = true)) ||
                ((q.contains("family") || q.contains("পরিবার")) && p.bestFor.any { it.contains("Family") || it.contains("পরিবার") }) ||
                ((q.contains("village") || q.contains("rural") || q.contains("গ্রাম")) && p.bestFor.any { it.contains("গ্রাম") }) ||
                ((q.contains("city") || q.contains("urban") || q.contains("শহর")) && p.bestFor.any { it.contains("শহর") }) ||
                (q.contains("drama") && p.tones.contains(EmotionalTone.DRAMATIC)) ||
                p.bestFor.any { it.lowercase().contains(q) } ||
                p.tones.any { it.label.lowercase().contains(q) }
            val matchTone = selectedTone == EmotionalTone.ALL || p.tones.contains(selectedTone)
            val matchAccent = selectedAccent == AccentTag.ALL || p.accent == selectedAccent
            val matchGender = genderFilter == "All" || p.gender.equals(genderFilter, ignoreCase = true)
            val matchFav = !favoritesOnly || p.id in favoriteProfileIds
            matchQuery && matchTone && matchAccent && matchGender && matchFav
        }
    }

    val localeOptions = remember(voices) {
        val prefixes = voices.map { it.localeTag.substringBefore('-').uppercase() }.distinct().sorted()
        listOf("All") + prefixes
    }

    val filteredDeviceVoices = remember(voices, query, localeFilter, offlineOnly) {
        val q = query.trim().lowercase()
        voices.filter { v ->
            val matchQuery = q.isEmpty() ||
                v.displayName.lowercase().contains(q) ||
                v.localeTag.lowercase().contains(q) ||
                v.languageLabel.lowercase().contains(q) ||
                v.id.lowercase().contains(q)
            val matchLocale = localeFilter == "All" ||
                v.localeTag.startsWith(localeFilter, ignoreCase = true)
            val matchOffline = !offlineOnly || !v.requiresNetwork
            matchQuery && matchLocale && matchOffline
        }
    }

    val showFeaturedStrip = mode == DirectoryViewMode.PROFILES &&
        query.isBlank() &&
        selectedTone == EmotionalTone.ALL &&
        selectedAccent == AccentTag.ALL &&
        genderFilter == "All" &&
        !favoritesOnly

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_voice_directory_hero_1798121543624)
    } else {
        null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val twoColumns = maxWidth >= 620.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(166.dp)
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.img_voice_directory_hero_1798121543624,
                        contentDescription = "Neural voice directory acoustic studio banner",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Directional scrim so headline and stats stay razor-sharp
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xEE070B12),
                                        Color(0xC20B111E),
                                        Color(0x330B0F17),
                                    ),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            VoiceBadgePill("${allProfiles.size} Neural Profiles", CyanAccent)
                            VoiceBadgePill("${voices.size} Device Voices", MintAccent)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Voice Directory",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = "Audition curated personas with accent tags, emotional tone filters, and live sample playback.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.84f),
                                maxLines = 2,
                                modifier = Modifier.fillMaxWidth(0.76f),
                            )
                        }
                    }
                }
            }

            // My Custom Characters Builder Strip
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "আমার চরিত্রসমূহ (${customCharacters.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        OutlinedButton(
                            onClick = { showCharBuilder = true },
                            modifier = Modifier.testTag("voices_create_character_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("নতুন চরিত্র", maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = { importCharsLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            modifier = Modifier.testTag("voices_import_characters_json_button"),
                        ) {
                            Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanAccent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import JSON", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                        }
                        TextButton(
                            onClick = {
                                val json = CustomCharacterStore.serialize(customCharacters)
                                ShareUtils.shareSubtitleFile(
                                    context = context,
                                    content = json,
                                    fileName = "bd_custom_characters.json",
                                    mimeType = "application/json",
                                )
                            },
                            enabled = customCharacters.isNotEmpty(),
                            modifier = Modifier.testTag("voices_export_characters_json_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = MintAccent)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export JSON", style = MaterialTheme.typography.labelMedium, color = if (customCharacters.isNotEmpty()) MintAccent else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (customCharacters.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(customCharacters, key = { it.id }) { ch ->
                                val prof = ch.toNeuralVoiceProfile()
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.width(232.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ch.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                )
                                                Text(
                                                    text = "${ch.role} · ${ch.ageGroup.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                            }
                                            IconButton(onClick = { onDeleteCustomCharacter(ch.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete ${ch.name}",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            TextButton(
                                                onClick = { onPreviewProfile(prof, ch.sampleText) },
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text("শুনুন")
                                            }
                                            TextButton(
                                                onClick = { onSendCustomCharacterToDialogue(ch) },
                                            ) {
                                                Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text("Dialogue")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Segmented Switcher: Neural Profiles | Device Voices
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DirectoryViewMode.entries.forEach { tab ->
                        val selected = mode == tab
                        val bg by animateColorAsState(
                            targetValue = if (selected) CyanAccent.copy(alpha = 0.16f) else Color.Transparent,
                            label = "dirModeBg",
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bg)
                                .clickable { mode = tab }
                                .testTag("voices_mode_${tab.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (tab == DirectoryViewMode.PROFILES) Icons.Rounded.AutoAwesome else Icons.Rounded.Devices,
                                contentDescription = null,
                                tint = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) CyanAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = {
                        Text(
                            if (mode == DirectoryViewMode.PROFILES) {
                                "Search voice name, accent, tone, or use case…"
                            } else {
                                "Filter by name, language, or locale…"
                            },
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("voices_search_clear"),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("voices_search_input"),
                )
            }

            if (mode == DirectoryViewMode.PROFILES) {
                // Quick Favorites, Gender & Custom Sample Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item {
                                FilterChip(
                                    selected = favoritesOnly,
                                    onClick = { favoritesOnly = !favoritesOnly },
                                    label = { Text("Favorites (${favoriteProfileIds.size})") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CoralError.copy(alpha = 0.18f),
                                        selectedLabelColor = CoralError,
                                        selectedLeadingIconColor = CoralError,
                                    ),
                                    modifier = Modifier.testTag("voices_favorites_chip"),
                                )
                            }
                            items(listOf("All", "Female", "Male"), key = { "g_$it" }) { g ->
                                val selected = genderFilter == g
                                FilterChip(
                                    selected = selected,
                                    onClick = { genderFilter = g },
                                    label = { Text(if (g == "All") "All Genders" else g) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CyanAccent.copy(alpha = 0.18f),
                                        selectedLabelColor = CyanAccent,
                                    ),
                                    modifier = Modifier.testTag("gender_filter_${g.lowercase()}"),
                                )
                            }
                            item {
                                FilterChip(
                                    selected = showCustomSample || customSampleText.isNotBlank(),
                                    onClick = { showCustomSample = !showCustomSample },
                                    label = { Text("Custom Sample") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.EditNote,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MintAccent.copy(alpha = 0.16f),
                                        selectedLabelColor = MintAccent,
                                        selectedLeadingIconColor = MintAccent,
                                    ),
                                    modifier = Modifier.testTag("voices_custom_sample_chip"),
                                )
                            }
                            if (onOpenVoiceLab != null) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = onOpenVoiceLab,
                                        label = { Text("Voice Lab") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Fingerprint,
                                                contentDescription = null,
                                                tint = AmberWarning,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            containerColor = AmberWarning.copy(alpha = 0.14f),
                                            labelColor = AmberWarning,
                                        ),
                                        border = FilterChipDefaults.filterChipBorder(
                                            enabled = true,
                                            selected = false,
                                            borderColor = AmberWarning.copy(alpha = 0.45f),
                                        ),
                                        modifier = Modifier.testTag("voices_open_voice_lab_chip"),
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showCustomSample) {
                            OutlinedTextField(
                                value = customSampleText,
                                onValueChange = { customSampleText = it },
                                label = { Text("Custom preview text (English, বাংলা, etc.)") },
                                placeholder = { Text("Type any sentence to audition across every voice…") },
                                trailingIcon = {
                                    if (customSampleText.isNotBlank()) {
                                        IconButton(onClick = { customSampleText = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear custom text")
                                        }
                                    }
                                },
                                maxLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = MintAccent,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("voices_custom_sample_input"),
                            )
                        }
                    }
                }

                // Emotional Tone filter chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "EMOTIONAL TONE",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(EmotionalTone.entries, key = { it.name }) { tone ->
                                val selected = selectedTone == tone
                                val color = toneColor(tone)
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedTone = tone },
                                    label = { Text(tone.label, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = color.copy(alpha = 0.18f),
                                        selectedLabelColor = color,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        selectedBorderColor = color.copy(alpha = 0.55f),
                                    ),
                                    modifier = Modifier.testTag("tone_filter_${tone.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }

                // Accent tag filter chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ACCENT & REGION",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(AccentTag.entries, key = { it.name }) { accent ->
                                val selected = selectedAccent == accent
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedAccent = accent },
                                    label = {
                                        Text(
                                            if (accent == AccentTag.ALL) accent.label
                                            else "${accent.flagCode} · ${accent.label}",
                                            maxLines = 1,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VioletAccent.copy(alpha = 0.2f),
                                        selectedLabelColor = VioletAccent,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        selectedBorderColor = VioletAccent.copy(alpha = 0.55f),
                                    ),
                                    modifier = Modifier.testTag("accent_filter_${accent.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }

                // Active stop bar when a preview sample is playing
                item {
                    AnimatedVisibility(visible = activeAuditionKey != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MintAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MintAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = MintAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Sample preview playing",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MintAccent,
                                    )
                                }
                                FilledTonalButton(
                                    onClick = onStopAudition,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = CoralError.copy(alpha = 0.2f),
                                        contentColor = CoralError,
                                    ),
                                    modifier = Modifier.testTag("voices_stop_preview_banner"),
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Stop")
                                }
                            }
                        }
                    }
                }

                // Side-by-side A/B Compare Panel
                if (comparedProfiles.isNotEmpty()) {
                    item {
                        VoiceComparePanel(
                            profiles = comparedProfiles,
                            activeAuditionKey = activeAuditionKey,
                            onPreviewProfile = { onPreviewProfile(it, customSampleText) },
                            onStopAudition = onStopAudition,
                            onUseProfile = onUseProfileInStudio,
                            onRemove = { p -> comparedIds = comparedIds - p.id },
                            onClear = { comparedIds = emptyList() },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }

                // Featured Spotlight Carousel
                if (showFeaturedStrip && featuredProfiles.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = CyanAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Featured Voices",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(featuredProfiles, key = { "feat_${it.id}" }) { profile ->
                                    val isPlaying = activeAuditionKey == profile.id
                                    FeaturedVoiceSpotlightCard(
                                        profile = profile,
                                        isPlaying = isPlaying,
                                        isSelected = activeProfileId == profile.id,
                                        onPreviewToggle = {
                                            if (isPlaying) onStopAudition() else onPreviewProfile(profile, customSampleText)
                                        },
                                        onUseProfile = { onUseProfileInStudio(profile) },
                                    )
                                }
                            }
                        }
                    }
                }

                // Section header
                item {
                    val hasActiveFilters = selectedTone != EmotionalTone.ALL ||
                        selectedAccent != AccentTag.ALL ||
                        genderFilter != "All" ||
                        favoritesOnly ||
                        query.isNotBlank()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (!hasActiveFilters) {
                                "All Neural Profiles (${filteredProfiles.size})"
                            } else {
                                "Matching Profiles (${filteredProfiles.size})"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        if (hasActiveFilters) {
                            Text(
                                text = "Reset",
                                style = MaterialTheme.typography.labelLarge,
                                color = CyanAccent,
                                modifier = Modifier
                                    .clickable {
                                        selectedTone = EmotionalTone.ALL
                                        selectedAccent = AccentTag.ALL
                                        genderFilter = "All"
                                        favoritesOnly = false
                                        query = ""
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("voices_reset_filters"),
                            )
                        }
                    }
                }

                if (filteredProfiles.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStudioPlaceholder(
                                title = "No matching voice profiles",
                                subtitle = "Try clearing your search or choosing a different accent, gender, or emotional tone.",
                            )
                        }
                    }
                } else if (twoColumns) {
                    val rows = filteredProfiles.chunked(2)
                    items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowProfiles ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowProfiles.forEach { profile ->
                                val isPlaying = activeAuditionKey == profile.id
                                NeuralVoiceProfileCard(
                                    profile = profile,
                                    isPlaying = isPlaying,
                                    isSelected = activeProfileId == profile.id,
                                    isFavorite = profile.id in favoriteProfileIds,
                                    isCompared = profile.id in comparedIds,
                                    customPreviewText = customSampleText,
                                    onToggleFavorite = { onToggleFavorite(profile.id) },
                                    onToggleCompare = { toggleCompare(profile.id) },
                                    onPreviewToggle = {
                                        if (isPlaying) onStopAudition() else onPreviewProfile(profile, customSampleText)
                                    },
                                    onUseProfile = { onUseProfileInStudio(profile) },
                                    onSendToDialogue = onSendProfileToDialogue?.let { cb -> { cb(profile) } },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (rowProfiles.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(filteredProfiles, key = { it.id }) { profile ->
                        val isPlaying = activeAuditionKey == profile.id
                        NeuralVoiceProfileCard(
                            profile = profile,
                            isPlaying = isPlaying,
                            isSelected = activeProfileId == profile.id,
                            isFavorite = profile.id in favoriteProfileIds,
                            isCompared = profile.id in comparedIds,
                            customPreviewText = customSampleText,
                            onToggleFavorite = { onToggleFavorite(profile.id) },
                            onToggleCompare = { toggleCompare(profile.id) },
                            onPreviewToggle = {
                                if (isPlaying) onStopAudition() else onPreviewProfile(profile, customSampleText)
                            },
                            onUseProfile = { onUseProfileInStudio(profile) },
                            onSendToDialogue = onSendProfileToDialogue?.let { cb -> { cb(profile) } },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                }
            } else {
                // Device Voices tab (raw installed Android TTS voices)
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            FilterChip(
                                selected = offlineOnly,
                                onClick = { offlineOnly = !offlineOnly },
                                label = { Text("Offline Only") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintAccent.copy(alpha = 0.16f),
                                    selectedLabelColor = MintAccent,
                                    selectedLeadingIconColor = MintAccent,
                                ),
                                modifier = Modifier.testTag("voices_offline_chip"),
                            )
                        }
                        items(localeOptions, key = { it }) { loc ->
                            FilterChip(
                                selected = localeFilter == loc,
                                onClick = { localeFilter = loc },
                                label = { Text(loc) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyanAccent.copy(alpha = 0.16f),
                                    selectedLabelColor = CyanAccent,
                                ),
                            )
                        }
                    }
                }

                if (filteredDeviceVoices.isEmpty()) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStudioPlaceholder(
                                title = "No device voices match",
                                subtitle = "Try clearing the search query or turning off Offline Only.",
                            )
                        }
                    }
                } else {
                    items(filteredDeviceVoices, key = { it.id }) { voice ->
                        val isSelected = voice.id == selectedVoiceId
                        val isPlaying = activeAuditionKey == voice.id
                        StudioCard(
                            highlighted = isSelected || isPlaying,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = voice.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = "Active voice",
                                                tint = CyanAccent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        VoiceBadgePill(voice.localeTag, CyanAccent)
                                        VoiceBadgePill(
                                            if (voice.requiresNetwork) "Network" else "Offline",
                                            if (voice.requiresNetwork) VioletAccent else MintAccent,
                                        )
                                        if (voice.quality >= 400) {
                                            VoiceBadgePill("HD", MintAccent)
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { if (isPlaying) onStopAudition() else onAuditionVoice(voice) },
                                    modifier = Modifier.testTag("voice_audition_${voice.localeTag}"),
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "Stop audition" else "Audition ${voice.displayName}",
                                        tint = if (isPlaying) CoralError else MintAccent,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (voice.requiresNetwork) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = voice.languageLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (onSendDeviceVoiceToDialogue != null) {
                                        IconButton(
                                            onClick = { onSendDeviceVoiceToDialogue(voice) },
                                            modifier = Modifier.testTag("dialogue_voice_${voice.localeTag}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Forum,
                                                contentDescription = "Cast ${voice.displayName} in Dialogue Lab",
                                                tint = VioletAccent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    FilledTonalButton(
                                        onClick = { onUseInStudio(voice) },
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = CyanAccent.copy(alpha = 0.16f),
                                            contentColor = CyanAccent,
                                        ),
                                        modifier = Modifier.testTag("use_voice_${voice.localeTag}"),
                                    ) {
                                        Text("Use in Studio")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCharBuilder) {
        CustomCharacterBuilderDialog(
            onSave = { ch ->
                onSaveCustomCharacter(ch)
                showCharBuilder = false
            },
            onDismiss = { showCharBuilder = false },
        )
    }
}
