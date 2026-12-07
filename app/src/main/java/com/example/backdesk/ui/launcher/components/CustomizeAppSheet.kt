package com.example.backdesk.ui.launcher.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backdesk.R
import com.example.backdesk.core.model.IconSource
import com.example.backdesk.core.model.PresetIconDefinition
import com.example.backdesk.ui.launcher.CustomizeAppDraft
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.HorizontalDivider
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.windows.Sheet
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 自定义应用名称与图标编辑弹窗（草稿态，点击 Save 后统一持久化与落盘）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeAppSheet(
    draft: CustomizeAppDraft?,
    presets: List<PresetIconDefinition>,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    onNameChange: (String) -> Unit,
    onResetName: () -> Unit,
    onPickImage: () -> Unit,
    onSelectPreset: (String) -> Unit,
    onResetIcon: () -> Unit,
    onResetAll: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (draft == null) return

    val context = LocalContext.current
    val pendingPreviewBitmap by produceState<Bitmap?>(initialValue = null, draft.pendingImageUriString) {
        value = draft.pendingImageUriString?.let { uriStr ->
            withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(Uri.parse(uriStr))?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }.getOrNull()
            }
        }
    }

    val previewTitle = draft.customNameInput.trim().ifEmpty { draft.defaultLabel }

    Sheet(
        modifier = Modifier.width(560.dp),
        contentSpace = 20.dp,
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sheet_customize_title)) },
        bottom = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onResetAll,
                    enabled = !draft.isSaving,
                    size = ButtonDefaults.Small,
                ) {
                    Text(stringResource(R.string.action_reset_all))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onDismiss,
                        enabled = !draft.isSaving,
                        size = ButtonDefaults.Regular,
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = onSave,
                        enabled = !draft.isSaving,
                        size = ButtonDefaults.Regular,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PicoTheme.colorScheme.interaction,
                            contentColor = PicoTheme.colorScheme.labelPrimaryLight,
                        ),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // 实时预览区
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val pendingBmp = pendingPreviewBitmap
                if (pendingBmp != null && !pendingBmp.isRecycled) {
                    Image(
                        bitmap = pendingBmp.asImageBitmap(),
                        contentDescription = previewTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(18.dp)),
                    )
                } else {
                    AppIconView(
                        packageName = draft.packageName,
                        displayLabel = previewTitle,
                        iconSource = draft.selectedIconSource,
                        isLaunchable = true,
                        loadIconBitmap = loadIconBitmap,
                        size = 64.dp,
                        cornerRadius = 18.dp,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = previewTitle,
                        style = PicoTheme.typography.titleLarge,
                        color = PicoTheme.colorScheme.labelPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = draft.packageName,
                        style = PicoTheme.typography.bodySmall,
                        color = PicoTheme.colorScheme.labelSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider()

            // 显示名称修改区
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_display_name),
                        style = PicoTheme.typography.titleSmall,
                    )
                    if (draft.customNameInput.trim() != draft.defaultLabel) {
                        Button(onClick = onResetName, size = ButtonDefaults.Small) {
                            Text(stringResource(R.string.action_reset_name))
                        }
                    }
                }
                TextField(
                    value = draft.customNameInput,
                    onValueChange = onNameChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(draft.defaultLabel) },
                )
            }

            // 图标替换区（本地图片选择 + 内置预设符号）
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_icon_source),
                        style = PicoTheme.typography.titleSmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPickImage,
                            size = ButtonDefaults.Small,
                            leadingIcon = {
                                Icon(painterResource(R.drawable.ic_image), null, Modifier.size(16.dp))
                            },
                        ) {
                            Text(stringResource(R.string.action_choose_image))
                        }
                        if (draft.selectedIconSource != IconSource.SystemDefault ||
                            draft.pendingImageUriString != null
                        ) {
                            Button(onClick = onResetIcon, size = ButtonDefaults.Small) {
                                Text(stringResource(R.string.action_reset_icon))
                            }
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.label_builtin_presets),
                    style = PicoTheme.typography.labelMedium,
                    color = PicoTheme.colorScheme.labelSecondary,
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    presets.forEach { preset ->
                        val isSelected = draft.pendingImageUriString == null &&
                            draft.selectedIconSource == IconSource.Preset(preset.id)
                        val bg = if (isSelected) {
                            PicoTheme.colorScheme.interaction.copy(alpha = 0.22f)
                        } else {
                            Color.Transparent
                        }
                        Column(
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(bg)
                                .spatialHoverEffect()
                                .clickable { onSelectPreset(preset.id) }
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PresetIconGlyph(
                                presetId = preset.id,
                                size = 36.dp,
                                cornerRadius = 10.dp,
                            )
                            Text(
                                text = stringResource(presetLabelRes(preset.labelKey)),
                                style = PicoTheme.typography.bodyTiny,
                                color = if (isSelected) {
                                    PicoTheme.colorScheme.interaction
                                } else {
                                    PicoTheme.colorScheme.labelSecondary
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
