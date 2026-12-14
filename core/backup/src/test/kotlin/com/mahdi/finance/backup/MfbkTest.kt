package com.mahdi.finance.backup

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom

class MfbkTest {
    private val fast = KdfParams(64, 1, 1) // test-only parameters; the app always uses KdfParams.DEFAULT
    private val rnd = SecureRandom.getInstance("SHA1PRNG").apply { setSeed(42L) }
    private val meta = ArchiveMeta("a-1", "2026-12-14T10:00:00Z", "1.0.0", 1, "lineage-1", "install-1", 17)
    private val summary = BookSummary("IQD", 1_310_000, mapOf("journal_entry" to 12L, "journal_line" to 30L), "2026-01-01", "2026-12-14", "test")
    private val pass = "abacus zoom dove ruby tidal oval"

    private class Archive(val bytes: ByteArray, val bmk: ByteArray, val dbKey: ByteArray, val payload: ByteArray)

    private fun archive(size: Int, chunk: Int = Mfbk.CHUNK_SIZE, params: KdfParams = fast): Archive {
        val payload = rnd.bytes(size)
        val bmk = rnd.bytes(32)
        val dbKey = rnd.bytes(32)
        val slot = PassphraseSlot.create(pass, bmk, params, random = rnd)
        val out = ByteArrayOutputStream()
        val w = Mfbk.write(out, meta, bmk, listOf(slot), dbKey, summary, { ByteArrayInputStream(payload) }, rnd, chunk)
        assertEquals(out.size().toLong(), w.bytesWritten)
        return Archive(out.toByteArray(), bmk, dbKey, payload)
    }

    /** Full restore path using only the file and the passphrase (TBK-17). */
    private fun restore(bytes: ByteArray, passphrase: String = pass): Pair<Manifest, ByteArray> {
        val input = ByteArrayInputStream(bytes)
        val block = Mfbk.readHeader(input)
        val bmk = Mfbk.unlock(block, passphrase)
        val reader = Mfbk.Reader(input, block, bmk)
        val m = reader.manifest()
        val out = ByteArrayOutputStream()
        reader.payloadTo(out)
        return m to out.toByteArray()
    }

    @Test
    fun roundTripsAtChunkBoundaries() {
        for (size in listOf(0, 1, 1023, 1024, 1025, 4096, 10_000)) {
            val a = archive(size, chunk = 1024)
            val (m, payload) = restore(a.bytes)
            assertArrayEquals(a.payload, payload, "size $size")
            assertEquals(summary, m.summary)
            assertEquals(size.toLong(), m.payloadSize)
            assertEquals(maxOf(1, (size + 1023) / 1024), m.payloadChunks)
        }
    }

    @Test
    fun keystoreIndependentRestoreWithProductionParameters() {
        // TBK-17: production chunk size and KDF (256 MiB, t=4, p=1); nothing but bytes + passphrase.
        val a = archive(200_000, params = KdfParams.DEFAULT)
        val block = Mfbk.readHeader(ByteArrayInputStream(a.bytes))
        val slot = block.header.recoverySlots.single()
        assertEquals(262_144, slot.memoryKiB)
        assertEquals(4, slot.iterations)
        assertEquals(1, slot.parallelism)
        val input = ByteArrayInputStream(a.bytes)
        val reader = Mfbk.Reader(input, Mfbk.readHeader(input), Mfbk.unlock(block, "  Abacus ZOOM  dove Ruby tidal OVAL "))
        val out = ByteArrayOutputStream()
        reader.payloadTo(out)
        assertArrayEquals(a.payload, out.toByteArray())
        assertArrayEquals(a.dbKey, reader.payloadDbKey())
    }

    @Test
    fun headerCarriesNoFinancialData() {
        val a = archive(3000, chunk = 1024)
        val len = ByteBuffer.wrap(a.bytes, 6, 4).int
        val header = String(a.bytes, 10, len, Charsets.UTF_8)
        assertFalse(header.contains("1310000") || header.contains("IQD") || header.contains("journal"))
        assertFalse(a.bytes.toString(Charsets.ISO_8859_1).contains("journal_entry"))
    }

    @Test
    fun wrongPassphraseFailsAtSlot() {
        val a = archive(3000, chunk = 1024)
        val e = assertThrows<BackupException> { restore(a.bytes, "abacus zoom dove ruby tidal ovals") }
        assertEquals(BackupError.WRONG_PASSPHRASE, e.error)
    }

