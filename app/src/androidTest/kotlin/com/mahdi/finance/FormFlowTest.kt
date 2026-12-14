package com.mahdi.finance

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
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
 * The entry forms driven through the UI: Quick Add → form → pickers → Save, for income, expense
 * and transfer. The posted result is then read back from the ledger: the balances move by
 * exactly the amounts typed, and the trial balance stays zero.
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FormFlowTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun app() = rule.activity.application as MahdiApp

    private fun waitFor(text: String, timeoutMs: Long = 120_000) =
        rule.waitUntilAtLeastOneExists(hasText(text), timeoutMs)

    private fun enterPin(d: String) = repeat(6) { rule.onNodeWithText(d).performClick() }

    /** A node whose only text is [label]: a Quick Add tile, not a card that also mentions it. */
    private fun exactly(label: String) = SemanticsMatcher("text is exactly '$label'") {
        it.config.getOrNull(SemanticsProperties.Text)?.map { t -> t.text } == listOf(label)
    }

    @After
    fun lock() {
        rule.runOnUiThread { app().session.lock() }
    }

    private fun unlock() {
        when (app().session.state.value) {
            LockState.NEEDS_SETUP -> {
                waitFor("Next")
                rule.onNodeWithText("Next").performClick()
                enterPin("1")
                enterPin("1")
            }
            LockState.LOCKED -> enterPin("1")
            LockState.UNLOCKED -> Unit
        }
        waitFor("Net worth")
    }

    private fun balance(name: String): Long = runBlocking {
        val db = app().session.requireDb()
        val all = db.accounts().allNow()
        val id = (all.firstOrNull { it.nameEn == name } ?: error("no account '$name'; accounts: ${all.map { it.nameEn }}")).id
        db.ledger().balancesNow().firstOrNull { it.accountId == id }?.amount ?: 0L
    }

    private fun openForm(tile: String) = step("open the $tile form") {
        rule.waitForIdle()
        rule.onAllNodesWithText("Add").onFirst().performClick()
        rule.waitUntilAtLeastOneExists(exactly(tile) and hasClickAction(), 10_000)
        rule.onNode(exactly(tile) and hasClickAction()).performClick()
        rule.waitUntilAtLeastOneExists(hasSetTextAction() and hasText("Amount (IQD)", substring = true), 10_000)
    }

    private fun typeAmount(text: String) = step("type $text") {
        rule.onNode(hasSetTextAction() and hasText("Amount (IQD)", substring = true)).performTextInput(text)
        rule.waitUntilAtLeastOneExists(hasSetTextAction() and hasText(text), 5_000)
    }

    /** Every window (screen, dialogs, sheets) and the ledger balances, for a failure message. */
    private fun dump(): String {
        val screen = runCatching { rule.onAllNodes(isRoot()).printToString(maxDepth = Int.MAX_VALUE) }.getOrElse { "(no tree: $it)" }
        val ledger = runBlocking {
            val db = app().session.requireDb()
            val names = db.accounts().allNow().associate { it.id to it.nameEn }
            db.ledger().balancesNow().joinToString("\n") { "${names[it.accountId]}: ${it.amount}" }
        }
        return "Balances:\n$ledger\nScreen:\n$screen"
    }

    private fun step(what: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            throw AssertionError("$what failed.\n" + dump(), e)
        }
    }

    private fun pick(field: String, item: String) = step("pick '$item' in '$field'") {
        rule.onAllNodesWithText(field).onFirst().performClick()
        val choice = hasText(item) and hasAnyAncestor(isDialog())
        rule.waitUntilAtLeastOneExists(choice, 5_000)
        rule.onNode(choice).performClick()
        rule.waitUntil(5_000) { rule.onAllNodes(isDialog()).fetchSemanticsNodes().isEmpty() }
        rule.waitUntilAtLeastOneExists(hasText(item) and !hasAnyAncestor(isDialog()), 5_000) // the field shows it
    }

    /**
     * Taps Save once the keyboard is down: a tap while the keyboard slides back in (focus returns
     * to the amount field after a picker closes) can land on a moving layout. A tap is repeated
     * only while nothing was posted and the form is still open, so nothing can post twice.
     */
    private fun save(what: String, expect: () -> Boolean) = step("save $what") {
        for (attempt in 1..3) {
            closeSoftKeyboard()
            rule.waitForIdle()
            rule.onNodeWithText("Save").performScrollTo().performClick()
            val posted = runCatching { rule.waitUntil(8_000) { expect() } }.isSuccess
            if (posted) break
            check(attempt < 3) { "nothing posted after 3 taps" }
            check(rule.onAllNodesWithText("Save").fetchSemanticsNodes().isNotEmpty()) { "form closed without posting" }
        }
        waitFor("Net worth", 15_000) // the form closed
    }

    private fun trialBalance() = DbState.of(app().session).getLong("trial_balance")

    @Test
    fun incomeExpenseAndTransferThroughTheForms() {
        unlock()
        val cash = "Cash on Hand — IQD"
        val db = app().session.requireDb()
        val expenseName = runBlocking {
            db.accounts().allNow().first { it.type == "EXPENSE" && !it.isPlaceholder && !it.archived && it.code !in setOf("5910", "5930", "5940", "5950") }.nameEn
        }
        // A user account is named "<template> — <label>"; take the stored name as the UI shows it.
        val bank = runBlocking {
            val label = "Form Test Bank"
            val existing = db.accounts().allNow().firstOrNull { it.nameEn.endsWith(" — $label") }
            existing?.nameEn ?: run {
                val id = app().session.ledger().createAccount(Template.BANK, label, "IQD", 0, null)
                db.accounts().allNow().first { it.id == id }.nameEn
            }
        }

        val cash0 = balance(cash)
        openForm("Income")
        typeAmount("250000")
        pick("Category", "Business and Freelance Income")
        pick("Received into", cash)
        save("income") { balance(cash) == cash0 + 250_000 }

        openForm("Expense")
        typeAmount("40000")
        pick("Category", expenseName)
        pick("Paid from", cash)
        save("expense") { balance(cash) == cash0 + 210_000 }

        val bank0 = balance(bank)
        openForm("Transfer")
        typeAmount("10000")
        pick("From account", cash)
        pick("To account", bank)
        save("transfer") { balance(bank) == bank0 + 10_000 }

        assertEquals(cash0 + 200_000, balance(cash))
        assertEquals(0L, trialBalance())
    }
}
