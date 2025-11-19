package com.example.bballwithai.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.bballwithai.BasketballApp
import com.example.bballwithai.ui.screens.*

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Recording : Screen("recording")
    object SessionHistory : Screen("session_history")
    object SessionDetail : Screen("session_detail/{sessionId}") {
        fun createRoute(sessionId: Long) = "session_detail/$sessionId"
    }
    object ShotChart : Screen("shot_chart/{sessionId}") {
        fun createRoute(sessionId: Long) = "shot_chart/$sessionId"
    }
    object FormAnalysis : Screen("form_analysis/{sessionId}/{shotId}") {
        fun createRoute(sessionId: Long, shotId: Long) = "form_analysis/$sessionId/$shotId"
    }
}

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val application = context.applicationContext as BasketballApp
    val repository = application.repository
    val geminiApiKey = context.getString(com.example.bballwithai.R.string.gemini_api_key)

    // Create factory
    val factory = androidx.compose.runtime.remember {
        com.example.bballwithai.viewmodel.ViewModelFactory(application, repository, geminiApiKey)
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onStartRecording = {
                    navController.navigate(Screen.Recording.route)
                },
                onViewHistory = {
                    navController.navigate(Screen.SessionHistory.route)
                }
            )
        }

        composable(Screen.Recording.route) {
            val viewModel: com.example.bballwithai.viewmodel.RecordingViewModel =
                androidx.lifecycle.viewmodel.compose.viewModel(factory = factory)
            RecordingScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.SessionHistory.route) {
            val viewModel: com.example.bballwithai.viewmodel.SessionHistoryViewModel =
                androidx.lifecycle.viewmodel.compose.viewModel(factory = factory)
            SessionHistoryScreen(
                viewModel = viewModel,
                onSessionClick = { sessionId ->
                    navController.navigate(Screen.SessionDetail.createRoute(sessionId))
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.SessionDetail.route,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: return@composable
            SessionDetailScreen(
                sessionId = sessionId,
                onNavigateToShotChart = {
                    navController.navigate(Screen.ShotChart.createRoute(sessionId))
                },
                onNavigateToFormAnalysis = { shotId ->
                    navController.navigate(Screen.FormAnalysis.createRoute(sessionId, shotId))
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.ShotChart.route,
            arguments = listOf(navArgument("sessionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: return@composable
            ShotChartScreen(
                sessionId = sessionId,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.FormAnalysis.route,
            arguments = listOf(
                navArgument("sessionId") { type = NavType.LongType },
                navArgument("shotId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getLong("sessionId") ?: return@composable
            val shotId = backStackEntry.arguments?.getLong("shotId") ?: return@composable
            FormAnalysisScreen(
                sessionId = sessionId,
                shotId = shotId,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
