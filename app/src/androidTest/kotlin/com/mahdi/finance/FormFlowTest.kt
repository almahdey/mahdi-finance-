package com.mahdi.finance

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mahdi.finance.ledger.ChartOfAccounts.Template
import com.mahdi.finance.security.LockState
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Recording through the UI as a person does it: Quick Add (amount on the keypad, one category
 * tile, the account, save) for income, expense and transfer; then the expense is edited through
 * its detail sheet and the full form, deleted, and brought back with Undo. After every step the
 * ledger is read back: balances move by exactly the amounts typed and the trial balance stays zero.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FormFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun app() = rule.activity.application as MahdiApp

    private fun tagStarts(prefix: String) = SemanticsMatcher("test tag starts with '$prefix'") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

    @After
    fun lock() {
        rule.runOnUiThread { app().session.lock() }
    }

    /** Every window and the ledger balances, for a failure message. */
    private fun dump(): String {
        val screen = runCatching { rule.onAllNodes(isRoot()).printToString(maxDepth = Int.MAX_VALUE) }.getOrElse { "(no tree: $it)" }
        val ledger = runCatching {
            runBlocking {
                val db = app().session.requireDb()
                val names = db.accounts().allNow().associate { it.id to it.nameEn }
                db.ledger().balancesNow().joinToString("\n") { "${names[it.accountId]}: ${it.amount}" }
            }
        }.getOrElse { "(locked)" }
        return "Balances:\n$ledger\nScreen:\n$screen"
    }

    private fun step(what: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            // The cause first: CI prints only the head of a failure message.
            throw AssertionError("$what failed: ${e::class.simpleName}: ${e.message?.lineSequence()?.take(6)?.joinToString(" | ")}\n" + dump(), e)
        }
    }

    private fun waitTag(tag: String, timeoutMs: Long = 15_000) = rule.waitUntilAtLeastOneExists(hasTestTag(tag), timeoutMs)

    /** Lazy lists compose only what is on screen: scroll each one until [tag] is composed. */
    private fun reveal(tag: String) {
        if (rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()) return
        val lists = rule.onAllNodes(hasScrollToNodeAction())
        for (i in lists.fetchSemanticsNodes().indices) {
            if (runCatching { lists[i].performScrollToNode(hasTestTag(tag)) }.isSuccess) return
        }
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

    private fun open() {
        val session = app().session
        when (session.state.value) {
            LockState.NEEDS_SETUP -> tap("setup_start")
            LockState.LOCKED -> if (session.vault.isLockEnabled) repeat(6) { tap("pin_1") }
            LockState.UNLOCKED -> Unit
        }
        waitTag("available", 120_000)
    }

    private fun balance(id: Long): Long = runBlocking {
        app().session.requireDb().ledger().balancesNow().firstOrNull { it.accountId == id }?.amount ?: 0L
    }

    private fun trialBalance() = DbState.of(app().session).getLong("trial_balance")

    private fun keypad(digits: String) = digits.forEach { tap("key_$it") }

    private fun pickAccount(chip: String, id: Long) {
        tap(chip)
        tap("pick_account_$id")
        rule.waitUntil(5_000) { rule.onAllNodes(hasTestTag("pick_account_$id")).fetchSemanticsNodes().isEmpty() }
    }

    /** Saves once; a tap is repeated only while nothing posted and Quick Add is still open. */
    private fun saveQuick(what: String, expect: () -> Boolean) = step("save $what") {
        for (attempt in 1..3) {
            tap("qa_save")
            if (runCatching { rule.waitUntil(8_000) { expect() } }.isSuccess) break
            check(attempt < 3) { "nothing posted after 3 taps" }
            check(rule.onAllNodes(hasTestTag("quick_add")).fetchSemanticsNodes().isNotEmpty()) { "Quick Add closed without posting" }
        }
        rule.waitUntil(10_000) { rule.onAllNodes(hasTestTag("quick_add")).fetchSemanticsNodes().isEmpty() }
    }

    private fun quick(mode: String, amount: String) {
        tap("nav_add")
        waitTag("quick_add")
        tap("qa_mode_$mode")
        keypad(amount)
    }

    /** The first category tile shown (recents first), as a person would tap it. */
    private fun firstCategory() {
        waitTag("qa_categories")
        rule.onAllNodes(tagStarts("qa_cat_")).onFirst().performScrollTo().performClick()
    }

    private fun row(amount: String) = hasTestTag("txn_row") and hasText(amount, substring = true)

    @Test
    fun quickAddEditDeleteAndUndo() {
        open()
        val db = app().session.requireDb()
        val cash = runBlocking { db.accounts().allNow().first { it.subtype == "CASH" && it.currencyCode == "IQD" && !it.archived }.id }
        val bank = runBlocking {
            val label = "Form Test Bank"
            db.accounts().allNow().firstOrNull { it.nameEn.endsWith(" — $label") }?.id
                ?: app().session.ledger().createAccount(Template.BANK, label, "IQD", 0, null)
        }
        val cash0 = balance(cash)
        val bank0 = balance(bank)

        step("income through Quick Add") {
            quick("income", "250000")
            firstCategory()
            pickAccount("qa_account", cash)
        }
        saveQuick("income") { balance(cash) == cash0 + 250_000 }

        step("expense through Quick Add") {
            quick("expense", "40000")
            firstCategory()
            pickAccount("qa_account", cash)
        }
        saveQuick("expense") { balance(cash) == cash0 + 210_000 }

        step("transfer through Quick Add") {
            quick("transfer", "10000")
            pickAccount("qa_account", cash)
            pickAccount("qa_account2", bank)
        }
        saveQuick("transfer") { balance(bank) == bank0 + 10_000 }
        assertEquals(cash0 + 200_000, balance(cash))
        assertEquals(0L, trialBalance())

        // Edit the expense: Activity → detail → Edit → the full form → Save.
        step("edit the expense") {
            tap("nav_activity")
            rule.waitUntilAtLeastOneExists(row("40,000"), 15_000)
            rule.onNode(row("40,000")).performScrollTo().performClick()
            tap("detail_edit")
            val field = hasSetTextAction() and hasText("(IQD)", substring = true)
            rule.waitUntilAtLeastOneExists(field, 15_000)
            rule.onAllNodes(field).onFirst().performTextReplacement("45000")
            for (attempt in 1..3) {
                closeSoftKeyboard()
                rule.waitForIdle()
                rule.onNodeWithText("Save").performScrollTo().performClick()
                if (runCatching { rule.waitUntil(8_000) { balance(cash) == cash0 + 195_000 } }.isSuccess) break
                check(attempt < 3) { "edit not posted after 3 taps" }
            }
            waitTag("activity")
        }

        // Delete it (asked once), then Undo brings the same transaction back.
        step("delete and undo") {
            rule.waitUntilAtLeastOneExists(row("45,000"), 15_000)
            rule.onNode(row("45,000")).performScrollTo().performClick()
            tap("detail_delete")
            tap("delete_yes")
            rule.waitUntil(10_000) { balance(cash) == cash0 + 240_000 }
            tap("undo_action")
            rule.waitUntil(10_000) { balance(cash) == cash0 + 195_000 }
        }

        assertEquals(bank0 + 10_000, balance(bank))
        assertEquals(0L, trialBalance())
    }
}
