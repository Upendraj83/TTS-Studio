package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MintAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeleprompterSheet(
    scriptText: String,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var isScrolling by remember { mutableStateOf(false) }
    var countdown by remember { mutableIntStateOf(0) }
    var scrollSpeed by remember { mutableFloatStateOf(42f) }
    var fontSizeSp by remember { mutableFloatStateOf(24f) }
    var mirrorMode by remember { mutableStateOf(false) }

    val highlightedText = remember(scriptText) {
        val raw = scriptText.ifBlank { "Paste or write your script first to practice live delivery on the teleprompter." }
        buildAnnotatedString {
            val tagRegex = Regex("\\[[^\\]]*]")
            var last = 0
            for (m in tagRegex.findAll(raw)) {
                append(raw.substring(last, m.range.first))
                pushStyle(SpanStyle(color = MintAccent, fontWeight = FontWeight.Bold))
                append(m.value)
                pop()
                last = m.range.last + 1
            }
            if (last < raw.length) append(raw.substring(last))
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(900L)
            countdown--
            if (countdown == 0) isScrolling = true
        }
    }

    LaunchedEffect(isScrolling, scrollSpeed) {
        var frac = 0f
        while (isScrolling) {
            delay(32L)
            frac += scrollSpeed * 0.032f
            val step = frac.toInt()
            if (step > 0) {
                frac -= step
                val max = scrollState.maxValue
                val next = (scrollState.value + step).coerceAtMost(max)
                scrollState.scrollTo(next)
                if (max > 0 && next >= max) {
                    isScrolling = false
                }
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
                    Icon(Icons.Rounded.Subtitles, contentDescription = "Teleprompter", tint = CyanAccent, modifier = Modifier.padding(10.dp).size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Smart Bangla Teleprompter", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Auto-scroll live reader with 3-2-1 countdown & mirror mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilterChip(
                    selected = mirrorMode,
                    onClick = { mirrorMode = !mirrorMode },
                    label = { Text("Mirror") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("teleprompter_mirror_chip"),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF05070C))
                    .padding(horizontal = 16.dp, vertical = 18.dp),
            ) {
                Text(
                    text = highlightedText,
                    color = Color.White,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.48f).sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(scrollState)
                        .graphicsLayer { scaleX = if (mirrorMode) -1f else 1f }
                        .padding(vertical = 36.dp),
                )
                // Eye-line reading guide bar
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(CyanAccent.copy(alpha = 0.45f)),
                )
                if (countdown > 0) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = CyanAccent,
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Text(
                            text = "$countdown",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF04101A),
                            modifier = Modifier.padding(horizontal = 26.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Scroll Speed", style = MaterialTheme.typography.labelLarge)
                    Text("${scrollSpeed.toInt()} px/s", fontFamily = JetBrainsMono, color = CyanAccent, style = MaterialTheme.typography.labelMedium)
                }
                Slider(value = scrollSpeed, onValueChange = { scrollSpeed = it }, valueRange = 18f..130f)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Text Size", style = MaterialTheme.typography.labelLarge)
                    Text("${fontSizeSp.toInt()} sp", fontFamily = JetBrainsMono, color = MintAccent, style = MaterialTheme.typography.labelMedium)
                }
                Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 18f..38f)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        isScrolling = false
                        countdown = 0
                        scope.launch { scrollState.scrollTo(0) }
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("teleprompter_reset_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset")
                }
                Button(
                    onClick = {
                        if (isScrolling || countdown > 0) {
                            isScrolling = false
                            countdown = 0
                        } else {
                            countdown = 3
                        }
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("teleprompter_play_button"),
                ) {
                    Icon(if (isScrolling || countdown > 0) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = "Start/Pause", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isScrolling) "Pause Scroll" else if (countdown > 0) "Cancel ($countdown)" else "Start (3-2-1)")
                }
            }
        }
    }
}
