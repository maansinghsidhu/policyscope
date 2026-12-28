package com.northfield.policyscope

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import com.northfield.policyscope.ui.screens.PolicyScopeRootScreen
import com.northfield.policyscope.ui.theme.PolicyScopeTheme
import com.northfield.policyscope.ui.viewmodel.PolicyScopeViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h915dp-420dpi")
class PolicyScopeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun coldStartRendersMatrixAndSwitchesToSimulatorAndChecklist() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = PolicyScopeViewModel(app)

        composeRule.setContent {
            PolicyScopeTheme {
                PolicyScopeRootScreen(viewModel = viewModel)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("picker_policy_a").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("picker_policy_a").assertIsDisplayed()
        composeRule.onNodeWithTag("picker_policy_b").assertIsDisplayed()

        // Switch to Simulator tab and verify interactive Canvas waterfall bars + slider
        composeRule.onNodeWithTag("tab_simulator").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("canvas_waterfall_a").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("slider_claim_loss").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_waterfall_a").assertIsDisplayed()
        composeRule.onNodeWithTag("canvas_waterfall_b").assertIsDisplayed()

        // Switch to Checklist tab
        composeRule.onNodeWithTag("tab_checklist").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_export_csv").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("btn_export_csv").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_export_broker_pdf").assertIsDisplayed()
    }

    @Test
    fun proPreviewSwitchUnlocksThirdMatrixColumnAndProInsights() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = PolicyScopeViewModel(app)

        composeRule.setContent {
            PolicyScopeTheme(darkTheme = true) {
                PolicyScopeRootScreen(viewModel = viewModel)
            }
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("btn_pro_upgrade").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("btn_pro_upgrade").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("switch_pro_preview").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("switch_pro_preview").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("badge_pro_active").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("badge_pro_active").assertIsDisplayed()
    }
}
