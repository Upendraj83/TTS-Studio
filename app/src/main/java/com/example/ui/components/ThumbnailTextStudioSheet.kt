package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ShareUtils
import com.example.engine.ThumbnailAccent
import com.example.engine.ThumbnailAspect
import com.example.engine.ThumbnailTextRenderer
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.VioletAccent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThumbnailTextStudioSheet(
    initialBackground: Bitmap?,
    initialHeadline: String,
    initialWatermark: String,
    onNotify: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var bgBitmap by remember { mutableStateOf(initialBackground) }
    var headline by remember { mutableStateOf(initialHeadline.ifBlank { "রাত ৩টার রহস্য" }) }
    var subtitle by remember { mutableStateOf("সত্য ঘটনা অবলম্বনে") }
    var episodeBadge by remember { mutableStateOf("পর্ব ০১") }
    var watermark by remember { mutableStateOf(initialWatermark) }
    var aspect by remember { mutableStateOf(ThumbnailAspect.LANDSCAPE) }
    var accent by remember { mutableStateOf(ThumbnailAccent.CYAN) }
    var isExporting by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                                decoder.isMutableRequired = false
                            }
                        } else {
                            @Suppress("DEPRECATION")
                            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                        }
                    }.getOrNull()
                }
                if (loaded != null) bgBitmap = loaded
            }
        }
    }

    val previewBitmap = remember(bgBitmap, headline, subtitle, episodeBadge, watermark, aspect, accent) {
        ThumbnailTextRenderer.render(
            background = bgBitmap,
            headline = headline,
            subtitle = subtitle,
            episodeBadge = episodeBadge,
            watermark = watermark,
            aspect = aspect,
            accent = accent,
        )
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VioletAccent.copy(alpha = 0.2f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Brush,
                        contentDescription = "Thumbnail Text Studio",
                        tint = VioletAccent,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "Episode Cover & Thumbnail Studio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Add bold EN / বাংলা typography & export PNG",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Image(
                bitmap = previewBitmap.asImageBitmap(),
                contentDescription = "Thumbnail preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(
                        when (aspect) {
                            ThumbnailAspect.LANDSCAPE -> 16f / 9f
                            ThumbnailAspect.PORTRAIT -> 9f / 12f
                            ThumbnailAspect.SQUARE -> 1f
                        },
                    )
                    .clip(RoundedCornerShape(12.dp)),
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThumbnailAspect.entries.forEach { a ->
                    FilterChip(
                        selected = aspect == a,
                        onClick = { aspect = a },
                        label = { Text(a.label) },
                    )
                }
                ThumbnailAccent.entries.forEach { c ->
                    FilterChip(
                        selected = accent == c,
                        onClick = { accent = c },
                        label = { Text(c.label) },
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("thumb_pick_photo_button"),
            ) {
                Icon(Icons.Rounded.Image, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (bgBitmap != null) "Change Background Photo" else "Pick Background Photo")
            }

            OutlinedTextField(
                value = headline,
                onValueChange = { headline = it.take(80) },
                label = { Text("Headline (EN / বাংলা)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth().testTag("thumb_headline_input"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = episodeBadge,
                    onValueChange = { episodeBadge = it.take(24) },
                    label = { Text("Badge") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = watermark,
                    onValueChange = { watermark = it.take(28) },
                    label = { Text("Watermark") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it.take(80) },
                label = { Text("Subtitle (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    if (isExporting) return@Button
                    isExporting = true
                    scope.launch {
                        try {
                            val outFile = withContext(Dispatchers.IO) {
                                val dir = File(context.filesDir, "exports").apply { mkdirs() }
                                val f = File(dir, "thumbnail_${System.currentTimeMillis()}.png")
                                ThumbnailTextRenderer.savePng(previewBitmap, f)
                            }
                            isExporting = false
                            ShareUtils.shareBinaryFile(
                                context = context,
                                file = outFile,
                                title = headline.ifBlank { "Episode Cover" },
                                mimeType = "image/png",
                                chooserLabel = "Share Thumbnail PNG",
                            )
                            onNotify("Exported high-res Thumbnail PNG")
                        } catch (e: Exception) {
                            isExporting = false
                            onNotify("Thumbnail export failed: ${e.localizedMessage}")
                        }
                    }
                },
                enabled = !isExporting,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("thumb_export_png_button"),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isExporting) "Saving PNG…" else "Export & Share PNG", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
