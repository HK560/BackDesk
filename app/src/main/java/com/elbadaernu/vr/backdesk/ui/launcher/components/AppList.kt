package com.elbadaernu.vr.backdesk.ui.launcher.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.ListItem
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

private val ListContentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)
private val ListRowShape = RoundedCornerShape(16.dp)

/** 编辑模式下列表图标的放大倍率：只放大图标，避免整行缩放挤压文字与相邻行。 */
private const val ListEditScaleGain = 0.1f

/**
 * 应用列表浏览器：复用 SpatialUI 原生 ListItem，适合查看完整包名、版本与批量操作。
 *
 * 长按任意条目进入编辑模式：图标放大浮动，右上角显示三点操作入口；
 * 编辑模式下单击条目切换多选，选中项用于底部批量操作（移动分组 / 隐藏）。
 */
@Composable
fun AppList(
    apps: List<ResolvedAppItem>,
    showHiddenQuickUnhide: Boolean,
    isEditing: Boolean,
    selectedPackageNames: Set<String>,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    getCachedIconBitmap: (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap? = { _, _, _ -> null },
    onAppClick: (ResolvedAppItem) -> Unit,
    onEnterEditMode: () -> Unit,
    onToggleSelection: (ResolvedAppItem) -> Unit,
    onInspectComponents: (ResolvedAppItem) -> Unit,
    onTogglePin: (ResolvedAppItem) -> Unit,
    onAssignCategories: (ResolvedAppItem) -> Unit,
    onCustomize: (ResolvedAppItem) -> Unit,
    onToggleHidden: (ResolvedAppItem) -> Unit,
    onAppInfo: (ResolvedAppItem) -> Unit,
    onUninstall: (ResolvedAppItem) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    bottomInset: Dp = 0.dp,
) {
    val reducedMotion = rememberReducedMotion()
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = bottomInset),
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
                isEditing = isEditing,
                isSelected = item.installed.packageName in selectedPackageNames,
                reducedMotion = reducedMotion,
                loadIconBitmap = loadIconBitmap,
                getCachedIconBitmap = getCachedIconBitmap,
                onAppClick = { onAppClick(item) },
                onEnterEditMode = onEnterEditMode,
                onToggleSelection = { onToggleSelection(item) },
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
    isEditing: Boolean,
    isSelected: Boolean,
    reducedMotion: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    getCachedIconBitmap: (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    onAppClick: () -> Unit,
    onEnterEditMode: () -> Unit,
    onToggleSelection: () -> Unit,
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
    val editLift by animateFloatAsState(
        targetValue = if (isEditing) 1f else 0f,
        animationSpec = BackDeskMotion.springSteady(),
        label = "list_row_edit_lift",
    )
    val editFloatMotion = rememberEditFloatMotion(
        isEditing = isEditing,
        seed = item.installed.packageName.hashCode(),
    )
    val selectionScrim = Color.Black.copy(alpha = 0.42f)

    Box(
        modifier = modifier.clip(ListRowShape),
    ) {
        ListItem(
            modifier = Modifier
                .combinedClickable(
                    onClick = { if (isEditing) onToggleSelection() else onAppClick() },
                    onLongClick = onEnterEditMode,
                )
                .semantics { this.selected = isSelected },
            leadingContent = {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val scale = 1f + ListEditScaleGain * editLift
                        scaleX = scale
                        scaleY = scale
                        translationY = editFloatMotion.translationYDp.value.dp.toPx() * editLift
                        rotationZ = editFloatMotion.rotationDegrees.value * editLift
                    },
                ) {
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
                }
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
            // 编辑模式下隐藏行尾快捷按钮，为面板右侧的三点入口让位
            trailingContent = if (isEditing) {
                null
            } else if ((showHiddenQuickUnhide && item.isHidden) || !item.isEffectiveLaunchable) {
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

        // 选中：整行面板加暗色遮罩，并在正中显示对勾
        AppEditAnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(tween(BackDeskMotion.DURATION_SHORT_1)),
            exit = fadeOut(tween(BackDeskMotion.DURATION_SHORT_1)),
            modifier = Modifier.matchParentSize(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(selectionScrim),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = Color.White,
                )
            }
        }

        // 三点入口固定在整行面板右侧
        AppEditAnimatedVisibility(
            visible = isEditing,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
        ) {
            AppEditMenuDots(
                displayLabel = item.displayLabel,
                onClick = { menuExpanded = true },
            )
        }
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
