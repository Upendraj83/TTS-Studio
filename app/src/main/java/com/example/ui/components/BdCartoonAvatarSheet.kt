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
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.engine.BdCartoonPresets
import com.example.engine.BdCartoonStore
import com.example.engine.BdEmotion
import com.example.engine.BdHairStyle
import com.example.engine.BdOutfit
import com.example.engine.BdSceneBackdrop
import com.example.engine.BdSkinTone
import com.example.engine.BdTimeLighting
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MintAccent
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BdCartoonAvatarSheet(
    hasMasterAudio: Boolean,
    onPlayMasterAudio: () -> Unit,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var config by remember { mutableStateOf(BdCartoonStore.load(context)) }
    var isTalking by remember { mutableStateOf(true) }
    var animPhase by remember { mutableFloatStateOf(0f) }
    var isBlinking by remember { mutableStateOf(false) }
    var mouthOpen by remember { mutableFloatStateOf(0.25f) }

    LaunchedEffect(isTalking) {
        var tick = 0
        while (true) {
            delay(45L)
            tick++
            animPhase += 0.08f
            isBlinking = (tick % 56) in 0..2
            mouthOpen = if (isTalking) {
                (abs(sin(tick * 0.42f)) * 0.65f + abs(sin(tick * 0.19f)) * 0.35f).coerceIn(0f, 1f)
            } else {
                0f
            }
        }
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = CyanAccent.copy(alpha = 0.16f)) {
                    Icon(Icons.Rounded.Face, contentDescription = "BD Cartoon Avatar Studio", tint = CyanAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column {
                    Text("Bangladeshi 2D Cartoon & Scene Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Talking lip-sync avatar, traditional outfits & BD backdrops", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            BdCartoonCanvas(config = config, mouthOpen = mouthOpen, isBlinking = isBlinking, animPhase = animPhase)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { isTalking = !isTalking },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("toggle_cartoon_talk"),
                ) {
                    Icon(if (isTalking) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Toggle Lip-Sync", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isTalking) "Pause Talk" else "Test Talk")
                }
                Button(
                    onClick = {
                        if (hasMasterAudio) {
                            isTalking = true
                            onPlayMasterAudio()
                        } else {
                            onNotify("Render audio first to sync with voice")
                        }
                    },
                    enabled = hasMasterAudio,
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("play_cartoon_sync"),
                ) {
                    Text("Play w/ Audio")
                }
            }

            OutlinedTextField(
                value = config.name,
                onValueChange = { config = config.copy(name = it) },
                label = { Text("Character Name (বাংলা / English)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("cartoon_name_input"),
            )

            Text("Bangladeshi Character Presets", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BdCartoonPresets.all.forEach { p ->
                    FilterChip(
                        selected = config.name == p.name,
                        onClick = { config = p },
                        label = { Text(p.name) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }

            Text("Outfit (পোশাক)", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BdOutfit.entries.forEach { o ->
                    FilterChip(selected = config.outfit == o, onClick = { config = config.copy(outfit = o) }, label = { Text(o.bnLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }

            Text("Skin Tone & Hair", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BdSkinTone.entries.forEach { s ->
                    FilterChip(selected = config.skinTone == s, onClick = { config = config.copy(skinTone = s) }, label = { Text(s.label) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BdHairStyle.entries.forEach { h ->
                    FilterChip(selected = config.hairStyle == h, onClick = { config = config.copy(hairStyle = h) }, label = { Text(h.label) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }

            Text("Accessories & Emotion", style = MaterialTheme.typography.labelLarge)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = config.hasGlasses, onClick = { config = config.copy(hasGlasses = !config.hasGlasses) }, label = { Text("চশমা") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = config.hasTeep, onClick = { config = config.copy(hasTeep = !config.hasTeep) }, label = { Text("টিপ") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = config.hasBeard, onClick = { config = config.copy(hasBeard = !config.hasBeard) }, label = { Text("দাড়ি") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = config.hasMustache, onClick = { config = config.copy(hasMustache = !config.hasMustache) }, label = { Text("গোঁফ") }, modifier = Modifier.heightIn(min = 48.dp))
                FilterChip(selected = config.hasGamcha, onClick = { config = config.copy(hasGamcha = !config.hasGamcha) }, label = { Text("গামছা") }, modifier = Modifier.heightIn(min = 48.dp))
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BdEmotion.entries.forEach { e ->
                    FilterChip(selected = config.emotion == e, onClick = { config = config.copy(emotion = e) }, label = { Text(e.bnLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }

            Text("Scene Backdrop & Mood (দৃশ্য ও আবহ)", style = MaterialTheme.typography.labelLarge, color = MintAccent)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BdSceneBackdrop.entries.forEach { b ->
                    FilterChip(selected = config.backdrop == b, onClick = { config = config.copy(backdrop = b) }, label = { Text(b.bnLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BdTimeLighting.entries.forEach { l ->
                    FilterChip(selected = config.lighting == l, onClick = { config = config.copy(lighting = l) }, label = { Text(l.bnLabel) }, modifier = Modifier.heightIn(min = 48.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        BdCartoonStore.save(context, config)
                        onNotify("Saved cartoon profile: ${config.name}")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("save_cartoon_profile"),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = "Save profile", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save Look")
                }
                Button(
                    onClick = {
                        BdCartoonStore.save(context, config)
                        val file = exportBdScenePosterPng(context, config)
                        onNotify("Exported scene poster PNG")
                        ShareUtils.shareBinaryFile(context, file, "BD Cartoon Scene", "image/png", "Share Cartoon Scene")
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("export_cartoon_png"),
                ) {
                    Text("Export PNG")
                }
            }
        }
    }
}
