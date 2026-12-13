package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SubnetLabRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun calculatorScreen_displaysDefaultSubnetAndRespondsToPresetsAndCidrButtons() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ip_address_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cidr_badge").assertTextContains("/24")

        composeTestRule.onNodeWithTag("calculator_lazy_list")
            .performScrollToNode(hasText("192.168.1.255"))
        composeTestRule.onNodeWithText("192.168.1.255").assertIsDisplayed()

        // Scroll back to top and tap 10.0.0.1 quick preset
        composeTestRule.onNodeWithTag("calculator_lazy_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("preset_10_0_0_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("calculator_lazy_list")
            .performScrollToNode(hasText("10.0.0.255"))
        composeTestRule.onNodeWithText("10.0.0.255").assertIsDisplayed()

        // Scroll to CIDR card and increment CIDR from /24 to /25
        composeTestRule.onNodeWithTag("calculator_lazy_list")
            .performScrollToNode(hasTestTag("cidr_increment_button"))
        composeTestRule.onNodeWithTag("cidr_increment_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cidr_badge").assertTextContains("/25")

        composeTestRule.onNodeWithTag("calculator_lazy_list")
            .performScrollToNode(hasText("10.0.0.127"))
        composeTestRule.onNodeWithText("10.0.0.127").assertIsDisplayed()

        // Enter invalid IP gracefully without crashing
        composeTestRule.onNodeWithTag("calculator_lazy_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("ip_address_input").performTextClearance()
        composeTestRule.onNodeWithTag("ip_address_input").performTextInput("999.1.1.1")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Each octet must be 0–255 (999 is out of range)").assertIsDisplayed()
    }

    @Test
    fun navigationTabs_switchToVlsmAndLearnQuiz() {
        composeTestRule.waitForIdle()

        // Navigate to VLSM Planner
        composeTestRule.onNodeWithTag("nav_tab_vlsm").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlsm_base_input").assertIsDisplayed()

        // Scroll to add VLAN card and add a new VLAN
        composeTestRule.onNodeWithTag("vlsm_lazy_list")
            .performScrollToNode(hasTestTag("vlsm_add_button"))
        composeTestRule.onNodeWithTag("vlsm_name_input").performTextInput("VoIP")
        composeTestRule.onNodeWithTag("vlsm_hosts_input").performTextInput("10")
        composeTestRule.onNodeWithTag("vlsm_add_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("vlsm_lazy_list")
            .performScrollToNode(hasText("Requirements (4)"))
        composeTestRule.onNodeWithText("Requirements (4)").assertIsDisplayed()

        // Navigate to Learn & Quiz
        composeTestRule.onNodeWithTag("nav_tab_learn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("The Magic Number Shortcut").assertIsDisplayed()

        // Switch to Practice Quiz and answer a question
        composeTestRule.onNodeWithTag("subtab_quiz").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quiz_question_prompt").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quiz_lazy_list")
            .performScrollToNode(hasTestTag("quiz_option_0"))
        composeTestRule.onNodeWithTag("quiz_option_0").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quiz_lazy_list")
            .performScrollToNode(hasTestTag("quiz_check_button"))
        composeTestRule.onNodeWithTag("quiz_check_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quiz_lazy_list")
            .performScrollToNode(hasTestTag("quiz_explanation_card"))
        composeTestRule.onNodeWithTag("quiz_explanation_card").assertIsDisplayed()
    }

    @Test
    fun calculatorScreen_switchesToIpv6ModeAndComputesPrefix() {
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mode_ipv6").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("ipv6_address_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ipv6_prefix_badge").assertTextContains("/64")

        composeTestRule.onNodeWithTag("ipv6_preset_2001_db8__1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("ipv6_prefix_badge").assertTextContains("/48")

        composeTestRule.onNodeWithTag("ipv6_lazy_list")
            .performScrollToNode(hasText("2001:0db8:0000:ffff:ffff:ffff:ffff:ffff"))
        composeTestRule.onNodeWithText("2001:0db8:0000:ffff:ffff:ffff:ffff:ffff").assertIsDisplayed()

        // Switch to Learn & Quiz and filter Quiz by IPv6 topic
        composeTestRule.onNodeWithTag("nav_tab_learn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("subtab_quiz").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("IPv6").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quiz_question_prompt").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quiz_lazy_list")
            .performScrollToNode(hasTestTag("quiz_option_0"))
        composeTestRule.onNodeWithTag("quiz_option_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quiz_lazy_list")
            .performScrollToNode(hasTestTag("quiz_check_button"))
        composeTestRule.onNodeWithTag("quiz_check_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quiz_lazy_list")
            .performScrollToNode(hasTestTag("quiz_explanation_card"))
        composeTestRule.onNodeWithTag("quiz_explanation_card").assertIsDisplayed()
    }

    @Test
    fun proFeatures_unlockViaDebugPreviewAndExerciseProFlows() {
        composeTestRule.waitForIdle()

        // Gate check: Summarize shows lock card when Pro is locked
        composeTestRule.onNodeWithTag("mode_summarize").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("unlock_summarizer_button").assertIsDisplayed()

        // Open Pro upgrade sheet from top bar and enable Debug Preview
        composeTestRule.onNodeWithTag("pro_upgrade_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pro_purchase_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("debug_pro_preview_switch")
            .performScrollTo()
            .performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("pro_sheet_close_button")).fetchSemanticsNodes().isNotEmpty() &&
                runCatching {
                    composeTestRule.onNodeWithTag("debug_pro_preview_switch").assertIsOn()
                    true
                }.getOrDefault(false)
        }

        // Dismiss sheet via Close button
        composeTestRule.onNodeWithTag("pro_sheet_close_button").performClick()
        composeTestRule.waitForIdle()

        // Route Summarizer is now unlocked (wait for DataStore Flow emission) and displays 192.168.0.0/22
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("route_summary_lazy_list")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("route_summary_lazy_list")
            .performScrollToNode(hasTestTag("route_summary_result_cidr"))
        composeTestRule.onNodeWithTag("route_summary_result_cidr").assertTextContains("192.168.0.0/22")

        // Check Timed Mock Exam
        composeTestRule.onNodeWithTag("nav_tab_learn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("subtab_mock_exam").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mock_exam_setup_list")
            .performScrollToNode(hasTestTag("start_mock_exam_button"))
        composeTestRule.onNodeWithTag("start_mock_exam_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("mock_exam_running_list")).fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("mock_exam_running_list")
            .performScrollToNode(hasTestTag("exam_question_prompt"))
        composeTestRule.onNodeWithTag("exam_question_prompt").assertIsDisplayed()
        for (step in 0 until 9) {
            composeTestRule.onNodeWithTag("mock_exam_running_list")
                .performScrollToNode(hasTestTag("exam_option_0"))
            composeTestRule.onNodeWithTag("exam_option_0").performClick()
            composeTestRule.onNodeWithTag("mock_exam_running_list")
                .performScrollToNode(hasTestTag("exam_next_button"))
            composeTestRule.onNodeWithTag("exam_next_button").performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithTag("mock_exam_running_list")
            .performScrollToNode(hasTestTag("exam_submit_button"))
        composeTestRule.onNodeWithTag("exam_submit_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mock_exam_results_list").assertIsDisplayed()

        // Check VLSM Pro Tools (export & save)
        composeTestRule.onNodeWithTag("nav_tab_vlsm").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlsm_lazy_list")
            .performScrollToNode(hasTestTag("vlsm_export_preview"))
        composeTestRule.onNodeWithTag("vlsm_export_preview").assertIsDisplayed()

        composeTestRule.onNodeWithTag("vlsm_lazy_list")
            .performScrollToNode(hasTestTag("vlsm_export_csv"))
        composeTestRule.onNodeWithTag("vlsm_export_csv").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("vlsm_lazy_list")
            .performScrollToNode(hasTestTag("vlsm_save_plan_button"))
        composeTestRule.onNodeWithTag("vlsm_save_plan_button").performClick()
        composeTestRule.waitForIdle()
    }
}
