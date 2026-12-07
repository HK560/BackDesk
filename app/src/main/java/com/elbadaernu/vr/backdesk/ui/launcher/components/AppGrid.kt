package com.elbadaernu.vr.backdesk.ui.launcher.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.core.customization.model.ResolvedAppItem
import com.elbadaernu.vr.backdesk.core.model.IconSource
import com.elbadaernu.vr.backdesk.ui.theme.BackDeskMotion
import com.elbadaernu.vr.backdesk.ui.theme.rememberReducedMotion
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

private val GridTileShape = RoundedCornerShape(16.dp)
private val GridContentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)

/**
 * 应用网格浏览器：自适应列数、去硬边框、采用 clip -> spatialHoverEffect -> combinedClickable 空间交互顺序。
 */
@Composable
fun AppGrid(
    apps: List<ResolvedAppItem>,
    showBadgeMeta: Boolean,
    showPackageNames: Boolean,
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
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val reducedMotion = rememberReducedMotion()
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 138.dp),
        modifier = modifier.fillMaxSize(),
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
                reducedMotion = reducedMotion,
                loadIconBitmap = loadIconBitmap,
                getCachedIconBitmap = getCachedIconBitmap,
                onClick = { onAppClick(item) },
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
    reducedMotion: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    getCachedIconBitmap: (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    onClick: () -> Unit,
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

    val shouldShowBadge = showBadgeMeta || showPackageNames || item.isPinned || !item.isEffectiveLaunchable
    val badgeSummary = if (shouldShowBadge) {
        resolveAppBadgeSummary(item = item, showPackageNameHint = showPackageNames)
    } else {
        ""
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(GridTileShape)
            .spatialHoverEffect()
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
                onLongClick = { menuExpanded = true },
            )
            .padding(horizontal = 10.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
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
