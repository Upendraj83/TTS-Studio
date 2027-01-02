package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.engine.PublishingKitResult
import java.io.File
import java.io.FileOutputStream

data class PublishingKitUiState(
    val isVisible: Boolean = false,
    val sourceTitle: String = "",
    val sourceScript: String = "",
    val isGeneratingMetadata: Boolean = false,
    val isGeneratingThumbnail: Boolean = false,
    val preferBengali: Boolean = true,
    val isLandscapeThumb: Boolean = true,
    val result: PublishingKitResult? = null,
    val thumbnailBitmap: Bitmap? = null,
    val thumbnailFilePath: String? = null,
    val errorMessage: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublishingKitSheet(
    state: PublishingKitUiState,
    onDismiss: () -> Unit,
    onToggleLanguage: (Boolean) -> Unit,
    onToggleAspect: (Boolean) -> Unit,
    onGenerateMetadata: () -> Unit,
    onGenerateThumbnail: () -> Unit,
    onNotify: (String) -> Unit,
) {
    if (!state.isVisible) return

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var copiedLabel by remember { mutableStateOf<String?>(null) }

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
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp).size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "YouTube & Reels Publishing Kit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = state.sourceTitle.ifBlank { "Episode Package" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.preferBengali,
                    onClick = { onToggleLanguage(true) },
                    label = { Text("বাংলা") },
                    modifier = Modifier.testTag("pubkit_lang_bn"),
                )
                FilterChip(
                    selected = !state.preferBengali,
                    onClick = { onToggleLanguage(false) },
                    label = { Text("English") },
                    modifier = Modifier.testTag("pubkit_lang_en"),
                )
                Spacer(modifier = Modifier.weight(1f))
                FilterChip(
                    selected = state.isLandscapeThumb,
                    onClick = { onToggleAspect(true) },
                    label = { Text("16:9") },
                    modifier = Modifier.testTag("pubkit_aspect_16_9"),
                )
                FilterChip(
                    selected = !state.isLandscapeThumb,
                    onClick = { onToggleAspect(false) },
                    label = { Text("9:16") },
                    modifier = Modifier.testTag("pubkit_aspect_9_16"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onGenerateMetadata,
                    enabled = !state.isGeneratingMetadata,
                    modifier = Modifier.weight(1f).testTag("pubkit_generate_meta_btn"),
                ) {
                    if (state.isGeneratingMetadata) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Writing...")
                    } else {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Titles & Tags")
                    }
                }
                OutlinedButton(
                    onClick = onGenerateThumbnail,
                    enabled = !state.isGeneratingThumbnail,
                    modifier = Modifier.weight(1f).testTag("pubkit_generate_thumb_btn"),
                ) {
                    if (state.isGeneratingThumbnail) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Drawing...")
                    } else {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Thumbnail Art")
                    }
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            state.thumbnailBitmap?.let { bmp ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "AI Thumbnail Preview",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Generated episode thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth(if (state.isLandscapeThumb) 1f else 0.56f)
                                    .aspectRatio(if (state.isLandscapeThumb) 16f / 9f else 9f / 16f)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val savedPath = state.thumbnailFilePath ?: runCatching {
                                    val dir = File(context.cacheDir, "shared_media").apply { mkdirs() }
                                    val f = File(dir, "thumb_${System.currentTimeMillis()}.png")
                                    FileOutputStream(f).use { out ->
                                        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                                    }
                                    f.absolutePath
                                }.getOrNull()
                                if (savedPath != null) {
                                    val file = File(savedPath)
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "image/png"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share Thumbnail"))
                                } else {
                                    onNotify("Could not export thumbnail image.")
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("pubkit_share_thumb_btn"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Thumbnail PNG")
                        }
                    }
                }
            }

            state.result?.let { kit ->
                HorizontalDivider()
                Text(
                    text = "Title Ideas (tap to copy)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                kit.titles.forEachIndexed { idx, t ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                clipboard.setText(AnnotatedString(t))
                                copiedLabel = "Copied title #${idx + 1}"
                                onNotify("Copied title #${idx + 1}")
                            }
                            .testTag("pubkit_title_$idx"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = t,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy title",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 8.dp).size(18.dp),
                            )
                        }
                    }
                }

                if (kit.hookLine.isNotBlank()) {
                    Text(
                        text = "3-Second Hook",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = kit.hookLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                if (kit.description.isNotBlank()) {
                    Text(
                        text = "Description",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = kit.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (kit.hashtags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        kit.hashtags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                val fullCopyText = buildString {
                    appendLine(kit.titles.firstOrNull().orEmpty())
                    if (kit.hookLine.isNotBlank()) appendLine("\n${kit.hookLine}")
                    if (kit.description.isNotBlank()) appendLine("\n${kit.description}")
                    if (kit.hashtags.isNotEmpty()) appendLine("\n${kit.hashtags.joinToString(" ")}")
                }.trim()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(fullCopyText))
                            copiedLabel = "Copied full kit"
                            onNotify("Copied full publishing kit")
                        },
                        modifier = Modifier.weight(1f).testTag("pubkit_copy_all_btn"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Copy All")
                    }
                    Button(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, fullCopyText)
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Publishing Kit"))
                        },
                        modifier = Modifier.weight(1f).testTag("pubkit_share_text_btn"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share")
                    }
                }
                if (copiedLabel != null) {
                    Text(
                        text = "$copiedLabel • Model: ${kit.modelId}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
