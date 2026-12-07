package com.example.backdesk.ui.launcher.components

import android.graphics.Bitmap
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.backdesk.R
import com.example.backdesk.core.customization.model.ResolvedAppItem
import com.example.backdesk.core.model.IconSource
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.IconButton
import com.pico.spatial.ui.design.IconButtonDefaults
import com.pico.spatial.ui.design.ListItem
import com.pico.spatial.ui.design.Text

/**
 * 应用列表浏览器：复用 SpatialUI 原生 ListItem，适合查看完整包名、版本与批量操作。
 */
@Composable
fun AppList(
    apps: List<ResolvedAppItem>,
    showHiddenQuickUnhide: Boolean,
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
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(
            items = apps,
            key = { it.installed.packageName },
        ) { item ->
            var menuExpanded by remember { mutableStateOf(false) }
            val supporting = resolveAppBadgeSummary(item = item, showPackageNameHint = true)

            ListItem(
                modifier = Modifier.clickable { onAppClick(item) },
                leadingContent = {
                    AppIconView(
                        packageName = item.installed.packageName,
                        displayLabel = item.displayLabel,
                        iconSource = item.effectiveIcon,
                        isLaunchable = item.isEffectiveLaunchable,
                        loadIconBitmap = loadIconBitmap,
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
                trailingContent = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (showHiddenQuickUnhide && item.isHidden) {
                            Button(
                                onClick = { onToggleHidden(item) },
                                size = ButtonDefaults.Small,
                            ) {
                                Text(stringResource(R.string.action_unhide))
                            }
                        } else if (!item.isEffectiveLaunchable) {
                            Button(
                                onClick = { onInspectComponents(item) },
                                size = ButtonDefaults.Small,
                            ) {
                                Text(stringResource(R.string.tab_activities))
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                size = IconButtonDefaults.Small,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_more),
                                    contentDescription = stringResource(R.string.cd_app_more_actions, item.displayLabel),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            AppActionMenu(
                                expanded = menuExpanded,
                                item = item,
                                onDismiss = { menuExpanded = false },
                                onOpen = { onAppClick(item) },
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
                },
            )
        }
    }
}
