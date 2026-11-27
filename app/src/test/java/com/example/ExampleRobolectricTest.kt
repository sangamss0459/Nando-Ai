package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.nando.aiengine.AiBrainCatalog
import com.example.nando.aiengine.ProviderConnectionStatus
import com.example.nando.core.ActionApprovalCoordinator
import com.example.nando.core.ActionRiskLevel
import com.example.nando.core.ApprovalDecision
import com.example.nando.core.ApprovalRequest
import com.example.nando.core.DefaultAgentCoordinator
import com.example.nando.core.NandoAgentRole
import com.example.nando.designsystem.NandoTheme
import com.example.nando.ui.NandoAppRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@Ignore("Offline container cannot download Robolectric android-all-instrumented SDK 36 jar; run locally with network access")
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app_name matches NANDO AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NANDO AI", appName)
    }

    @Test
    fun `approval coordinator never executes before explicit user confirmation`() {
        val coordinator = ActionApprovalCoordinator()
        var executed = false

        coordinator.requestApproval(
            ApprovalRequest(
                title = "Open External Browser",
                whatToDo = "Open browser",
                whyToDo = "User clicked Browse Web",
                requiredPermissions = "None",
                potentialChanges = "Opens browser",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { executed = true }
            )
        )

        assertFalse("Action must not execute before approval", executed)
        coordinator.denyCurrent()
        assertFalse("Action must not execute after denial", executed)
        assertNull(coordinator.pendingRequest.value)
        assertEquals(ApprovalDecision.DENIED, coordinator.auditLog.value.first().decision)
    }

    @Test
    fun `approval coordinator executes only after explicit approval`() {
        val coordinator = ActionApprovalCoordinator()
        var executedCount = 0

        coordinator.requestApproval(
            ApprovalRequest(
                title = "Open YouTube",
                whatToDo = "Launch YouTube",
                whyToDo = "User requested YouTube",
                requiredPermissions = "Intent",
                potentialChanges = "Foreground switch",
                riskLevel = ActionRiskLevel.MEDIUM,
                onApproved = { executedCount += 1 }
            )
        )

        coordinator.approveCurrent()
        assertEquals(1, executedCount)
        assertEquals(ApprovalDecision.APPROVED, coordinator.auditLog.value.first().decision)
    }

    @Test
    fun `multi-brain catalog exposes all 6 modes as not configured in phase 1`() {
        val registrations = AiBrainCatalog.phaseOneRegistrations()
        assertEquals(6, registrations.size)
        assertTrue(registrations.all { it.status is ProviderConnectionStatus.NotConfigured })
    }

    @Test
    fun `agent coordinator registers all 10 specialized agents`() {
        val coordinator = DefaultAgentCoordinator()
        assertEquals(10, coordinator.registeredAgents().size)
        assertEquals(NandoAgentRole.CODING, coordinator.selectAgentForTask("Write Kotlin code"))
        assertEquals(NandoAgentRole.CYBERSECURITY, coordinator.selectAgentForTask("Run OWASP security audit"))
    }

    @Test
    fun `nando hud renders and gates youtube quick action behind approval dialog`() {
        composeTestRule.setContent {
            NandoTheme {
                NandoAppRoot()
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("NANDO AI").assertIsDisplayed()
        composeTestRule.onNodeWithText("NANDO").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quick_action_youtube").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("May I proceed?").assertIsDisplayed()
        composeTestRule.onNodeWithTag("approval_deny_button").performClick()
        composeTestRule.waitForIdle()
    }
}
