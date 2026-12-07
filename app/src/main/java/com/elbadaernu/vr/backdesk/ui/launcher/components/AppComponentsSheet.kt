package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.catalog.AppCatalogMerger
import com.elbadaernu.vr.backdesk.core.model.ComponentEntry
import com.elbadaernu.vr.backdesk.ui.launcher.AppComponentsDialogState
import com.elbadaernu.vr.backdesk.ui.launcher.ComponentsTab
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.CircularProgressIndicator
import com.pico.spatial.ui.design.ListItem
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.SearchField
import com.pico.spatial.ui.design.SegmentControl
import com.pico.spatial.ui.design.SegmentControlDefaults
import com.pico.spatial.ui.design.SegmentItem
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.containerCornerRadius
import com.pico.spatial.ui.design.itemContentPadding
import com.pico.spatial.ui.design.textStyle
import com.pico.spatial.ui.design.windows.Sheet

private enum class ComponentsBodyMode {
    LOADING,
    ACTIVITIES,
    SERVICES,
}

/**
 * 深层组件浏览器：按需探测并展示包内全部 Activity 与 Service，支持直接拉起与绑定默认入口。
 */
@Composable
fun AppComponentsSheet(
    state: AppComponentsDialogState?,
    onSelectTab: (ComponentsTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onLaunchActivity: (packageName: String, className: String) -> Unit,
    onSetDefaultActivity: (packageName: String, className: String?) -> Unit,
    onStartService: (packageName: String, className: String, simpleName: String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (state == null) return

    val activities = state.components?.activities.orEmpty()
    val services = state.components?.services.orEmpty()
    val normalizedQuery = state.searchQuery.trim()
    val filteredActivities = remember(activities, normalizedQuery) {
        activities.filterByQuery(normalizedQuery)
    }
    val filteredServices = remember(services, normalizedQuery) {
        services.filterByQuery(normalizedQuery)
    }
    val reducedMotion = rememberReducedMotion()

    Sheet(
        modifier = Modifier.width(620.dp),
        contentSpace = 16.dp,
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.sheet_components_title))
                Text(
                    text = "${state.displayLabel} · ${state.packageName}",
                    style = PicoTheme.typography.bodySmall,
                    color = PicoTheme.colorScheme.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        bottom = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(onClick = onDismiss, size = ButtonDefaults.Regular) {
                    Text(stringResource(R.string.action_close))
                }
            }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AnimatedVisibility(
                visible = state.customDefaultActivity != null,
                enter = fadeIn(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing)),
                exit = fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.StandardEasing)),
            ) {
                val defaultActivity = state.customDefaultActivity
                if (defaultActivity != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.label_custom_default_entry,
                                AppCatalogMerger.extractSimpleName(defaultActivity),
                            ),
                            style = PicoTheme.typography.labelMedium,
                            color = PicoTheme.colorScheme.interaction,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Button(
                            onClick = { onSetDefaultActivity(state.packageName, null) },
                            size = ButtonDefaults.Small,
                        ) {
                            Text(stringResource(R.string.action_reset_default_entry))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val segSize = SegmentControlDefaults.Small
                SegmentControl(
                    modifier = Modifier.height(segSize.height),
                    cornerRadius = segSize.containerCornerRadius(),
                ) {
                    SegmentItem(
                        selected = state.activeTab == ComponentsTab.ACTIVITIES,
                        onClick = { onSelectTab(ComponentsTab.ACTIVITIES) },
                        title = { Text("${stringResource(R.string.tab_activities)} (${activities.size})") },
                        contentPadding = segSize.itemContentPadding(),
                        textStyle = segSize.textStyle(),
                    )
                    SegmentItem(
                        selected = state.activeTab == ComponentsTab.SERVICES,
                        onClick = { onSelectTab(ComponentsTab.SERVICES) },
                        title = { Text("${stringResource(R.string.tab_services)} (${services.size})") },
                        contentPadding = segSize.itemContentPadding(),
                        textStyle = segSize.textStyle(),
                    )
                }

                SearchField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    onSearch = onSearchChange,
                    modifier = Modifier.weight(1f),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_components_placeholder),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }

            val bodyMode = when {
                state.isLoading -> ComponentsBodyMode.LOADING
                state.activeTab == ComponentsTab.ACTIVITIES -> ComponentsBodyMode.ACTIVITIES
                else -> ComponentsBodyMode.SERVICES
            }
            AnimatedContent(
                targetState = bodyMode,
                transitionSpec = {
                    val enterDuration = if (reducedMotion) BackDeskMotion.DURATION_SHORT_1 else BackDeskMotion.DURATION_SHORT_2
                    fadeIn(tween(enterDuration, easing = BackDeskMotion.DecelerateEasing)) togetherWith
                        fadeOut(tween(BackDeskMotion.DURATION_SHORT_1, easing = BackDeskMotion.AccelerateEasing))
                },
                label = "components_sheet_body",
            ) { mode ->
                when (mode) {
                    ComponentsBodyMode.LOADING -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    ComponentsBodyMode.ACTIVITIES -> {
                        if (filteredActivities.isEmpty()) {
                            Text(
                                text = stringResource(R.string.msg_no_activities),
                                style = PicoTheme.typography.bodyMedium,
                                color = PicoTheme.colorScheme.labelSecondary,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(
                                    items = filteredActivities,
                                    key = { it.className },
                                    contentType = { "component_activity" },
                                ) { entry ->
                                    val isDefault = state.customDefaultActivity == entry.className
                                    ComponentEntryRow(
                                        entry = entry,
                                        isService = false,
                                        isCustomDefault = isDefault,
                                        onPrimaryAction = {
                                            onLaunchActivity(state.packageName, entry.className)
                                        },
                                        onSecondaryAction = {
                                            onSetDefaultActivity(
                                                state.packageName,
                                                if (isDefault) null else entry.className,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                    ComponentsBodyMode.SERVICES -> {
                        if (filteredServices.isEmpty()) {
                            Text(
                                text = stringResource(R.string.msg_no_services),
                                style = PicoTheme.typography.bodyMedium,
                                color = PicoTheme.colorScheme.labelSecondary,
                                modifier = Modifier.padding(vertical = 24.dp),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(
                                    items = filteredServices,
                                    key = { it.className },
                                    contentType = { "component_service" },
                                ) { entry ->
                                    ComponentEntryRow(
                                        entry = entry,
                                        isService = true,
                                        isCustomDefault = false,
                                        onPrimaryAction = {
                                            onStartService(state.packageName, entry.className, entry.simpleName)
                                        },
                                        onSecondaryAction = null,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComponentEntryRow(
    entry: ComponentEntry,
    isService: Boolean,
    isCustomDefault: Boolean,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: (() -> Unit)?,
) {
    val statusText = buildComponentStatusLabel(entry, isCustomDefault)
    ListItem(
        headlineContent = {
            Text(
                text = entry.simpleName,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = entry.className,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = statusText,
                    style = PicoTheme.typography.bodyTiny,
                    color = if (entry.isDirectlyInvocable) {
                        PicoTheme.colorScheme.interaction
                    } else {
                        PicoTheme.colorScheme.labelTertiary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            if (entry.isDirectlyInvocable) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isService && onSecondaryAction != null) {
                        Button(
                            onClick = onSecondaryAction,
                            size = ButtonDefaults.Small,
                        ) {
                            Text(
                                stringResource(
                                    if (isCustomDefault) {
                                        R.string.badge_default_entry
                                    } else {
                                        R.string.action_set_default
                                    }
                                )
                            )
                        }
                    }
                    Button(
                        onClick = onPrimaryAction,
                        size = ButtonDefaults.Small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PicoTheme.colorScheme.interaction,
                            contentColor = PicoTheme.colorScheme.labelPrimaryLight,
                        ),
                    ) {
                        Text(
                            stringResource(
                                if (isService) R.string.action_start_service else R.string.action_launch
                            )
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun buildComponentStatusLabel(
    entry: ComponentEntry,
    isCustomDefault: Boolean,
): String {
    val tags = buildList {
        if (isCustomDefault) add(stringResource(R.string.badge_default_entry))
        when {
            !entry.isEnabled -> add(stringResource(R.string.status_disabled))
            !entry.isExported -> add(stringResource(R.string.status_non_exported))
            !entry.requiredPermission.isNullOrBlank() ->
                add("${stringResource(R.string.status_permission_required)} (${entry.requiredPermission})")
            else -> add(stringResource(R.string.status_launchable))
        }
        if (entry.isLauncher) add(stringResource(R.string.status_launcher))
        else if (entry.hasMainAction) add(stringResource(R.string.status_main_entry))
    }
    return tags.joinToString(" · ")
}

private fun List<ComponentEntry>.filterByQuery(query: String): List<ComponentEntry> {
    if (query.isEmpty()) return this
    return filter {
        it.simpleName.contains(query, ignoreCase = true) ||
            it.className.contains(query, ignoreCase = true) ||
            it.label.contains(query, ignoreCase = true)
    }
}
