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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

private val GridTileShape = RoundedCornerShape(16.dp)
private val GridContentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)

/** 编辑模式下条目的放大倍率（叠加在静止尺寸之上）。 */
private const val EditScaleGain = 0.05f

/** 编辑模式下条目的上浮位移（dp）。 */
private const val EditLiftDp = 3f

/**
 * 应用网格浏览器：自适应列数、去硬边框、采用 clip -> spatialHoverEffect -> combinedClickable 空间交互顺序。
 *
 * 长按任意条目进入编辑模式：所有条目放大浮动，图标右上角显示三点操作入口；
 * 编辑模式下单击条目切换多选，选中项用于底部批量操作（移动分组 / 隐藏）。
 */
@Composable
fun AppGrid(
    apps: List<ResolvedAppItem>,
    showBadgeMeta: Boolean,
    showPackageNames: Boolean,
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
    gridState: LazyGridState = rememberLazyGridState(),
    bottomInset: Dp = 0.dp,
) {
    val reducedMotion = rememberReducedMotion()
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 138.dp),
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = bottomInset),
        contentPadding = GridContentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(
            items = apps,
            key = { it.installed.packageName },
            contentType = { "app_grid_tile" },
        ) { item ->
            AppGridTile(
                item = item,
                showBadgeMeta = showBadgeMeta,
                showPackageNames = showPackageNames,
                isEditing = isEditing,
                isSelected = item.installed.packageName in selectedPackageNames,
                reducedMotion = reducedMotion,
                loadIconBitmap = loadIconBitmap,
                getCachedIconBitmap = getCachedIconBitmap,
                onClick = { onAppClick(item) },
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
private fun AppGridTile(
    item: ResolvedAppItem,
    showBadgeMeta: Boolean,
    showPackageNames: Boolean,
    isEditing: Boolean,
    isSelected: Boolean,
    reducedMotion: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    getCachedIconBitmap: (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    onClick: () -> Unit,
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
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
        animationSpec = BackDeskMotion.springInstant(),
        label = "grid_tile_press_scale",
    )
    // 编辑模式：条目弹性放大并轻微上浮，配合持续漂浮动画表达「可编辑」
    val editLift by animateFloatAsState(
        targetValue = if (isEditing) 1f else 0f,
        animationSpec = BackDeskMotion.springSteady(),
        label = "grid_tile_edit_lift",
    )
    val editFloatMotion = rememberEditFloatMotion(
        isEditing = isEditing,
        seed = item.installed.packageName.hashCode(),
    )

    val shouldShowBadge = showBadgeMeta || showPackageNames || item.isPinned || !item.isEffectiveLaunchable
    val badgeSummary = if (shouldShowBadge) {
        resolveAppBadgeSummary(item = item, showPackageNameHint = showPackageNames)
    } else {
        ""
    }
    val selectionScrim = Color.Black.copy(alpha = 0.42f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val liftScale = 1f + EditScaleGain * editLift
                scaleX = pressScale * liftScale
                scaleY = pressScale * liftScale
                translationY = (-EditLiftDp).dp.toPx() * editLift +
                    editFloatMotion.translationYDp.value.dp.toPx() * editLift
                rotationZ = editFloatMotion.rotationDegrees.value * editLift
            }
            .clip(GridTileShape)
            .semantics { this.selected = isSelected }
            .spatialHoverEffect()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = { if (isEditing) onToggleSelection() else onClick() },
                onLongClick = onEnterEditMode,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppIconView(
                packageName = item.installed.packageName,
                displayLabel = item.displayLabel,
                iconSource = item.effectiveIcon,
                isLaunchable = item.isEffectiveLaunchable,
                loadIconBitmap = loadIconBitmap,
                getCachedIconBitmap = getCachedIconBitmap,
                size = 64.dp,
                cornerRadius = 18.dp,
            )
            Text(
                text = item.displayLabel,
                style = PicoTheme.typography.bodyMedium,
                color = PicoTheme.colorScheme.labelPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (shouldShowBadge && badgeSummary.isNotEmpty()) {
                Text(
                    text = badgeSummary,
                    style = PicoTheme.typography.bodyTiny,
                    color = PicoTheme.colorScheme.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }

        // 选中：整块面板加暗色遮罩，并在正中显示对勾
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
                    modifier = Modifier.size(34.dp),
                    tint = Color.White,
                )
            }
        }

        // 三点入口固定在面板右上角，而不是图标右上角
        AppEditAnimatedVisibility(
            visible = isEditing,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 6.dp),
        ) {
            AppEditMenuDots(
                displayLabel = item.displayLabel,
                onClick = { menuExpanded = true },
            )
        }

        if (menuExpanded) {
            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                AppActionMenu(
                    expanded = true,
                    item = item,
                    onDismiss = { menuExpanded = false },
                    onOpen = onClick,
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
