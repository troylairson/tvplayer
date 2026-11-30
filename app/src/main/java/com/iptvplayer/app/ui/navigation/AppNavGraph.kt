package com.iptvplayer.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.iptvplayer.app.ui.screen.guide.GuideScreen
import com.iptvplayer.app.ui.screen.player.PlayerScreen
import com.iptvplayer.app.ui.screen.login.LoginScreen
import com.iptvplayer.app.ui.screen.login.LoginViewModel
import com.iptvplayer.app.ui.screen.settings.SettingsScreen

sealed class Screen(val route: String) {
    object Login    : Screen("login")
    object Settings : Screen("settings")
    object Guide    : Screen("guide")
    object Player   : Screen("player/{streamId}") {
        fun withId(id: Int) = "player/$id"
    }
}

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()

    // LoginViewModel at graph scope decides start destination
    val loginVm: LoginViewModel = hiltViewModel()
    val hasCredentials by loginVm.hasCredentials.collectAsState()

    // Wait for DataStore before building the graph: starting on Login and switching once
    // credentials load would rebuild the graph and flash the Login screen.
    val credentialsLoaded = hasCredentials ?: run {
        Box(Modifier.fillMaxSize().background(Color.Black))
        return
    }
    // Fixed for the graph's lifetime — saving credentials later must not reset the back stack
    val startDestination = remember {
        if (credentialsLoaded) Screen.Guide.route else Screen.Login.route
    }

    NavHost(navController = navController, startDestination = startDestination) {

        composable(Screen.Login.route) {
            LoginScreen(
                onConnected = {
                    // Clear everything (Login may have been opened from Settings) so Back exits
                    navController.navigate(Screen.Guide.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onChangeLogin = { navController.navigate(Screen.Login.route) },
                onSignedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
            )
        }

        composable(Screen.Guide.route) {
            GuideScreen(
                onChannelSelected = { streamId ->
                    navController.navigate(Screen.Player.withId(streamId))
                },
                onOpenSettings = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }

        composable(
            route = Screen.Player.route,
            arguments = listOf(navArgument("streamId") { type = NavType.IntType }),
        ) { backStack ->
            val streamId = backStack.arguments?.getInt("streamId") ?: return@composable
            PlayerScreen(
                initialStreamId = streamId,
                onOpenGuide = { navController.popBackStack() },
                onOpenSettings = { navController.navigate(Screen.Settings.route) },
            )
        }
    }
}
