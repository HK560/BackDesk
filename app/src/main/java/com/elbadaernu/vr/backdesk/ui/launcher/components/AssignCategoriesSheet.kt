package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.CategoryMutationError
import com.elbadaernu.vr.backdesk.domain.model.LauncherCategorySummary
import com.elbadaernu.vr.backdesk.ui.launcher.AssignCategoriesDraft
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Checkbox
import com.pico.spatial.ui.design.ListItem
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.TextField
import com.pico.spatial.ui.design.windows.Sheet

/**
 * 为单个应用分配多个自定义分类（支持标签式多选及弹窗内快速新建分类）。
 */
@Composable
fun AssignCategoriesSheet(
    draft: AssignCategoriesDraft?,
    categories: List<LauncherCategorySummary>,
    onToggleCategory: (String) -> Unit,
    onQuickInputChange: (String) -> Unit,
    onQuickAddCategory: () -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (draft == null) return

    Sheet(
        modifier = Modifier.width(480.dp),
        contentSpace = 20.dp,
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.sheet_categories_title))
                Text(
                    text = draft.displayLabel,
                    style = PicoTheme.typography.bodyMedium,
                    color = PicoTheme.colorScheme.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        bottom = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                Button(onClick = onDismiss, size = ButtonDefaults.Regular) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = onSave,
                    size = ButtonDefaults.Regular,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PicoTheme.colorScheme.interaction,
                        contentColor = PicoTheme.colorScheme.labelPrimaryLight,
                    ),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextField(
                    value = draft.quickCategoryInput,
                    onValueChange = onQuickInputChange,
                    modifier = Modifier.weight(1f),
                    isError = draft.quickCategoryError != null,
                    placeholder = { Text(stringResource(R.string.placeholder_quick_category)) },
                    supportingText = draft.quickCategoryError?.let { error ->
                        { Text(stringResource(resolveCategoryErrorRes(error))) }
                    },
                )
                Button(
                    onClick = onQuickAddCategory,
                    size = ButtonDefaults.Regular,
                ) {
                    Text(stringResource(R.string.action_add))
                }
            }

            if (categories.isEmpty()) {
                Text(
                    text = stringResource(R.string.msg_no_categories),
                    style = PicoTheme.typography.bodyMedium,
                    color = PicoTheme.colorScheme.labelSecondary,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = categories,
                        key = { it.category.id },
                    ) { summary ->
                        val checked = summary.category.id in draft.selectedCategoryIds
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = summary.category.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            trailingContent = {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onToggleCategory(summary.category.id) },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

fun resolveCategoryErrorRes(error: CategoryMutationError): Int = when (error) {
    CategoryMutationError.EMPTY_NAME -> R.string.err_category_empty
    CategoryMutationError.DUPLICATE_NAME -> R.string.err_category_duplicate
    CategoryMutationError.NOT_FOUND -> R.string.err_category_not_found
}
