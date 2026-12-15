package com.mahdi.finance

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.printToString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mahdi.finance.security.LockState
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End to end on a device: first run without a PIN (device-bound key → SQLCipher → seed), the
 * four destinations, the app lock turned on (Argon2id PIN wrap), locked and unlocked with the
 * PIN, and turned off again, after which the book reopens without asking.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class AppFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun app() = rule.activity.application as MahdiApp

    private fun screen() = runCatching { rule.onRoot(useUnmergedTree = true).printToString() }.getOrElse { "(no tree: $it)" }

    private fun waitTag(tag: String, timeoutMs: Long = 20_000) = try {
        rule.waitUntilAtLeastOneExists(hasTestTag(tag), timeoutMs)
    } catch (e: ComposeTimeoutException) {
        throw AssertionError("'$tag' not shown. Screen:\n" + screen(), e)
    }

    /** Lazy lists compose only what is on screen: scroll each one until [tag] is composed. */
    private fun reveal(tag: String) {
        if (rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()) return
        val lists = rule.onAllNodes(hasScrollToNodeAction())
        for (i in lists.fetchSemanticsNodes().indices) {
            if (runCatching { lists[i].performScrollToNode(hasTestTag(tag)) }.isSuccess) return
        }
    }

    /**
     * Waits for [tag], scrolling lazy lists to it. For results of key derivation (Argon2id),
     * whose time on a shared CI emulator varies several-fold between runs.
     */
    private fun waitShown(tag: String, timeoutMs: Long) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            rule.waitForIdle()
            reveal(tag)
            if (rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(500)
        }
        throw AssertionError("'$tag' not shown after ${timeoutMs / 1000} s. Screen:\n" + screen())
    }

    private fun tap(tag: String) {
        rule.waitForIdle()
        reveal(tag)
        waitTag(tag)
        rule.waitForIdle()
        val n = rule.onNodeWithTag(tag)
        runCatching { n.performScrollTo() }
        n.performClick()
    }

    /** Taps [tag] until [expect] shows (a tap during a screen transition can be lost). */
    private fun open(tag: String, expect: String) {
        repeat(3) { attempt ->
            tap(tag)
            try {
                rule.waitUntilAtLeastOneExists(hasTestTag(expect), 15_000)
                return
            } catch (e: ComposeTimeoutException) {
                if (attempt == 2) throw AssertionError("'$expect' not shown after tapping '$tag'. Screen:\n" + screen(), e)
            }
        }
    }

    private fun pin(d: Char) = repeat(6) {
        rule.waitForIdle()
        rule.onNodeWithTag("pin_$d").performClick()
    }

    @After
    fun lock() {
        rule.runOnUiThread { app().session.lock() }
    }

    @Test
    fun setupNavigateAndOptionalLock() {
        val session = app().session
        when (session.state.value) {
            LockState.NEEDS_SETUP -> tap("setup_start")
            LockState.LOCKED -> if (session.vault.isLockEnabled) pin('1')
            LockState.UNLOCKED -> Unit
        }
        waitTag("available", 120_000)
        assertEquals(LockState.UNLOCKED, session.state.value)
        assertFalse("the app lock is off by default", session.vault.isLockEnabled)

        open("nav_plan", "planning")
        open("nav_activity", "activity")
        open("nav_wealth", "wealth")
        open("nav_home", "available")

        open("open_more", "more")
        tap("more_accounts")
        try {
            rule.waitUntilAtLeastOneExists(hasText("Cash on Hand", substring = true), 15_000)
        } catch (e: ComposeTimeoutException) {
            throw AssertionError("accounts list not shown. Screen:\n" + screen(), e)
        }
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        waitTag("more")

        // Turn the lock on: new PIN, then confirm.
        open("more_security", "security")
        open("sw_lock", "pin_flow")
        pin('1')
        pin('1')
        rule.waitUntil(60_000) { session.vault.isLockEnabled }
        waitShown("change_pin", 90_000)

        // Locked: the PIN is asked for and opens the book.
        rule.runOnUiThread { session.lock() }
        waitTag("lock", 20_000)
        pin('1')
        rule.waitUntil(60_000) { session.state.value == LockState.UNLOCKED }
        waitTag("available")

        // Turn it off again with the current PIN.
        open("open_more", "more")
        open("more_security", "security")
        open("sw_lock", "pin_flow")
        pin('1')
        rule.waitUntil(60_000) { !session.vault.isLockEnabled }

        // Off: locking (as the timeout would) reopens the book straight away, no PIN.
        rule.runOnUiThread { session.lock() }
        rule.waitUntil(60_000) { session.state.value == LockState.UNLOCKED }
        waitTag("available")
        assertTrue(session.isUnlocked)
    }
}