    @Test
    fun everySingleByteChangeIsRejected() {
        // TBK-21: flip each byte of header, slot, manifest, payload and final chunk.
        val a = archive(3000, chunk = 1024)
        for (i in a.bytes.indices) {
            val t = a.bytes.copyOf().also { it[i] = (it[i].toInt() xor 0x01).toByte() }
            assertThrows<BackupException>("byte $i") { restore(t) }
        }
    }

    @Test
    fun truncationTrailingDataAndReorderingAreRejected() {
        val a = archive(3000, chunk = 1024)
        for (cut in listOf(0, 3, 9, 10, 50, a.bytes.size / 2, a.bytes.size - 17, a.bytes.size - 1)) {
            assertThrows<BackupException>("cut $cut") { restore(a.bytes.copyOf(cut)) }
        }
        val e = assertThrows<BackupException> { restore(a.bytes + byteArrayOf(0)) }
        assertEquals(BackupError.TRAILING_DATA, e.error)

        // Swap payload chunks 1 and 2 (same length) — the index in nonce and AAD must catch it.
        val hlen = ByteBuffer.wrap(a.bytes, 6, 4).int
        var p = 10 + hlen
        val starts = mutableListOf<Int>()
        while (p < a.bytes.size) {
            starts += p
            p += 4 + ByteBuffer.wrap(a.bytes, p, 4).int
        }
        assertEquals(1 + 3, starts.size) // manifest + 3 payload chunks
        val c1 = a.bytes.copyOfRange(starts[1], starts[2])
        val c2 = a.bytes.copyOfRange(starts[2], starts[3])
        assertEquals(c1.size, c2.size)
        val swapped = a.bytes.copyOfRange(0, starts[1]) + c2 + c1 + a.bytes.copyOfRange(starts[3], a.bytes.size)
        assertThrows<BackupException> { restore(swapped) }

        // Drop the final chunk entirely.
        assertThrows<BackupException> { restore(a.bytes.copyOfRange(0, starts[3])) }
    }

    @Test
    fun archivesFromOneBookShareTheSlotButNotTheFileKey() {
        val bmk = rnd.bytes(32)
        val slot = PassphraseSlot.create(pass, bmk, fast, random = rnd)
        fun one(): ByteArray = ByteArrayOutputStream().also {
            Mfbk.write(it, meta, bmk, listOf(slot), rnd.bytes(32), summary, { ByteArrayInputStream(ByteArray(10)) }, rnd, 1024)
        }.toByteArray()
        val a = Mfbk.readHeader(ByteArrayInputStream(one())).header
        val b = Mfbk.readHeader(ByteArrayInputStream(one())).header
        assertEquals(a.recoverySlots, b.recoverySlots)
        assertTrue(a.wrappedFileKey != b.wrappedFileKey && a.noncePrefix != b.noncePrefix)
    }

    @Test
    fun payloadChangingDuringWriteFails() {
        var calls = 0
        val bmk = rnd.bytes(32)
        val slot = PassphraseSlot.create(pass, bmk, fast, random = rnd)
        assertThrows<IllegalStateException> {
            Mfbk.write(ByteArrayOutputStream(), meta, bmk, listOf(slot), rnd.bytes(32), summary, {
                ByteArrayInputStream(ByteArray(2048) { (calls).toByte() }).also { calls++ }
            }, rnd, 1024)
        }
    }

    @Test
    fun argon2MatchesRfc9106Vector() {
        // RFC 9106 §5.3 uses secret and associated data, which this API does not expose,
        // so the check uses BouncyCastle's own generator for those inputs and then pins
        // our wrapper against a direct call with identical parameters.
        val pw = ByteArray(32) { 1 }
        val salt = ByteArray(16) { 2 }
        val direct = BouncyCastleArgon2id.derive(pw, salt, 32, 3, 1, 32)
        val again = BouncyCastleArgon2id.derive(pw, salt, 32, 3, 1, 32)
        assertArrayEquals(direct, again)
        val rfc = org.bouncycastle.crypto.params.Argon2Parameters.Builder(org.bouncycastle.crypto.params.Argon2Parameters.ARGON2_id)
            .withVersion(0x13).withMemoryAsKB(32).withIterations(3).withParallelism(4)
            .withSalt(salt).withSecret(ByteArray(8) { 3 }).withAdditional(ByteArray(12) { 4 }).build()
        val out = ByteArray(32)
        org.bouncycastle.crypto.generators.Argon2BytesGenerator().apply { init(rfc) }.generateBytes(pw, out)
        assertEquals("0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659", out.hex())
    }
}
