package com.example.backdesk.ui.launcher.components

import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backdesk.R
import com.example.backdesk.core.customization.model.ResolvedAppItem
import com.example.backdesk.core.model.IconSource
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect

/**
 * 应用网格浏览器：自适应列数、去硬边框、采用 clip -> spatialHoverEffect -> clickable 空间交互顺序。
 */
@Composable
fun AppGrid(
    apps: List<ResolvedAppItem>,
    showBadgeMeta: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    onAppClick: (ResolvedAppItem) -> Unit,
    onInspectComponents: (ResolvedAppItem) -> Unit,
    onTogglePin: (ResolvedAppItem) -> Unit,
    onAssignCategories: (ResolvedAppItem) -> Unit,
    onCustomize: (ResolvedAppItem) -> Unit,
    onToggleHidden: (ResolvedAppItem) -> Unit,
    onAppInfo: (ResolvedAppItem) -> Unit,
    onUninstall: (ResolvedAppItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 138.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(
            items = apps,
            key = { it.installed.packageName },
        ) { item ->
            AppGridTile(
                item = item,
                showBadgeMeta = showBadgeMeta,
                loadIconBitmap = loadIconBitmap,
                onClick = { onAppClick(item) },
                onInspectComponents = { onInspectComponents(item) },
                onTogglePin = { onTogglePin(item) },
                onAssignCategories = { onAssignCategories(item) },
                onCustomize = { onCustomize(item) },
                onToggleHidden = { onToggleHidden(item) },
                onAppInfo = { onAppInfo(item) },
                onUninstall = { onUninstall(item) },
            )
        }
    }
}

@Composable
private fun AppGridTile(
    item: ResolvedAppItem,
    showBadgeMeta: Boolean,
    loadIconBitmap: suspend (packageName: String, source: IconSource, targetSizePx: Int) -> Bitmap?,
    onClick: () -> Unit,
    onInspectComponents: () -> Unit,
    onTogglePin: () -> Unit,
    onAssignCategories: () -> Unit,
    onCustomize: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val badgeSummary = resolveAppBadgeSummary(item = item, showPackageNameHint = false)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .spatialHoverEffect()
            .clickable(onClick = onClick)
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
            if ((showBadgeMeta || item.isPinned || !item.isEffectiveLaunchable) && badgeSummary.isNotEmpty()) {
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

        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            IconButton(
                onClick = { menuExpanded = true },
                size = IconButtonDefaults.Small,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more),
                    contentDescription = stringResource(R.string.cd_app_more_actions, item.displayLabel),
                    modifier = Modifier.size(16.dp),
                )
            }
            AppActionMenu(
                expanded = menuExpanded,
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
