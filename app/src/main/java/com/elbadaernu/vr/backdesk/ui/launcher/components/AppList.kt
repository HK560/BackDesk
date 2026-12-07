package com.elbadaernu.vr.backdesk.ui.launcher.components

import android.graphics.Bitmap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.ListItem
import com.pico.spatial.ui.design.Text

private val ListContentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)

/**
 * 应用列表浏览器：复用 SpatialUI 原生 ListItem，适合查看完整包名、版本与批量操作。
 */
@Composable
fun AppList(
    apps: List<ResolvedAppItem>,
    showHiddenQuickUnhide: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    getCachedIconBitmap: (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap? = { _, _, _ -> null },
    onAppClick: (ResolvedAppItem) -> Unit,
    onInspectComponents: (ResolvedAppItem) -> Unit,
    onTogglePin: (ResolvedAppItem) -> Unit,
    onAssignCategories: (ResolvedAppItem) -> Unit,
    onCustomize: (ResolvedAppItem) -> Unit,
    onToggleHidden: (ResolvedAppItem) -> Unit,
    onAppInfo: (ResolvedAppItem) -> Unit,
    onUninstall: (ResolvedAppItem) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    val reducedMotion = rememberReducedMotion()
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = ListContentPadding,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(
            items = apps,
            key = { it.installed.packageName },
            contentType = { item ->
                if ((showHiddenQuickUnhide && item.isHidden) || !item.isEffectiveLaunchable) {
                    "app_list_row_action"
                } else {
                    "app_list_row"
                }
            },
        ) { item ->
            AppListRow(
                item = item,
                showHiddenQuickUnhide = showHiddenQuickUnhide,
                loadIconBitmap = loadIconBitmap,
                getCachedIconBitmap = getCachedIconBitmap,
                onAppClick = { onAppClick(item) },
                onInspectComponents = { onInspectComponents(item) },
                onTogglePin = { onTogglePin(item) },
                onAssignCategories = { onAssignCategories(item) },
                onCustomize = { onCustomize(item) },
                onToggleHidden = { onToggleHidden(item) },
                onAppInfo = { onAppInfo(item) },
                onUninstall = { onUninstall(item) },
                modifier = Modifier.animateItem(
                    fadeInSpec = tween(
                        durationMillis = if (reducedMotion) BackDeskMotion.DURATION_SHORT_1 else BackDeskMotion.DURATION_SHORT_2,
                        easing = BackDeskMotion.DecelerateEasing,
                    ),
                    placementSpec = if (reducedMotion) null else BackDeskMotion.springSteady(),
                    fadeOutSpec = tween(
                        durationMillis = BackDeskMotion.DURATION_SHORT_1,
                        easing = BackDeskMotion.AccelerateEasing,
                    ),
                ),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppListRow(
    item: ResolvedAppItem,
    showHiddenQuickUnhide: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    getCachedIconBitmap: (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    onAppClick: () -> Unit,
    onInspectComponents: () -> Unit,
    onTogglePin: () -> Unit,
    onAssignCategories: () -> Unit,
    onCustomize: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val supporting = resolveAppBadgeSummary(item = item, showPackageNameHint = true)

    Box(modifier = modifier) {
        ListItem(
            modifier = Modifier.combinedClickable(
                onClick = onAppClick,
                onLongClick = { menuExpanded = true },
            ),
            leadingContent = {
                AppIconView(
                    packageName = item.installed.packageName,
                    displayLabel = item.displayLabel,
                    iconSource = item.effectiveIcon,
                    isLaunchable = item.isEffectiveLaunchable,
                    loadIconBitmap = loadIconBitmap,
                    getCachedIconBitmap = getCachedIconBitmap,
                    size = 44.dp,
                    cornerRadius = 12.dp,
                )
            },
            headlineContent = {
                Text(
                    text = item.displayLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                Text(
                    text = supporting,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = if ((showHiddenQuickUnhide && item.isHidden) || !item.isEffectiveLaunchable) {
                {
                    if (showHiddenQuickUnhide && item.isHidden) {
                        Button(
                            onClick = onToggleHidden,
                            size = ButtonDefaults.Small,
                        ) {
                            Text(stringResource(R.string.action_unhide))
                        }
                    } else {
                        Button(
                            onClick = onInspectComponents,
                            size = ButtonDefaults.Small,
                        ) {
                            Text(stringResource(R.string.tab_activities))
                        }
                    }
                }
            } else {
                null
            },
        )
        if (menuExpanded) {
            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                AppActionMenu(
                    expanded = true,
                    item = item,
                    onDismiss = { menuExpanded = false },
                    onOpen = onAppClick,
                    onInspectComponents = onInspectComponents,
                    onTogglePin = onTogglePin,
                    onAssignCategories = onAssignCategories,
                    onCustomize = onCustomize,
                    onToggleHidden = onToggleHidden,
                    onAppInfo = onAppInfo,
                    onUninstall = onUninstall,
                )
            }
        }
    }
}
