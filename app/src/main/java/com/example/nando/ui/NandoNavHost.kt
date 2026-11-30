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
import com.example.nando.ui.screens.ChatStudioScreen
import com.example.nando.ui.screens.CodingStudioScreen
import com.example.nando.ui.screens.DeviceControlScreen
import com.example.nando.ui.screens.FeatureForgeScreen
import com.example.nando.ui.screens.FileManagerScreen
import com.example.nando.ui.screens.HudHomeScreen
import com.example.nando.ui.screens.MemoryCenterScreen
import com.example.nando.ui.screens.ModuleRoadmapScreen
import com.example.nando.ui.screens.PluginCenterScreen
import com.example.nando.ui.screens.SecurityLabScreen
import com.example.nando.ui.screens.SettingsScreen
import com.example.nando.ui.screens.VoiceStudioScreen

object NandoRoutes {
    const val HUD_HOME = "hud_home"
    const val CHAT_STUDIO = "chat_studio"
    const val BRAIN_CONTROL = "brain_control"
    const val FEATURE_FORGE = "feature_forge"
    const val VOICE_STUDIO = "voice_studio"
    const val SETTINGS = "settings"
    const val MEMORY_CENTER = "memory_center"
    const val CODING_STUDIO = "coding_studio"
    const val SECURITY_LAB = "security_lab"
    const val DEVICE_CONTROL = "device_control"
    const val FILE_MANAGER = "file_manager"
    const val PLUGIN_CENTER = "plugin_center"
    const val MODULE_ROADMAP = "module_roadmap/{moduleId}"

    fun moduleRoadmap(moduleId: String): String = "module_roadmap/$moduleId"
}

@Composable
fun NandoAppRoot(
    viewModel: NandoHudViewModel = viewModel()
) {
    val navController = rememberNavController()
    val pendingApproval by viewModel.pendingApproval.collectAsStateWithLifecycle()

    val openModuleById: (String) -> Unit = { moduleId ->
        when (moduleId) {
            "settings" -> navController.navigate(NandoRoutes.SETTINGS)
            "chat" -> navController.navigate(NandoRoutes.CHAT_STUDIO)
            "ai_engine" -> navController.navigate(NandoRoutes.BRAIN_CONTROL)
            "feature_forge" -> navController.navigate(NandoRoutes.FEATURE_FORGE)
            "voice_engine" -> navController.navigate(NandoRoutes.VOICE_STUDIO)
            "memory" -> navController.navigate(NandoRoutes.MEMORY_CENTER)
            "coding_studio" -> navController.navigate(NandoRoutes.CODING_STUDIO)
            "cybersecurity" -> navController.navigate(NandoRoutes.SECURITY_LAB)
            "device_control" -> navController.navigate(NandoRoutes.DEVICE_CONTROL)
            "file_manager" -> navController.navigate(NandoRoutes.FILE_MANAGER)
            "plugins" -> navController.navigate(NandoRoutes.PLUGIN_CENTER)
            else -> navController.navigate(NandoRoutes.moduleRoadmap(moduleId))
        }
    }

    NavHost(
        navController = navController,
        startDestination = NandoRoutes.HUD_HOME
    ) {
        composable(NandoRoutes.HUD_HOME) {
            HudHomeScreen(
                viewModel = viewModel,
                onOpenChatStudio = { navController.navigate(NandoRoutes.CHAT_STUDIO) },
                onOpenBrainCenter = { navController.navigate(NandoRoutes.BRAIN_CONTROL) },
                onOpenFeatureForge = { navController.navigate(NandoRoutes.FEATURE_FORGE) },
                onOpenSettings = { navController.navigate(NandoRoutes.SETTINGS) },
                onOpenModule = openModuleById
            )
        }
        composable(NandoRoutes.CHAT_STUDIO) {
            ChatStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenBrainCenter = { navController.navigate(NandoRoutes.BRAIN_CONTROL) },
                onOpenFeatureForge = { navController.navigate(NandoRoutes.FEATURE_FORGE) }
            )
        }
        composable(NandoRoutes.BRAIN_CONTROL) {
            BrainControlScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenFeatureForge = { navController.navigate(NandoRoutes.FEATURE_FORGE) }
            )
        }
        composable(NandoRoutes.FEATURE_FORGE) {
            FeatureForgeScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenInChat = { feature ->
                    viewModel.openFeatureInChat(feature)
                    navController.navigate(NandoRoutes.CHAT_STUDIO)
                },
                onOpenInVoiceHud = { feature ->
                    viewModel.activateFeatureInVoice(feature)
                    navController.popBackStack(NandoRoutes.HUD_HOME, inclusive = false)
                }
            )
        }
        composable(NandoRoutes.VOICE_STUDIO) {
            VoiceStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenFeatureForge = { navController.navigate(NandoRoutes.FEATURE_FORGE) },
                onOpenSettings = { navController.navigate(NandoRoutes.SETTINGS) }
            )
        }
        composable(NandoRoutes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenBrainCenter = { navController.navigate(NandoRoutes.BRAIN_CONTROL) },
                onOpenVoiceStudio = { navController.navigate(NandoRoutes.VOICE_STUDIO) }
            )
        }
        composable(NandoRoutes.MEMORY_CENTER) {
            MemoryCenterScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NandoRoutes.CODING_STUDIO) {
            CodingStudioScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NandoRoutes.SECURITY_LAB) {
            SecurityLabScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NandoRoutes.DEVICE_CONTROL) {
            DeviceControlScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NandoRoutes.FILE_MANAGER) {
            FileManagerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(NandoRoutes.PLUGIN_CENTER) {
            PluginCenterScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenModule = openModuleById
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
