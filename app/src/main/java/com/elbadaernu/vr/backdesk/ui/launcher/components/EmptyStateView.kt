package com.elbadaernu.vr.backdesk.ui.launcher.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.R
import com.elbadaernu.vr.backdesk.core.customization.model.NavDestination
import com.pico.spatial.ui.design.Button
import com.pico.spatial.ui.design.ButtonDefaults
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text

/**
 * 根据当前视图与搜索状态展示对应的空状态提示与快速恢复按钮。
 */
@Composable
fun EmptyStateView(
    destination: NavDestination,
    searchQuery: String,
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasQuery = searchQuery.isNotBlank()
    val (titleRes, bodyRes) = when {
        hasQuery -> R.string.empty_search_title to R.string.empty_search_body
        destination is NavDestination.Category -> R.string.empty_category_title to R.string.empty_category_body
        destination == NavDestination.Hidden -> R.string.empty_hidden_title to R.string.empty_hidden_body
        destination == NavDestination.Pinned -> R.string.empty_pinned_title to R.string.empty_pinned_body
        destination == NavDestination.Recent -> R.string.empty_recent_title to R.string.empty_recent_body
        else -> R.string.empty_default_title to R.string.empty_default_body
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_apps),
            contentDescription = null,
            tint = PicoTheme.colorScheme.labelTertiary,
            modifier = Modifier.size(36.dp),
        )
        Text(
            text = stringResource(titleRes),
            style = PicoTheme.typography.titleMedium,
            color = PicoTheme.colorScheme.labelPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(bodyRes),
            style = PicoTheme.typography.bodyMediumMultiline,
            color = PicoTheme.colorScheme.labelSecondary,
            textAlign = TextAlign.Center,
        )
        if (hasQuery) {
            Button(
                onClick = onClearSearch,
                size = ButtonDefaults.Small,
            ) {
                Text(stringResource(R.string.action_clear_search))
            }
        }
    }
}
