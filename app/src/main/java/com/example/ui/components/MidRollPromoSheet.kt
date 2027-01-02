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
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import com.example.ui.theme.MintAccent

enum class PromoSlotPosition(val label: String) {
    START("Opening"),
    MIDDLE("Mid-Roll"),
    END("Outro"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MidRollPromoSheet(
    isDialogueMode: Boolean,
    initialPromoText: String? = null,
    onInsertPromo: (promoText: String, speaker: String, position: PromoSlotPosition, withChime: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val presets = remember {
        listOf(
            "Subscribe CTA" to "এক মিনিট থামুন! গল্পটি ভালো লাগলে এখনই Subscribe ও Like দিন, আর আপনার শহরের নাম কমেন্টে লিখুন!",
            "Next Ep Teaser" to "পরের পর্বে অপেক্ষা করছে আরও বড় একটি চমক—বেল আইকন অন করে রাখুন যেন মিস না হয়!",
            "Sponsor Read" to "এই পর্বের সহযোগিতায় রয়েছে আমাদের নিজস্ব অডিও বুক স্টোর—বিস্তারিত লিংক ডেসক্রিপশনে দেওয়া আছে।",
            "EN Subscribe" to "Quick break! If you are enjoying this story, hit Subscribe and tell us what twist you expect next.",
        )
    }
    var promoText by remember(initialPromoText) {
        mutableStateOf(initialPromoText?.takeIf { it.isNotBlank() } ?: presets.first().second)
    }
    var speakerTag by remember { mutableStateOf("Host") }
    var position by remember { mutableStateOf(PromoSlotPosition.MIDDLE) }
    var withChime by remember { mutableStateOf(true) }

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MintAccent.copy(alpha = 0.18f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = "Mid-Roll Promo Injector",
                        tint = MintAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Mid-Roll Promo / Ad-Read Injector",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Drop a Subscribe CTA or sponsor slot right into your script",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presets.forEach { (label, body) ->
                    FilterChip(
                        selected = promoText == body,
                        onClick = { promoText = body },
                        label = { Text(label) },
                    )
                }
            }

            OutlinedTextField(
                value = promoText,
                onValueChange = { promoText = it },
                label = { Text("Promo / Ad-Read Copy") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth().testTag("midroll_promo_input"),
            )

            if (isDialogueMode) {
                OutlinedTextField(
                    value = speakerTag,
                    onValueChange = { speakerTag = it.take(24) },
                    label = { Text("Speaker Tag") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("midroll_speaker_input"),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PromoSlotPosition.entries.forEach { pos ->
                    FilterChip(
                        selected = position == pos,
                        onClick = { position = pos },
                        label = { Text(pos.label) },
                    )
                }
                FilterChip(
                    selected = withChime,
                    onClick = { withChime = !withChime },
                    label = { Text(if (withChime) "Chime SFX: ON" else "Chime SFX: OFF") },
                )
            }

            Button(
                onClick = {
                    if (promoText.isNotBlank()) {
                        onInsertPromo(promoText.trim(), speakerTag.trim().ifBlank { "Host" }, position, withChime)
                        onDismiss()
                    }
                },
                enabled = promoText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("midroll_insert_button"),
            ) {
                Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Insert ${position.label} Block", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
