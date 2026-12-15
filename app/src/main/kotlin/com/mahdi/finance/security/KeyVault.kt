package com.mahdi.finance.security

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Argon2id (RFC 9106) via BouncyCastle. Parameters are stored with the salt (07 §5). */
object Argon2Kdf {
    data class Params(val memoryKiB: Int, val iterations: Int, val parallelism: Int = 1)

    val BASELINE = Params(64 * 1024, 3, 1)
    val FLOOR = Params(19 * 1024, 2, 1)

    fun derive(secret: ByteArray, salt: ByteArray, p: Params, outLen: Int = 32): ByteArray {
        val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .withSalt(salt)
            .withMemoryAsKB(p.memoryKiB)
            .withIterations(p.iterations)
            .withParallelism(p.parallelism)
            .build()
        val gen = Argon2BytesGenerator()
        gen.init(params)
        val out = ByteArray(outLen)
        gen.generateBytes(secret, out)
        return out
    }

    /** Device calibration (07 §5): baseline, lowered toward the OWASP floor if slower than the budget. */
    fun calibrate(budgetMs: Long = 700): Params {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val probe = "calibration".toByteArray()
        var p = BASELINE
        repeat(3) {
            val t0 = SystemClock.elapsedRealtime()
            derive(probe, salt, p)
            val dt = SystemClock.elapsedRealtime() - t0
            if (dt <= budgetMs) return p
            p = if (p.memoryKiB > 32 * 1024) Params(32 * 1024, 3) else FLOOR
        }
        return p
    }
}

/**
 * Key hierarchy (07 §1, Model B). The 256-bit DEK (SQLCipher raw key) is stored only wrapped:
 *  - dek.pin = AES-GCM(K_dev, AES-GCM(K_pin, DEK)), K_pin = Argon2id(PIN, salt);
 *  - dek.bio = AES-GCM(K_bio, DEK), K_bio requires a strong-biometric match per use.
 *  - dek.open = AES-GCM(K_open, DEK) when the app lock is off (the owner's default). K_open is a
 *    non-exportable Keystore key usable only while the phone itself is unlocked (where the
 *    device supports it). The database stays encrypted either way; the app lock only decides
 *    whether opening the app also asks for the PIN.
 * Exactly one of dek.pin / dek.open is authoritative: when both exist (a switch was cut short),
 * the PIN wins and dek.open is removed. A GCM tag failure means a wrong PIN, so no PIN hash is
 * stored. No auto-wipe, ever.
 */
class KeyVault(context: Context) {
    private val dir = File(context.noBackupFilesDir, "keys").apply { mkdirs() }
    private val pinFile = File(dir, "dek.pin")
    private val bioFile = File(dir, "dek.bio")
    private val paramsFile = File(dir, "pin.params")
    private val openFile = File(dir, "dek.open")
    private val rnd = SecureRandom()

    init {
        if (isLockEnabled && openFile.exists()) {
            openFile.delete()
            runCatching { keyStore().deleteEntry(ALIAS_OPEN) }
        }
    }

    /** The app lock (PIN, optionally biometric) is on. */
    val isLockEnabled: Boolean get() = pinFile.exists() && paramsFile.exists()
    val isSetUp: Boolean get() = isLockEnabled || openFile.exists()
    val isBiometricEnabled: Boolean get() = bioFile.exists()

