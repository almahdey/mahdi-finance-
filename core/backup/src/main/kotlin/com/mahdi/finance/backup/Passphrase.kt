package com.mahdi.finance.backup

import java.security.SecureRandom
import java.text.Normalizer
import java.util.Locale

/** The vendored EFF large word list (CC BY 3.0 US). Its SHA-256 is pinned and checked on load. */
object WordList {
    const val SIZE = 7_776
    const val SHA256 = "6d557f0693958fb5e650b68b5bee585eb82cf4da32965505c789e924743bc522"
    private const val RESOURCE = "/com/mahdi/finance/backup/eff_large_wordlist.txt"

    val words: List<String> by lazy {
        val bytes = WordList::class.java.getResourceAsStream(RESOURCE)?.use { it.readBytes() }
            ?: error("word list resource missing")
        check(sha256(bytes).hex() == SHA256) { "word list does not match its pinned SHA-256" }
        val list = bytes.toString(Charsets.US_ASCII).split('\n').filter { it.isNotEmpty() }
        check(list.size == SIZE && list.toSet().size == SIZE) { "word list must hold $SIZE unique words" }
        list
    }
}

/**
 * Long entries (at least 20 characters once normalized) of two public common-password lists
 * (SecLists, MIT; see COMMON_PASSWORDS_LICENSE.txt). Shorter entries cannot pass the length
 * rule, so they are not shipped. The file's SHA-256 is pinned and checked on load.
 */
object CommonPasswords {
    const val SIZE = 1_604
    const val SHA256 = "009b9d4b627931313e8a21d4356d1e530da2146b559b0e045a058758b2902e35"
    private const val RESOURCE = "/com/mahdi/finance/backup/common_long_passwords.txt"

    val entries: Set<String> by lazy {
        val bytes = CommonPasswords::class.java.getResourceAsStream(RESOURCE)?.use { it.readBytes() }
            ?: error("common-password list resource missing")
        check(sha256(bytes).hex() == SHA256) { "common-password list does not match its pinned SHA-256" }
        val set = bytes.toString(Charsets.UTF_8).split('\n').filter { it.isNotEmpty() }
            .map { Passphrase.normalize(it).toString(Charsets.UTF_8) }.toSet()
        check(set.size == SIZE) { "common-password list must hold $SIZE entries" }
        set
    }
}

object Passphrase {
    const val WORDS = 6
    const val MIN_CUSTOM_LENGTH = 20

    /** Identifier stored in the slot, so a later version can still reproduce the exact bytes. */
    const val NORMALIZATION = "nfkc-ws-lower-v1"

    /**
     * NFKC, trim, collapse every whitespace run to one space, lower-case (root locale).
     * Case folding keeps a generated passphrase usable when a keyboard auto-capitalises it;
     * it costs a custom passphrase at most one bit per cased letter.
     */
    fun normalize(input: CharSequence): ByteArray {
        val nfkc = Normalizer.normalize(input, Normalizer.Form.NFKC)
        val collapsed = nfkc.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        return collapsed.lowercase(Locale.ROOT).toByteArray(Charsets.UTF_8)
    }

    /** Uniform index in [0, 7776) by rejection sampling on 13 random bits (no modulo bias). */
    fun wordIndex(random: SecureRandom): Int {
        while (true) {
            val x = random.nextInt() ushr 19 // 13 bits: 0..8191
            if (x < WordList.SIZE) return x
        }
    }

    fun generate(random: SecureRandom = SecureRandom()): List<String> = List(WORDS) { WordList.words[wordIndex(random)] }

    enum class Issue { TOO_SHORT, DIGITS_ONLY, LOW_VARIETY, PATTERN, COMMON }

    /** Alphabet, digit and keyboard runs; a passphrase that is a stretch of one is rejected. */
    private val RUNS = listOf(
        "abcdefghijklmnopqrstuvwxyz",
        "0123456789",
        "1234567890qwertyuiopasdfghjklzxcvbnm",
        "1qaz2wsx3edc4rfv5tgb6yhn7ujm8ik9ol0p",
        "qazwsxedcrfvtgbyhnujmikolp",
    )

    private fun isRun(compact: String): Boolean = RUNS.any { run ->
        val forward = run.repeat(compact.length / run.length + 2)
        compact in forward || compact in forward.reversed()
    }

