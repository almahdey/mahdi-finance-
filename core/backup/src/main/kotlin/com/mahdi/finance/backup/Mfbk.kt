package com.mahdi.finance.backup

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.DataInputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom

/*
 * `.mfbk` version 1 (docs/blueprint/08 §2, 14 §8).
 *
 *   "MFBK" | u16 version | u32 header_len | header (UTF-8 JSON, plaintext, no financial data)
 *   chunk 0          : manifest (JSON)                       — not final
 *   chunk 1 … n      : payload, chunk_size plaintext bytes each; chunk n is final (n ≥ 1)
 *   chunk framing    : u32 ciphertext length | AES-256-GCM ciphertext+tag (file_key)
 *   chunk nonce      : 8-byte random prefix (header) | u32 index
 *   chunk AAD        : SHA-256(preamble+header) | u32 index | u8 final
 *
 * Key path: passphrase → Argon2id → KEK → BMK (slot) → file_key (wrapped_file_key) → chunks.
 * Integers are big-endian. Nothing after the final chunk is allowed.
 */

enum class BackupError { NOT_MFBK, UNSUPPORTED_VERSION, CORRUPT_HEADER, UNSUPPORTED_SLOT, WRONG_PASSPHRASE, CORRUPT, TRUNCATED, TRAILING_DATA }

class BackupException(val error: BackupError) : Exception(error.name)

@Serializable
data class Sealed(val nonce: String, val ct: String)

@Serializable
data class Slot(
    val method: String,
    val kdf: String,
    val version: Int,
    @SerialName("memory_kib") val memoryKiB: Int,
    val iterations: Int,
    val parallelism: Int,
    val salt: String,
    val norm: String,
    @SerialName("wrapped_bmk") val wrappedBmk: Sealed,
)

@Serializable
data class Header(
    @SerialName("archive_id") val archiveId: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("app_version") val appVersion: String,
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("lineage_id") val lineageId: String,
    @SerialName("install_id") val installId: String,
    @SerialName("data_generation") val dataGeneration: Long,
    val cipher: String,
    @SerialName("chunk_size") val chunkSize: Int,
    @SerialName("nonce_prefix") val noncePrefix: String,
    @SerialName("wrapped_file_key") val wrappedFileKey: Sealed,
    @SerialName("recovery_slots") val recoverySlots: List<Slot>,
)

/** Book-level facts shown in the restore preview and checked against the staged database. */
@Serializable
data class BookSummary(
    @SerialName("base_currency") val baseCurrency: String,
    @SerialName("net_worth_book_minor") val netWorthBookMinor: Long,
    val counts: Map<String, Long>,
    @SerialName("first_entry_date") val firstEntryDate: String? = null,
    @SerialName("last_entry_date") val lastEntryDate: String? = null,
    @SerialName("device_model") val deviceModel: String? = null,
)

@Serializable
data class Manifest(
    @SerialName("payload_chunks") val payloadChunks: Int,
    @SerialName("payload_size") val payloadSize: Long,
    @SerialName("payload_sha256") val payloadSha256: String,
    @SerialName("payload_db_key") val payloadDbKey: String,
    val summary: BookSummary,
)

/** Identifiers written into the plaintext header. */
data class ArchiveMeta(
    val archiveId: String,
    val createdAt: String,
    val appVersion: String,
    val schemaVersion: Int,
    val lineageId: String,
    val installId: String,
    val dataGeneration: Long,
)

/** Something that can be read twice (once to hash, once to encrypt), e.g. the exported DB file. */
fun interface PayloadSource {
    fun open(): InputStream
}

object Mfbk {
    val MAGIC: ByteArray = "MFBK".toByteArray(Charsets.US_ASCII)
    const val VERSION = 1
    const val CHUNK_SIZE = 65_536
    const val CIPHER = "AES-256-GCM"
    private const val PREFIX = 8
    private const val MAX_HEADER = 256 * 1024
    private val MIN_CHUNK = 1_024
    private val MAX_CHUNK = 1_048_576

    internal val json = Json { encodeDefaults = true; explicitNulls = false }

    /** A slot is stored in the encrypted database so every export can copy it without the passphrase. */
    fun slotToJson(slot: Slot): String = json.encodeToString(Slot.serializer(), slot)

    fun slotFromJson(text: String): Slot = try {
        json.decodeFromString(Slot.serializer(), text)
    } catch (_: SerializationException) {
        throw BackupException(BackupError.CORRUPT_HEADER)
    } catch (_: IllegalArgumentException) {
        throw BackupException(BackupError.CORRUPT_HEADER)
    }

    private fun fileKeyAad(archiveId: String) = "MFBK/v1/file-key/$archiveId".toByteArray()

