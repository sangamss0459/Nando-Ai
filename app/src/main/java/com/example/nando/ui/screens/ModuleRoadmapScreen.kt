package com.example.nando.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.nando.core.ModulePhaseStatus
import com.example.nando.core.NandoModuleCatalog
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.NandoColors
import com.example.nando.designsystem.StatusBadge

@Composable
fun ModuleRoadmapScreen(
    moduleId: String,
    onBack: () -> Unit
) {
    val module = NandoModuleCatalog.findById(moduleId)
    val badgeColor = when (module.status) {
        ModulePhaseStatus.ACTIVE_PHASE_1,
        ModulePhaseStatus.ACTIVE_PHASE_2,
        ModulePhaseStatus.ACTIVE -> NandoColors.StatusOnline
        ModulePhaseStatus.ARCHITECTURE_READY -> NandoColors.ElectricCyan
        ModulePhaseStatus.PLANNED -> NandoColors.StatusWarning
    }

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                Surface(
                    color = NandoColors.PanelSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, NandoColors.HudBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("module_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back_button),
                                tint = NandoColors.ElectricCyan
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = module.title.uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = NandoColors.ElectricCyan
                            )
                            Text(
                                text = "${module.packageName} • ${module.phase}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NandoColors.TextSecondary
                            )
                        }
                        StatusBadge(label = module.status.label, color = badgeColor)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudPanel(
                        title = "Module Status",
                        trailingBadge = module.phase
                    ) {
                        Text(
                            text = module.summary,
                            style = MaterialTheme.typography.bodyLarge,
                            color = NandoColors.TextPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (module.status.isActive) {
                                "This module is active and enforces Nando's Strict User Control System ('May I proceed?')."
                            } else {
                                "Implementation begins only after your approval for ${module.phase}."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (module.status.isActive) NandoColors.StatusOnline else NandoColors.StatusWarning
                        )
                    }
                }

                item {
                    HudPanel(
                        title = "Planned Capabilities",
                        trailingBadge = "${module.capabilities.size} ITEMS"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            module.capabilities.forEach { capability ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = NandoColors.ElectricCyan
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = capability,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NandoColors.TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "User Control & Security Policy",
                        accentColor = NandoColors.StatusOnline,
                        trailingBadge = "MANDATORY"
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = NandoColors.StatusOnline
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = module.safetyRule,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
