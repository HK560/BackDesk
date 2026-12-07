package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.ui.launcher.CategoryEditorDraft
import com.elbadaernu.vr.backdesk.ui.theme.AppPopupTheme
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.windows.AlertDialog

/**
 * 新建或重命名自定义分类弹窗，含本地化强类型重名/空白校验提示。
 */
@Composable
fun CategoryEditorDialog(
    draft: CategoryEditorDraft?,
    onNameChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (draft == null) return

    val isRename = draft.editingCategoryId != null
    val titleRes = if (isRename) {
        R.string.dialog_rename_category_title
    } else {
        R.string.dialog_create_category_title
    }

    AppPopupTheme {
        AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(titleRes)) },
            content = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_category_name),
                        style = PicoTheme.typography.labelMedium,
                        color = PicoTheme.colorScheme.labelSecondary,
                    )
                    TextField(
                        value = draft.nameInput,
                        onValueChange = onNameChange,
                        modifier = Modifier.fillMaxWidth(),
                        isError = draft.error != null,
                        placeholder = { Text(stringResource(R.string.placeholder_category_name)) },
                        supportingText = draft.error?.let { error ->
                            { Text(stringResource(resolveCategoryErrorRes(error))) }
                        },
                    )
                }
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
                        onClick = onSubmit,
                        size = ButtonDefaults.Regular,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PicoTheme.colorScheme.interaction,
                            contentColor = PicoTheme.colorScheme.labelPrimaryLight,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            },
            )
    }
}