    private fun nonce(prefix: ByteArray, index: Int) = ByteBuffer.allocate(Gcm.NONCE).put(prefix).putInt(index).array()

    private fun aad(headerHash: ByteArray, index: Int, final: Boolean) =
        ByteBuffer.allocate(headerHash.size + 5).put(headerHash).putInt(index).put(if (final) 1 else 0).array()

    class Written(val header: Header, val manifest: Manifest, val bytesWritten: Long)

    /**
     * Writes an archive. [payload] is read twice and must not change in between; if it does the
     * write fails and the caller discards the partial file. [chunkSize] is fixed at 64 KiB in the
     * app and smaller only in tests.
     */
    fun write(
        out: OutputStream,
        meta: ArchiveMeta,
        bmk: ByteArray,
        slots: List<Slot>,
        payloadDbKey: ByteArray,
        summary: BookSummary,
        payload: PayloadSource,
        random: SecureRandom = SecureRandom(),
        chunkSize: Int = CHUNK_SIZE,
    ): Written {
        require(bmk.size == Gcm.KEY && slots.isNotEmpty() && chunkSize in MIN_CHUNK..MAX_CHUNK)
        // Pass 1: size and hash of the payload.
        val md = MessageDigest.getInstance("SHA-256")
        var size = 0L
        payload.open().use { s ->
            val buf = ByteArray(chunkSize)
            while (true) {
                val n = s.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
                size += n
            }
        }
        val digest = md.digest()
        val chunks = maxOf(1L, (size + chunkSize - 1) / chunkSize)
        require(chunks < Int.MAX_VALUE) { "payload too large" }

        val fileKey = random.bytes(Gcm.KEY)
        val prefix = random.bytes(PREFIX)
        val fkNonce = random.bytes(Gcm.NONCE)
        val header = Header(
            meta.archiveId, meta.createdAt, meta.appVersion, meta.schemaVersion, meta.lineageId, meta.installId, meta.dataGeneration,
            CIPHER, chunkSize, prefix.b64(),
            Sealed(fkNonce.b64(), Gcm.seal(bmk, fkNonce, fileKey, fileKeyAad(meta.archiveId)).b64()),
            slots,
        )
        val headerBytes = json.encodeToString(Header.serializer(), header).toByteArray(Charsets.UTF_8)
        require(headerBytes.size <= MAX_HEADER)
        val preamble = ByteBuffer.allocate(10).put(MAGIC).putShort(VERSION.toShort()).putInt(headerBytes.size).array()
        val headerHash = sha256(preamble, headerBytes)
        val manifest = Manifest(chunks.toInt(), size, digest.hex(), payloadDbKey.hex(), summary)

        var written = 0L
        fun raw(b: ByteArray) {
            out.write(b)
            written += b.size
        }
        fun chunk(index: Int, plain: ByteArray, final: Boolean) {
            val ct = Gcm.seal(fileKey, nonce(prefix, index), plain, aad(headerHash, index, final))
            raw(ByteBuffer.allocate(4).putInt(ct.size).array())
            raw(ct)
        }
        raw(preamble)
        raw(headerBytes)
        chunk(0, json.encodeToString(Manifest.serializer(), manifest).toByteArray(Charsets.UTF_8), final = false)

        // Pass 2: encrypt, re-hashing to prove the payload did not change.
        val md2 = MessageDigest.getInstance("SHA-256")
        var size2 = 0L
        payload.open().use { s ->
            for (i in 1..chunks.toInt()) {
                val buf = s.readNBytes(chunkSize)
                md2.update(buf)
                size2 += buf.size
                chunk(i, buf, final = i.toLong() == chunks)
            }
            check(s.read() < 0) { "payload grew while writing" }
        }
        check(size2 == size && md2.digest().contentEquals(digest)) { "payload changed while writing" }
        out.flush()
        fileKey.fill(0)
        return Written(header, manifest, written)
    }

    /** The parsed plaintext header and the hash that binds it to every chunk. */
    class HeaderBlock internal constructor(val header: Header, internal val hash: ByteArray)

