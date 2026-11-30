package com.example.nando.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.nando.cybersecurity.SecurityAuditMode
import com.example.nando.designsystem.HudBackdrop
import com.example.nando.designsystem.HudPanel
import com.example.nando.designsystem.JetBrainsMonoFontFamily
import com.example.nando.designsystem.NandoColors
import com.example.nando.ui.NandoHudViewModel
import com.example.nando.ui.components.MarkdownMessageBody
import com.example.nando.ui.components.NandoScreenHeader

@Composable
fun SecurityLabScreen(
    viewModel: NandoHudViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.securityState.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusBanner()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importSecurityArtifact(it) }
    }

    HudBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                NandoScreenHeader(
                    title = "Ethical Hacking Lab",
                    subtitle = "Authorized Defensive & OWASP Studio",
                    badgeLabel = "PHASE 8 ACTIVE",
                    backTestTag = "security_back_button",
                    onBack = onBack,
                    actions = {
                        IconButton(
                            onClick = { importLauncher.launch(arrayOf("text/*", "application/xml", "application/json", "*/*")) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.FileOpen, contentDescription = "Import file to audit", tint = NandoColors.ElectricCyan)
                        }
                        if (state.reportMarkdown.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val share = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/markdown"
                                        putExtra(Intent.EXTRA_SUBJECT, "NANDO Security Report")
                                        putExtra(Intent.EXTRA_TEXT, state.reportMarkdown)
                                    }
                                    context.startActivity(Intent.createChooser(share, "Share Defensive Security Report"))
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.IosShare, contentDescription = "Share report", tint = NandoColors.ElectricCyan)
                            }
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    HudPanel(
                        title = "Mandatory Authorization Gate",
                        trailingBadge = if (state.ownershipConfirmed) "CONFIRMED" else "REQUIRED",
                        accentColor = if (state.ownershipConfirmed) NandoColors.StatusOnline else NandoColors.StatusAlert
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = NandoColors.StatusWarning)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Strictly defensive security analysis (OWASP, Manifest hardening, log triage). Zero offensive exploits or unauthorized scanning.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.TextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.setSecurityOwnershipConfirmed(!state.ownershipConfirmed) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = state.ownershipConfirmed,
                                onCheckedChange = viewModel::setSecurityOwnershipConfirmed,
                                colors = CheckboxDefaults.colors(checkedColor = NandoColors.StatusOnline),
                                modifier = Modifier.testTag("security_ownership_checkbox")
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "I confirm I own or hold explicit written authorization for this target, code, or log.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NandoColors.ElectricCyan
                            )
                        }
                    }
                }

                item {
                    HudPanel(
                        title = "Audit Mode & Scope",
                        trailingBadge = state.selectedMode.id.uppercase()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SecurityAuditMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.selectedMode == mode,
                                    onClick = { viewModel.selectSecurityMode(mode) },
                                    label = { Text(mode.title) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NandoColors.ElectricCyan.copy(alpha = 0.22f),
                                        selectedLabelColor = NandoColors.ElectricCyan
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = state.selectedMode.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NandoColors.TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "OWASP Top 10" to "Explain OWASP Top 10 vulnerabilities with simple defensive fixes.",
                                "Android Hardening" to "Give me a practical Android app security & Manifest hardening checklist.",
                                "API Security Check" to "How do I protect my REST API against SQL injection, brute force, and token leaks?",
                                "Network Defense" to "Explain how ethical hackers check open ports and firewall rules defensively."
                            ).forEach { (chipLabel, chipPrompt) ->
                                FilterChip(
                                    selected = false,
                                    onClick = { viewModel.updateSecurityArtifact(chipPrompt) },
                                    label = { Text(chipLabel) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.targetLabel,
                            onValueChange = viewModel::updateSecurityTarget,
                            label = { Text("Authorized Target / Topic Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = state.artifactInput,
                            onValueChange = viewModel::updateSecurityArtifact,
                            label = { Text("Ask any security question, OR paste code, Manifest, config, or logs") },
                            textStyle = TextStyle(fontFamily = JetBrainsMonoFontFamily, fontSize = 12.sp),
                            minLines = 5,
                            maxLines = 12,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("security_artifact_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { viewModel.requestRunSecurityAudit() },
                            enabled = !state.isAuditing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NandoColors.ElectricCyan,
                                contentColor = NandoColors.DeepSpace
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("security_run_audit_button")
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isAuditing) "Analyzing Security Request..." else "Run Security Analysis")
                        }
                    }
                }

                if (state.reportMarkdown.isNotBlank()) {
                    item {
                        HudPanel(title = "Defensive Audit Report", trailingBadge = "OWASP") {
                            MarkdownMessageBody(text = state.reportMarkdown, isError = false)
                        }
                    }
                }
            }
        }
    }
}