    /**
     * Minimum rules for a user-chosen passphrase. Passing them is never treated as proof of
     * strength; the UI labels custom passphrases "strength not verifiable".
     */
    fun checkCustom(input: CharSequence): Issue? {
        val text = normalize(input).toString(Charsets.UTF_8)
        val codePoints = text.codePoints().toArray()
        val compact = text.replace(" ", "")
        return when {
            codePoints.size < MIN_CUSTOM_LENGTH -> Issue.TOO_SHORT
            compact.codePoints().allMatch { Character.isDigit(it) } -> Issue.DIGITS_ONLY
            codePoints.toSet().size < 8 -> Issue.LOW_VARIETY
            isRun(compact) -> Issue.PATTERN
            text in CommonPasswords.entries || compact in CommonPasswords.entries -> Issue.COMMON
            else -> null
        }
    }
}

/** KDF parameters of a passphrase slot (`14_…` §8.4). */
data class KdfParams(val memoryKiB: Int, val iterations: Int, val parallelism: Int) {
    init {
        require(parallelism == 1) { "parallelism is fixed at 1" }
        require(memoryKiB in 8..4 * 1024 * 1024 && iterations in 1..64)
    }

    companion object {
        /** 256 MiB, t = 4, p = 1. Benchmark rule: t may be tuned, never below 3; m is never lowered. */
        val DEFAULT = KdfParams(262_144, 4, 1)
    }
}

object PassphraseSlot {
    const val METHOD = "passphrase"
    const val KDF = "argon2id"
    const val ARGON2_VERSION = 0x13

    private fun aad(p: KdfParams, salt: ByteArray) =
        "MFBK/slot/$METHOD/$KDF/v$ARGON2_VERSION/m${p.memoryKiB}/t${p.iterations}/p${p.parallelism}/".toByteArray() + salt

    /** Wraps the book master key under a key derived from [passphrase]. Slow by design. */
    fun create(
        passphrase: CharSequence,
        bmk: ByteArray,
        params: KdfParams = KdfParams.DEFAULT,
        kdf: Argon2id = BouncyCastleArgon2id,
        random: SecureRandom = SecureRandom(),
    ): Slot {
        require(bmk.size == Gcm.KEY)
        val salt = random.bytes(16)
        val kek = kdf.derive(Passphrase.normalize(passphrase), salt, params.memoryKiB, params.iterations, params.parallelism, Gcm.KEY)
        val nonce = random.bytes(Gcm.NONCE)
        val sealed = Gcm.seal(kek, nonce, bmk, aad(params, salt))
        kek.fill(0)
        return Slot(METHOD, KDF, ARGON2_VERSION, params.memoryKiB, params.iterations, params.parallelism, salt.b64(), Passphrase.NORMALIZATION, Sealed(nonce.b64(), sealed.b64()))
    }

    /** The book master key, or [BackupException] WRONG_PASSPHRASE (also raised if the slot was altered). */
    fun open(slot: Slot, passphrase: CharSequence, kdf: Argon2id = BouncyCastleArgon2id): ByteArray {
        if (slot.method != METHOD || slot.kdf != KDF || slot.version != ARGON2_VERSION || slot.norm != Passphrase.NORMALIZATION) {
            throw BackupException(BackupError.UNSUPPORTED_SLOT)
        }
        val params = try {
            KdfParams(slot.memoryKiB, slot.iterations, slot.parallelism)
        } catch (_: IllegalArgumentException) {
            throw BackupException(BackupError.UNSUPPORTED_SLOT)
        }
        val salt = slot.salt.decodeB64()
        if (salt.size != 16) throw BackupException(BackupError.CORRUPT_HEADER)
        val kek = kdf.derive(Passphrase.normalize(passphrase), salt, params.memoryKiB, params.iterations, params.parallelism, Gcm.KEY)
        val bmk = Gcm.open(kek, slot.wrappedBmk.nonce.decodeB64(Gcm.NONCE), slot.wrappedBmk.ct.decodeB64(), aad(params, salt))
        kek.fill(0)
        return bmk?.takeIf { it.size == Gcm.KEY } ?: throw BackupException(BackupError.WRONG_PASSPHRASE)
    }
}

internal fun String.decodeB64(size: Int? = null): ByteArray {
    val b = try {
        unb64()
    } catch (_: IllegalArgumentException) {
        throw BackupException(BackupError.CORRUPT_HEADER)
    }
    if (size != null && b.size != size) throw BackupException(BackupError.CORRUPT_HEADER)
    return b
}
