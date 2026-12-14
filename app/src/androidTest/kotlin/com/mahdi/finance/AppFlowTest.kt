package com.mahdi.finance

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mahdi.finance.security.LockState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end on a device: first-run setup (PIN → Argon2id → Keystore → SQLCipher → seed),
 * Home, navigation, lock (database closed) and unlock with the PIN.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun app() = rule.activity.application as MahdiApp

    private fun waitFor(text: String, timeoutMs: Long = 120_000) =
        rule.waitUntilAtLeastOneExists(hasText(text), timeoutMs)

    private fun enterPin(d: String) = repeat(6) { rule.onNodeWithText(d).performClick() }

    @After
    fun lock() {
        rule.runOnUiThread { app().session.lock() }
    }

    @Test
    fun setupNavigateLockAndUnlock() {
        if (app().session.state.value == LockState.NEEDS_SETUP) {
            waitFor("Next")
            rule.onNodeWithText("Next").performClick()
            enterPin("1")
            enterPin("1")
        } else if (app().session.state.value == LockState.LOCKED) {
            enterPin("1")
        }
        waitFor("Net worth")
        assertEquals(LockState.UNLOCKED, app().session.state.value)

        rule.onNodeWithText("More").performClick()
        waitFor("Money", 10_000) // a group title that only the More screen shows
        rule.waitForIdle()
        rule.onNodeWithText("Accounts").performClick()
        waitFor("Cash on Hand — IQD", 10_000)
        rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }

        waitFor("Money", 10_000)
        rule.waitForIdle()
        rule.onNode(hasScrollAction()).performScrollToNode(hasText("Lock now"))
        rule.onNodeWithText("Lock now").performClick()
        rule.waitUntil(10_000) { app().session.state.value == LockState.LOCKED }

        enterPin("1")
        waitFor("Net worth")
        assertEquals(LockState.UNLOCKED, app().session.state.value)
    }
}
