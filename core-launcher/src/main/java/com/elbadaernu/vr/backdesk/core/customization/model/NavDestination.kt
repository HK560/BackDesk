package com.elbadaernu.vr.backdesk.core.customization.model

sealed interface NavDestination {
    data object All : NavDestination
    data object User : NavDestination
    data object System : NavDestination
    data object Pinned : NavDestination
    data object Recent : NavDestination
    data object AllPackages : NavDestination
    data object Hidden : NavDestination
    data class Category(val categoryId: String) : NavDestination
}
