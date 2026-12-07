package com.elbadaernu.vr.backdesk

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elbadaernu.vr.backdesk.ui.launcher.LauncherScreen
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.DefaultWindowContainer
import com.pico.spatial.ui.foundation.dsl.SpatialAppScope

fun mainApp(scope: SpatialAppScope) =
    with(scope) {
        DefaultWindowContainer {
            PicoTheme {
                Box(
                    modifier = Modifier.windowConstraints(
                        minWidth = 760.dp,
                        minHeight = 520.dp,
                        maxWidth = 1440.dp,
                        maxHeight = 960.dp,
                    )
                ) {
                    LauncherScreen()
                }
            }
        }
    }
