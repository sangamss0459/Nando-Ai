package com.example.nando.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.nando.ui.components.ApprovalGateDialog
import com.example.nando.ui.screens.BrainControlScreen
import com.example.nando.ui.screens.HudHomeScreen
import com.example.nando.ui.screens.ModuleRoadmapScreen
import com.example.nando.ui.screens.SettingsScreen

object NandoRoutes {
    const val HUD_HOME = "hud_home"
    const val BRAIN_CONTROL = "brain_control"
    const val SETTINGS = "settings"
    const val MODULE_ROADMAP = "module_roadmap/{moduleId}"

    fun moduleRoadmap(moduleId: String): String = "module_roadmap/$moduleId"
}

@Composable
fun NandoAppRoot(
    viewModel: NandoHudViewModel = viewModel()
) {
    val navController = rememberNavController()
    val pendingApproval by viewModel.pendingApproval.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = NandoRoutes.HUD_HOME
    ) {
        composable(NandoRoutes.HUD_HOME) {
            HudHomeScreen(
                viewModel = viewModel,
                onOpenBrainCenter = { navController.navigate(NandoRoutes.BRAIN_CONTROL) },
                onOpenSettings = { navController.navigate(NandoRoutes.SETTINGS) },
                onOpenModule = { moduleId ->
                    navController.navigate(NandoRoutes.moduleRoadmap(moduleId))
                }
            )
        }
        composable(NandoRoutes.BRAIN_CONTROL) {
            BrainControlScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NandoRoutes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenBrainCenter = { navController.navigate(NandoRoutes.BRAIN_CONTROL) }
            )
        }
        composable(
            route = NandoRoutes.MODULE_ROADMAP,
            arguments = listOf(navArgument("moduleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val moduleId = backStackEntry.arguments?.getString("moduleId") ?: "chat"
            ModuleRoadmapScreen(
                moduleId = moduleId,
                onBack = { navController.popBackStack() }
            )
        }
    }

    pendingApproval?.let { request ->
        ApprovalGateDialog(
            request = request,
            onApprove = { viewModel.approvePendingAction() },
            onDeny = { viewModel.denyPendingAction() }
        )
    }
}
