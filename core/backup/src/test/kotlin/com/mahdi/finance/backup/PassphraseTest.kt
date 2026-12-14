package com.mahdi.finance.backup

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

class PassphraseTest {
    @Test
    fun wordListIsPinnedAndUnique() {
        // TBK-23: 7,776 unique entries and the pinned SHA-256.
        val bytes = javaClass.getResourceAsStream("/com/mahdi/finance/backup/eff_large_wordlist.txt")!!.readBytes()
        val hex = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        assertEquals(WordList.SHA256, hex)
        assertEquals(7_776, WordList.words.size)
        assertEquals(7_776, WordList.words.toSet().size)
        assertTrue(WordList.words.all { w -> w.isNotEmpty() && w.all { it in 'a'..'z' || it == '-' } })
        assertEquals(77.55, 6 * ln(7_776.0) / ln(2.0), 0.005)
    }

    @Test
    fun generatorIsUniform() {
        // TBK-23: 10^6 draws, chi-square with 7,775 degrees of freedom at alpha = 0.001.
        val rnd = SecureRandom.getInstance("SHA1PRNG").apply { setSeed(20261214L) }
        val n = 1_000_000
        val k = WordList.SIZE
        val counts = IntArray(k)
        repeat(n) { counts[Passphrase.wordIndex(rnd)]++ }
        val expected = n.toDouble() / k
        val chi2 = counts.sumOf { (it - expected).pow(2) / expected }
        val dof = (k - 1).toDouble()
        val z999 = 3.090232306167813
        val critical = dof * (1 - 2 / (9 * dof) + z999 * sqrt(2 / (9 * dof))).pow(3) // Wilson–Hilferty
        assertTrue(chi2 < critical, "chi2=$chi2 critical=$critical")
        assertTrue(counts.all { it > 0 })
    }

    @Test
    fun generatesExactlySixListedWords() {
        val rnd = SecureRandom()
        repeat(1_000) {
            val p = Passphrase.generate(rnd)
            assertEquals(6, p.size)
            assertTrue(p.all { it in WordList.words })
        }
    }

    @Test
    fun normalizationToleratesCaseAndSpacing() {
        val canonical = Passphrase.normalize("abacus zoom dove")
        assertArrayEquals(canonical, Passphrase.normalize("  Abacus\tZOOM   dove\n"))
        assertArrayEquals("كلمة سر".toByteArray(), Passphrase.normalize(" كلمة   سر "))
    }

    @Test
    fun customPassphraseRules() {
        assertEquals(Passphrase.Issue.TOO_SHORT, Passphrase.checkCustom("short phrase"))
        assertEquals(Passphrase.Issue.DIGITS_ONLY, Passphrase.checkCustom("12345 67890 12345 67890"))
        assertEquals(Passphrase.Issue.DIGITS_ONLY, Passphrase.checkCustom("٣٨٤٧٢٩١٠٥٦٣٨٤٧٢٩١٠٥٦"))
        assertEquals(Passphrase.Issue.LOW_VARIETY, Passphrase.checkCustom("aaaa bbbb aaaa bbbb aaaa"))
        assertEquals(Passphrase.Issue.PATTERN, Passphrase.checkCustom("abcdefghijklmnopqrstuvwxyz"))
        assertEquals(Passphrase.Issue.PATTERN, Passphrase.checkCustom("zyxwvutsrqponmlkjihgfedcba"))
        assertEquals(Passphrase.Issue.PATTERN, Passphrase.checkCustom("QWERTYUIOP asdfghjkl zxcvbnm"))
        assertEquals(Passphrase.Issue.COMMON, Passphrase.checkCustom("worldwrestlingentertaiment"))
        assertEquals(Passphrase.Issue.COMMON, Passphrase.checkCustom("World Wrestling Entertaiment"))
        assertNull(Passphrase.checkCustom("river lantern copper nine"))
        assertNull(Passphrase.checkCustom("my cat sleeps on the warm modem"))
    }

    @Test
    fun commonPasswordListIsPinnedAndNormalized() {
        val raw = javaClass.getResourceAsStream("/com/mahdi/finance/backup/common_long_passwords.txt")!!
            .use { it.readBytes() }.toString(Charsets.UTF_8).split('\n').filter { it.isNotEmpty() }
        assertEquals(CommonPasswords.SIZE, raw.size)
        assertEquals(raw.toSet(), CommonPasswords.entries) // every shipped line is already normalized here
        assertTrue(raw.all { it.codePointCount(0, it.length) >= Passphrase.MIN_CUSTOM_LENGTH })
    }
}