    fun readHeader(input: InputStream): HeaderBlock {
        val d = DataInputStream(input)
        val preamble = ByteArray(10)
        try {
            d.readFully(preamble)
        } catch (_: EOFException) {
            throw BackupException(BackupError.NOT_MFBK)
        }
        if (!preamble.copyOfRange(0, 4).contentEquals(MAGIC)) throw BackupException(BackupError.NOT_MFBK)
        val bb = ByteBuffer.wrap(preamble, 4, 6)
        if (bb.short.toInt() != VERSION) throw BackupException(BackupError.UNSUPPORTED_VERSION)
        val len = bb.int
        if (len <= 0 || len > MAX_HEADER) throw BackupException(BackupError.CORRUPT_HEADER)
        val bytes = ByteArray(len)
        try {
            d.readFully(bytes)
        } catch (_: EOFException) {
            throw BackupException(BackupError.TRUNCATED)
        }
        val header = try {
            json.decodeFromString(Header.serializer(), bytes.toString(Charsets.UTF_8))
        } catch (_: SerializationException) {
            throw BackupException(BackupError.CORRUPT_HEADER)
        } catch (_: IllegalArgumentException) {
            throw BackupException(BackupError.CORRUPT_HEADER)
        }
        if (header.cipher != CIPHER || header.chunkSize !in MIN_CHUNK..MAX_CHUNK || header.recoverySlots.isEmpty()) {
            throw BackupException(BackupError.CORRUPT_HEADER)
        }
        header.noncePrefix.decodeB64(PREFIX)
        return HeaderBlock(header, sha256(preamble, bytes))
    }

    /** Opens the first passphrase slot of the header. */
    fun unlock(block: HeaderBlock, passphrase: CharSequence, kdf: Argon2id = BouncyCastleArgon2id): ByteArray {
        val slot = block.header.recoverySlots.firstOrNull { it.method == PassphraseSlot.METHOD }
            ?: throw BackupException(BackupError.UNSUPPORTED_SLOT)
        return PassphraseSlot.open(slot, passphrase, kdf)
    }

    /**
     * Sequential reader positioned after the header. Call [manifest] first, then optionally
     * [payloadTo]. Output written by [payloadTo] is only trustworthy if it returns normally;
     * on any exception the caller deletes it.
     */
    class Reader(private val input: InputStream, private val block: HeaderBlock, bmk: ByteArray) {
        private val d = DataInputStream(input)
        private val prefix = block.header.noncePrefix.decodeB64(PREFIX)
        private val fileKey: ByteArray = run {
            val w = block.header.wrappedFileKey
            Gcm.open(bmk, w.nonce.decodeB64(Gcm.NONCE), w.ct.decodeB64(), fileKeyAad(block.header.archiveId))
                ?.takeIf { it.size == Gcm.KEY } ?: throw BackupException(BackupError.CORRUPT)
        }
        private var next = 0
        private var manifest: Manifest? = null

        private fun chunk(final: Boolean): ByteArray {
            val len = try {
                d.readInt()
            } catch (_: EOFException) {
                throw BackupException(BackupError.TRUNCATED)
            }
            if (len < Gcm.TAG || len > block.header.chunkSize + Gcm.TAG) throw BackupException(BackupError.CORRUPT)
            val ct = ByteArray(len)
            try {
                d.readFully(ct)
            } catch (_: EOFException) {
                throw BackupException(BackupError.TRUNCATED)
            }
            val plain = Gcm.open(fileKey, nonce(prefix, next), ct, aad(block.hash, next, final))
                ?: throw BackupException(BackupError.CORRUPT)
            next++
            return plain
        }

        fun manifest(): Manifest {
            manifest?.let { return it }
            check(next == 0)
            val m = try {
                json.decodeFromString(Manifest.serializer(), chunk(final = false).toString(Charsets.UTF_8))
            } catch (_: SerializationException) {
                throw BackupException(BackupError.CORRUPT)
            } catch (_: IllegalArgumentException) {
                throw BackupException(BackupError.CORRUPT)
            }
            val expectedChunks = maxOf(1L, (m.payloadSize + block.header.chunkSize - 1) / block.header.chunkSize)
            if (m.payloadSize < 0 || m.payloadChunks.toLong() != expectedChunks || m.payloadSha256.length != 64) {
                throw BackupException(BackupError.CORRUPT)
            }
            manifest = m
            return m
        }

        /** Decrypts every payload chunk into [out]; verifies order, final flag, size, hash and end of file. */
        fun payloadTo(out: OutputStream) {
            val m = manifest()
            check(next == 1)
            val md = MessageDigest.getInstance("SHA-256")
            var size = 0L
            for (i in 1..m.payloadChunks) {
                val plain = chunk(final = i == m.payloadChunks)
                if (i < m.payloadChunks && plain.size != block.header.chunkSize) throw BackupException(BackupError.CORRUPT)
                md.update(plain)
                size += plain.size
                out.write(plain)
            }
            if (input.read() >= 0) throw BackupException(BackupError.TRAILING_DATA)
            if (size != m.payloadSize || md.digest().hex() != m.payloadSha256) throw BackupException(BackupError.CORRUPT)
            out.flush()
        }

        fun payloadDbKey(): ByteArray = manifest().payloadDbKey.let {
            try {
                it.unhex()
            } catch (_: IllegalArgumentException) {
                throw BackupException(BackupError.CORRUPT)
            }
        }
    }
}
