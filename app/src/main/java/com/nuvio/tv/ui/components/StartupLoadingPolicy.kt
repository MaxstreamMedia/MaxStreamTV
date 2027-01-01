package com.nuvio.tv.ui.components

import com.nuvio.tv.ui.navigation.Screen

enum class StartupDestination {
    Loading,
    ProfileSelection,
    Setup,
    Home,
    Content
}

fun startupDestinationForRoute(route: String?): StartupDestination = when (route) {
    null -> StartupDestination.Loading
    Screen.ExperienceModeSelection.route, Screen.LayoutSelection.route -> StartupDestination.Setup
    Screen.Home.route, Screen.Omni.route -> StartupDestination.Home
    else -> StartupDestination.Content
}

fun resolveTvLandingRoute(requestedRoute: String, omniAvailable: Boolean): String = when {
    requestedRoute == Screen.Home.route && omniAvailable -> Screen.Omni.route
    requestedRoute == Screen.Omni.route && !omniAvailable -> Screen.Home.route
    else -> requestedRoute
}

fun shouldShowStartupSplash(
    enabled: Boolean,
    complete: Boolean,
    destination: StartupDestination
): Boolean = enabled && !complete &&
    (destination == StartupDestination.Loading || destination == StartupDestination.Home)

fun shouldShowHomeStartupLoader(
    loading: Boolean,
    sharedSplashEnabled: Boolean,
    startupComplete: Boolean
): Boolean = loading && (!sharedSplashEnabled || startupComplete)