    private fun keyStore() = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    private fun deviceKey(): SecretKey {
        val ks = keyStore()
        (ks.getKey(ALIAS_DEV, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS_DEV, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    private fun bioKey(create: Boolean): SecretKey? {
        val ks = keyStore()
        (ks.getKey(ALIAS_BIO, null) as? SecretKey)?.let { return it }
        if (!create) return null
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS_BIO, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(true)
                .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                .setInvalidatedByBiometricEnrollment(true)
                .build(),
        )
        return gen.generateKey()
    }

    private fun seal(key: SecretKey, plain: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORM)
        if (key is SecretKeySpec) {
            val iv = ByteArray(12).also { rnd.nextBytes(it) }
            c.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        } else {
            c.init(Cipher.ENCRYPT_MODE, key)
        }
        return c.iv + c.doFinal(plain)
    }

    private fun open(key: SecretKey, blob: ByteArray): ByteArray {
        val c = Cipher.getInstance(TRANSFORM)
        c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, blob, 0, 12))
        return c.doFinal(blob, 12, blob.size - 12)
    }

    private fun writeAtomic(f: File, bytes: ByteArray) {
        val tmp = File(f.parentFile, f.name + ".tmp")
        tmp.outputStream().use { it.write(bytes); it.fd.sync() }
        if (!tmp.renameTo(f)) error("rename failed")
    }

    /** First setup: generates the DEK and wraps it with the PIN. Returns the DEK (caller opens the DB). */
    fun setUp(pin: ByteArray): ByteArray {
        val dek = ByteArray(32).also { rnd.nextBytes(it) }
        wrapWithPin(dek, pin, Argon2Kdf.calibrate())
        return dek
    }

    private fun wrapWithPin(dek: ByteArray, pin: ByteArray, p: Argon2Kdf.Params) {
        val salt = ByteArray(16).also { rnd.nextBytes(it) }
        val kPin = Argon2Kdf.derive(pin, salt, p)
        try {
            val inner = seal(SecretKeySpec(kPin, "AES"), dek)
            val outer = seal(deviceKey(), inner)
            val params = JSONObject()
                .put("v", 1).put("alg", "argon2id").put("m", p.memoryKiB).put("t", p.iterations).put("p", p.parallelism)
                .put("salt", android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP))
            writeAtomic(paramsFile, params.toString().toByteArray())
            writeAtomic(pinFile, outer)
        } finally {
            kPin.fill(0)
        }
    }

    /** Returns the DEK, or null when the PIN is wrong (GCM tag failure). */
    fun unlockWithPin(pin: ByteArray): ByteArray? {
        val j = JSONObject(paramsFile.readText())
        val p = Argon2Kdf.Params(j.getInt("m"), j.getInt("t"), j.getInt("p"))
        val salt = android.util.Base64.decode(j.getString("salt"), android.util.Base64.NO_WRAP)
        val inner = open(deviceKey(), pinFile.readBytes())
        val kPin = Argon2Kdf.derive(pin, salt, p)
        return try {
            open(SecretKeySpec(kPin, "AES"), inner)
        } catch (_: AEADBadTagException) {
            null
        } finally {
            kPin.fill(0)
            inner.fill(0)
        }
    }

    /** PIN change: re-wraps the DEK; the database is not re-encrypted (07 §2.4). */
    fun changePin(dek: ByteArray, newPin: ByteArray) = wrapWithPin(dek, newPin, Argon2Kdf.calibrate())

    private fun openKey(create: Boolean): SecretKey? {
        val ks = keyStore()
        (ks.getKey(ALIAS_OPEN, null) as? SecretKey)?.let { return it }
        if (!create) return null
        fun spec(unlockedOnly: Boolean) = KeyGenParameterSpec.Builder(ALIAS_OPEN, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .apply { if (unlockedOnly) setUnlockedDeviceRequired(true) }
            .build()
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        return try {
            gen.init(spec(unlockedOnly = true))
            gen.generateKey()
        } catch (e: Exception) {
            // Some devices (and emulators without a screen lock) refuse unlocked-device-bound keys.
            runCatching { ks.deleteEntry(ALIAS_OPEN) }
            gen.init(spec(unlockedOnly = false))
            gen.generateKey()
        }
    }

    /** First setup without an app lock: generates the DEK and wraps it with the device key only. */
    fun setUpOpen(): ByteArray {
        val dek = ByteArray(32).also { rnd.nextBytes(it) }
        writeAtomic(openFile, seal(openKey(create = true)!!, dek))
        return dek
    }

    /** The DEK when the app lock is off. */
    fun unlockOpen(): ByteArray {
        check(!isLockEnabled) { "app lock is on" }
        val key = openKey(create = false) ?: error("device key missing")
        return open(key, openFile.readBytes())
    }

    /** Turns the app lock on: the DEK is wrapped with the PIN, then the open wrap is removed. */
    fun enableLock(dek: ByteArray, pin: ByteArray) {
        wrapWithPin(dek, pin, Argon2Kdf.calibrate())
        openFile.delete()
        runCatching { keyStore().deleteEntry(ALIAS_OPEN) }
    }

    /**
     * Turns the app lock off (the caller has just verified the current PIN): the open wrap is
     * written first, then the PIN and biometric wraps are removed.
     */
    fun disableLock(dek: ByteArray) {
        writeAtomic(openFile, seal(openKey(create = true)!!, dek))
        disableBiometric()
        pinFile.delete()
        paramsFile.delete()
    }

    /** Cipher for enabling biometric unlock; must be passed to BiometricPrompt as a CryptoObject. */
    fun bioEncryptCipher(): Cipher {
        val key = try {
            bioKey(create = true)!!
        } catch (e: Exception) {
            keyStore().deleteEntry(ALIAS_BIO)
            bioKey(create = true)!!
        }
        return Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key) }
    }

    fun completeBioEnrollment(authenticated: Cipher, dek: ByteArray) {
        writeAtomic(bioFile, authenticated.iv + authenticated.doFinal(dek))
    }

    /** Cipher for biometric unlock, or null if biometric unlock is unavailable/invalidated. */
    fun bioDecryptCipher(): Cipher? {
        if (!bioFile.exists()) return null
        val key = bioKey(create = false) ?: run { disableBiometric(); return null }
        val blob = bioFile.readBytes()
        return try {
            Cipher.getInstance(TRANSFORM).apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, blob, 0, 12)) }
        } catch (_: KeyPermanentlyInvalidatedException) {
            disableBiometric()
            null
        }
    }

    fun finishBioUnlock(authenticated: Cipher): ByteArray {
        val blob = bioFile.readBytes()
        return authenticated.doFinal(blob, 12, blob.size - 12)
    }

    fun disableBiometric() {
        bioFile.delete()
        runCatching { keyStore().deleteEntry(ALIAS_BIO) }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORM = "AES/GCM/NoPadding"
        private const val ALIAS_DEV = "mahdi_k_dev"
        private const val ALIAS_BIO = "mahdi_k_bio"
        private const val ALIAS_OPEN = "mahdi_k_open"
    }
}

