package com.mahdi.finance.backup

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Argon2id (v1.3). The app may pass a native implementation; it must give byte-identical output. */
fun interface Argon2id {
    fun derive(password: ByteArray, salt: ByteArray, memoryKiB: Int, iterations: Int, parallelism: Int, outLen: Int): ByteArray
}

/** Reference implementation, verified against the RFC 9106 §5.3 test vector. */
object BouncyCastleArgon2id : Argon2id {
    override fun derive(password: ByteArray, salt: ByteArray, memoryKiB: Int, iterations: Int, parallelism: Int, outLen: Int): ByteArray {
        val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .withSalt(salt)
            .withMemoryAsKB(memoryKiB)
            .withIterations(iterations)
            .withParallelism(parallelism)
            .build()
        val out = ByteArray(outLen)
        Argon2BytesGenerator().apply { init(params) }.generateBytes(password, out)
        return out
    }
}

internal object Gcm {
    const val KEY = 32
    const val NONCE = 12
    const val TAG = 16

    fun seal(key: ByteArray, nonce: ByteArray, plain: ByteArray, aad: ByteArray): ByteArray =
        cipher(Cipher.ENCRYPT_MODE, key, nonce, aad).doFinal(plain)

    /** Returns null when the tag does not verify (wrong key, or the data or AAD changed). */
    fun open(key: ByteArray, nonce: ByteArray, sealed: ByteArray, aad: ByteArray): ByteArray? = try {
        cipher(Cipher.DECRYPT_MODE, key, nonce, aad).doFinal(sealed)
    } catch (_: GeneralSecurityException) {
        null
    }

    private fun cipher(mode: Int, key: ByteArray, nonce: ByteArray, aad: ByteArray): Cipher {
        require(key.size == KEY && nonce.size == NONCE)
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG * 8, nonce))
            updateAAD(aad)
        }
    }
}

internal fun sha256(vararg parts: ByteArray): ByteArray =
    MessageDigest.getInstance("SHA-256").apply { parts.forEach { update(it) } }.digest()

internal fun SecureRandom.bytes(n: Int): ByteArray = ByteArray(n).also { nextBytes(it) }

internal fun ByteArray.hex(): String = joinToString("") { "%02x".format(it) }

internal fun String.unhex(): ByteArray {
    require(length % 2 == 0 && all { it in '0'..'9' || it in 'a'..'f' })
    return ByteArray(length / 2) { ((Character.digit(this[2 * it], 16) shl 4) + Character.digit(this[2 * it + 1], 16)).toByte() }
}

internal fun ByteArray.b64(): String = java.util.Base64.getEncoder().encodeToString(this)

internal fun String.unb64(): ByteArray = java.util.Base64.getDecoder().decode(this)
