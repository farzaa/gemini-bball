package com.example.bballwithai.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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
            RecordingScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.SessionHistory.route) {
            SessionHistoryScreen(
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
