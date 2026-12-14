package com.mahdi.finance

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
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

    /** Taps [item] until [expect] shows (a tap during a screen transition can be lost). */
    private fun open(item: String, expect: String) {
        repeat(3) { attempt ->
            rule.waitForIdle()
            rule.onAllNodesWithText(item).onFirst().performClick()
            try {
                waitFor(expect, 15_000)
                return
            } catch (e: ComposeTimeoutException) {
                if (attempt == 2) {
                    throw AssertionError("'$expect' not shown after tapping '$item'. Screen:\n" + rule.onRoot(useUnmergedTree = true).printToString(), e)
                }
            }
        }
    }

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

        open("More", "Money") // a group title that only the More screen shows
        open("Accounts", "Cash on Hand — IQD")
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
