package com.mahdi.finance

import android.app.LocaleManager
import android.graphics.Bitmap
import android.os.LocaleList
import android.os.ParcelFileDescriptor
import android.view.WindowManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mahdi.finance.security.LockState
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/**
 * Screenshots of the real app for review: a fresh install (setup), then a six-month demo book
 * ([DemoBook]) through every primary screen. Runs only with the instrumentation argument
 * tour=ar or tour=en; CI clears the app between the two languages. Pictures go to
 * /data/local/tmp/screens through the shell user. The window's FLAG_SECURE is cleared for this
 * run only (the app sets it on every launch).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ScreenshotTour {
    @get:Rule
    val rule = createEmptyComposeRule()

    private val app: MahdiApp = ApplicationProvider.getApplicationContext()
    private val lang = InstrumentationRegistry.getArguments().getString("tour")
    private val dir = "/data/local/tmp/screens"
    private var n = 0

    private fun shell(cmd: String) {
        val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(cmd)
        ParcelFileDescriptor.AutoCloseInputStream(pfd).use { it.readBytes() }
    }

    private fun shellWrite(path: String, bytes: ByteArray) {
        val (out, input) = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommandRw("dd of=$path")
        ParcelFileDescriptor.AutoCloseOutputStream(input).use { it.write(bytes) }
        ParcelFileDescriptor.AutoCloseInputStream(out).use { it.readBytes() }
    }

    private fun waitTag(tag: String, timeoutMs: Long = 20_000) = try {
        rule.waitUntilAtLeastOneExists(hasTestTag(tag), timeoutMs)
    } catch (e: ComposeTimeoutException) {
        throw AssertionError("'$tag' not shown", e)
    }

    private fun tap(tag: String) {
        waitTag(tag)
        rule.waitForIdle()
        val node = rule.onAllNodes(hasTestTag(tag)).onFirst()
        runCatching { node.performScrollTo() }
        node.performClick()
        rule.waitForIdle()
    }

    private fun shot(name: String) {
        rule.waitForIdle()
        Thread.sleep(700)
        val bmp: Bitmap = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ?: error("no screenshot for $name")
        val png = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
        n += 1
        shellWrite("$dir/$lang-${n.toString().padStart(2, '0')}-$name.png", png)
    }

    private fun scrollTo(list: String, target: String) {
        waitTag(list)
        runCatching { rule.onNodeWithTag(list).performScrollToNode(hasTestTag(target)) }
    }

    private fun back(sc: ActivityScenario<MainActivity>) {
        sc.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
    }

    @Test
    fun tour() {
        assumeTrue(lang == "ar" || lang == "en")
        shell("mkdir -p $dir")
        app.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(lang)
        val session = app.session

        ActivityScenario.launch(MainActivity::class.java).use { sc ->
            sc.onActivity { it.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }

            if (session.state.value == LockState.NEEDS_SETUP) {
                waitTag("setup")
                shot("setup")
                tap("setup_start")
            }
            waitTag("available", 120_000)
            runBlocking { DemoBook.seed(session.ledger(), session.requireDb()) }
            rule.waitForIdle()
            // The dashboard is computed off the main thread after seeding: wait for its chart.
            waitTag("trajectory", 60_000)
            Thread.sleep(1500)

            shot("home")
            scrollTo("home", "flow_chart")
            shot("home-flow")
            scrollTo("home", "customize_home")
            shot("home-upcoming")

            tap("nav_add")
            waitTag("quick_add")
            "25000".forEach { tap("key_$it") }
            rule.onAllNodes(SemanticsMatcher("category tile") { it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("qa_cat_") == true })
                .onFirst().performScrollTo().performClick()
            shot("quick-expense")
            tap("qa_mode_work")
            "7.5".forEach { tap("key_$it") }
            shot("quick-work")
            tap("qa_mode_transfer")
            shot("quick-transfer")
            tap("qa_close")

            tap("nav_activity")
            waitTag("activity")
            shot("activity")
            tap("txn_row")
            waitTag("txn_detail")
            shot("detail")
            tap("sheet_close")

            tap("nav_plan")
            waitTag("planning")
            shot("planning")
            scrollTo("planning", "outlook")
            shot("planning-outlook")

            tap("nav_wealth")
            waitTag("wealth")
            shot("wealth")
            scrollTo("wealth", "debt_row")
            shot("wealth-holdings")

            tap("nav_home")
            waitTag("home")
            rule.onNodeWithTag("home").performScrollToIndex(0)
            tap("open_more")
            waitTag("more")
            shot("more")
            tap("more_settings")
            waitTag("settings")
            shot("settings")
            back(sc)
            tap("more_accounts")
            shot("accounts")
            back(sc)
            tap("more_security")
            waitTag("security")
            shot("security")

            // The optional lock, as it looks when someone turns it on.
            session.enableLock("111111".toByteArray())
            InstrumentationRegistry.getInstrumentation().runOnMainSync { session.lock() }
            waitTag("lock", 30_000)
            shot("lock")
            repeat(6) { tap("pin_1") }
            waitTag("available", 60_000)
        }
    }
}