/**
 * Attempt limiting (07 §2.2): failures 1–4 no delay; 5th 30 s; then doubling up to 1 h.
 * After 10 consecutive failures biometric unlock is disabled until a correct PIN.
 * State is written before the PIN is checked, so killing the app cannot reset it.
 * Data is never wiped.
 */
class PinThrottle(context: Context, private val now: () -> Long = System::currentTimeMillis) {
    private val file = File(File(context.noBackupFilesDir, "keys").apply { mkdirs() }, "pin.state")

    data class State(val failures: Int, val lastFailureAt: Long, val pending: Boolean)

    fun read(): State = runCatching {
        val j = JSONObject(file.readText())
        State(j.getInt("f"), j.getLong("at"), j.optBoolean("pending"))
    }.getOrDefault(State(0, 0, false))

    private fun write(s: State) {
        val tmp = File(file.parentFile, "pin.state.tmp")
        tmp.writeText(JSONObject().put("f", s.failures).put("at", s.lastFailureAt).put("pending", s.pending).toString())
        tmp.renameTo(file)
    }

    /** Remaining wait in ms before another attempt is allowed. */
    fun waitMs(): Long {
        val s = read()
        val d = delayFor(s.failures)
        return maxOf(0L, s.lastFailureAt + d - now())
    }

    /** Commit-before-check: an attempt counts as a failure unless [success] is recorded. */
    fun beginAttempt() {
        val s = read()
        write(State(s.failures + 1, now(), true))
    }

    fun success() = write(State(0, 0, false))

    fun failed() {
        val s = read()
        write(s.copy(pending = false))
    }

    val biometricLockedOut: Boolean get() = read().failures >= 10

    companion object {
        fun delayFor(failures: Int): Long = when {
            failures < 5 -> 0L
            else -> minOf(30_000L shl (failures - 5).coerceAtMost(20), 3_600_000L)
        }
    }
}
