package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.AppCategory
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.windows.AlertDialog

/**
 * 删除自定义分类二次确认对话框。
 */
@Composable
fun DeleteCategoryConfirmDialog(
    category: AppCategory?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (category == null) return

    AppPopupTheme {
        AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.dialog_delete_category_title)) },
            content = {
                Text(
                    text = stringResource(R.string.dialog_delete_category_body, category.name),
                    style = PicoTheme.typography.bodyMediumMultiline,
                )
            },
            buttons = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onDismiss,
                        size = ButtonDefaults.Regular,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Button(
                        onClick = onConfirm,
                        size = ButtonDefaults.Regular,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PicoTheme.colorScheme.error,
                            contentColor = PicoTheme.colorScheme.labelPrimaryLight,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_delete))
                    }
                }
            },
            )
    }
}
