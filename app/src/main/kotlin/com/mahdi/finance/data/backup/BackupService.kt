package com.mahdi.finance.data.backup

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.Build
import com.lambdapioneer.argon2kt.Argon2Kt
import com.lambdapioneer.argon2kt.Argon2Mode
import com.lambdapioneer.argon2kt.Argon2Version
import com.mahdi.finance.backup.Argon2id
import com.mahdi.finance.backup.ArchiveMeta
import com.mahdi.finance.backup.BackupError
import com.mahdi.finance.backup.BackupException
import com.mahdi.finance.backup.BookSummary
import com.mahdi.finance.backup.BouncyCastleArgon2id
import com.mahdi.finance.backup.KdfParams
import com.mahdi.finance.backup.Manifest
import com.mahdi.finance.backup.Mfbk
import com.mahdi.finance.backup.Passphrase
import com.mahdi.finance.backup.PassphraseSlot
import com.mahdi.finance.data.db.MahdiDatabase
import com.mahdi.finance.data.db.MetaEntity
import com.mahdi.finance.security.SessionManager
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Instant
import java.util.UUID

/** Argon2id through the native argon2 reference code; falls back to BouncyCastle (same output). */
object NativeArgon2id : Argon2id {
    private val native: Argon2Kt? by lazy { runCatching { Argon2Kt() }.getOrNull() }
    val isNative: Boolean get() = native != null

    override fun derive(password: ByteArray, salt: ByteArray, memoryKiB: Int, iterations: Int, parallelism: Int, outLen: Int): ByteArray {
        val n = native ?: return BouncyCastleArgon2id.derive(password, salt, memoryKiB, iterations, parallelism, outLen)
        return n.hash(
            mode = Argon2Mode.ARGON2_ID,
            password = password,
            salt = salt,
            tCostInIterations = iterations,
            mCostInKibibyte = memoryKiB,
            parallelism = parallelism,
            hashLengthInBytes = outLen,
            version = Argon2Version.V13,
        ).rawHashAsByteArray()
    }
}

/** One series of the KDF benchmark (14 §8.4): milliseconds per derivation, in run order. */
data class KdfSeries(val millis: List<Long>, val error: String? = null) {
    private val sorted get() = millis.sorted()
    val median: Long? get() = sorted.takeIf { it.isNotEmpty() }?.let { s -> if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2 }

    /** Nearest-rank 90th percentile. */
    val p90: Long? get() = sorted.takeIf { it.isNotEmpty() }?.let { s -> s[(Math.ceil(0.9 * s.size).toInt() - 1).coerceIn(0, s.size - 1)] }
}

/** Restore conflict cases (08 §5.2). */
enum class RestoreCase { C0_EMPTY, C1_IDENTICAL, C2_LOCAL_NEWER, C3_ARCHIVE_NEWER, C4_OTHER_BOOK }

class RestoreFailed(val reason: String) : Exception(reason)

class StagedRestore internal constructor(
    val createdAt: String,
    val appVersion: String,
    val manifest: Manifest,
    val case: RestoreCase,
    internal val archiveId: String,
    internal val stagedFile: File,
)

/**
 * Encrypted export and staged restore (08 §2–§5, 14 §8). Every key comes from the archive and the
 * passphrase; the restored database is re-encrypted with this device's DEK before it is opened.
 * Nothing touches the live database until every check has passed.
 */
class BackupService(
    private val context: Context,
    private val session: SessionManager,
    private val kdf: Argon2id = NativeArgon2id,
    private val params: KdfParams = KdfParams.DEFAULT,
) {
    private val random = SecureRandom()
    private val workDir = File(context.noBackupFilesDir, "backup-work")
    val stagingDir = File(context.noBackupFilesDir, "restore-staging")

    private val db get() = session.requireDb()

    private suspend fun meta(key: String): String? = db.ref().meta(key)
    private suspend fun putMeta(key: String, value: String) = db.ref().putMeta(MetaEntity(key, value))

    suspend fun hasPassphrase(): Boolean = meta(SLOT) != null
    suspend fun passphraseKind(): String? = meta(SLOT_KIND)
    suspend fun lastExport(): String? = meta(LAST_EXPORT)
    fun hasUndoSnapshot(): Boolean = session.preRestoreFile.exists()

    /**
     * Wraps the book master key (created on first use) under [passphrase]. [confirmation] is the
     * user's re-typed copy; it must open the new slot before the slot is saved.
     */
    suspend fun setPassphrase(passphrase: String, confirmation: String, generated: Boolean) {
        // The dialog already blocks these; the service enforces the rules too (14 §8.3).
        if (!generated) Passphrase.checkCustom(passphrase)?.let { throw RestoreFailed("WEAK_PASSPHRASE") }
        val bmk = meta(BMK)?.let(::unhex) ?: ByteArray(32).also { random.nextBytes(it) }
        val slot = withContext(Dispatchers.Default) {
            val s = PassphraseSlot.create(passphrase, bmk, params, kdf, random)
            val opened = try {
                PassphraseSlot.open(s, confirmation, kdf)
            } catch (e: BackupException) {
                throw RestoreFailed("CONFIRM_MISMATCH")
            }
            if (!opened.contentEquals(bmk)) throw RestoreFailed("CONFIRM_MISMATCH")
            s
        }
        db.withTransaction {
            putMeta(BMK, hex(bmk))
            putMeta(SLOT, Mfbk.slotToJson(slot))
            putMeta(SLOT_KIND, if (generated) "generated" else "custom")
        }
        bmk.fill(0)
    }

    // ------------------------------------------------------------------ export

    class Exported(val bytes: Long, val sha256: String)

    /** Writes an archive to [target], verifies it by full decryption, then verifies the copy. */
    suspend fun export(target: Uri, appVersion: String): Exported = withContext(Dispatchers.IO) {
        val bmk = meta(BMK)?.let(::unhex) ?: throw RestoreFailed("NO_PASSPHRASE")
        val slot = Mfbk.slotFromJson(meta(SLOT) ?: throw RestoreFailed("NO_PASSPHRASE"))
        val lineage = meta(LINEAGE) ?: UUID.randomUUID().toString().also { putMeta(LINEAGE, it) }
        workDir.deleteRecursively()
        workDir.mkdirs()
        val payload = File(workDir, "payload.db")
        val archive = File(workDir, "archive.mfbk")
        val dbKey = ByteArray(32).also { random.nextBytes(it) }
        try {
            val sdb = db.openHelper.writableDatabase
            sdb.execSQL("ATTACH DATABASE ? AS payload KEY ?", arrayOf(payload.absolutePath, MahdiDatabase.rawKeyText(dbKey)))
            try {
                sdb.query("SELECT sqlcipher_export('payload')").use { it.moveToFirst() }
                sdb.execSQL("PRAGMA payload.user_version = ${sdb.version}")
            } finally {
                sdb.execSQL("DETACH DATABASE payload")
            }
            // Summarize the exported copy itself, so the manifest matches the payload exactly.
            val summary = run {
                val p = SQLiteDatabase.openDatabase(payload.absolutePath, MahdiDatabase.rawKeyLiteral(dbKey), null, SQLiteDatabase.OPEN_READONLY, null, null)
                try {
                    summarize({ sql -> p.rawQuery(sql, null) }, Build.MODEL)
                } finally {
                    p.close()
                }
            }
            val archiveMeta = ArchiveMeta(
                archiveId = UUID.randomUUID().toString(),
                createdAt = Instant.now().toString(),
                appVersion = appVersion,
                schemaVersion = sdb.version,
                lineageId = lineage,
                installId = meta(INSTALL) ?: "",
                dataGeneration = meta(GENERATION)?.toLongOrNull() ?: 0L,
            )
            BufferedOutputStream(FileOutputStream(archive)).use { out ->
                Mfbk.write(out, archiveMeta, bmk, listOf(slot), dbKey, summary, { FileInputStream(payload) }, random)
            }
            payload.delete()
            // Writer check: the archive decrypts completely with the book key.
            BufferedInputStream(FileInputStream(archive)).use { input ->
                val block = Mfbk.readHeader(input)
                Mfbk.Reader(input, block, bmk).payloadTo(NullSink())
            }
            val digest = sha256(FileInputStream(archive))
            context.contentResolver.openOutputStream(target, "wt")?.use { out -> FileInputStream(archive).use { it.copyTo(out) } }
                ?: throw RestoreFailed("WRITE")
            val copy = context.contentResolver.openInputStream(target)?.let(::sha256) ?: throw RestoreFailed("WRITE")
            if (copy != digest) throw RestoreFailed("WRITE")
            putMeta(LAST_EXPORT, archiveMeta.createdAt)
            Exported(archive.length(), digest)
        } finally {
            dbKey.fill(0)
            bmk.fill(0)
            workDir.deleteRecursively()
        }
    }

    // ------------------------------------------------------------------ restore

    /**
     * Steps 1–4 of 14 §8.5: header, passphrase, decrypt into staging, validate. Returns the staged
     * database for the preview; the live database is never written. Any failure deletes staging.
     */
    suspend fun stage(source: Uri, passphrase: String): StagedRestore = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        // 1–2. Header and passphrase, read straight from the file: nothing is written if it fails.
        val (block, bmk) = (resolver.openInputStream(source) ?: throw RestoreFailed("READ")).use { input ->
            val b = Mfbk.readHeader(BufferedInputStream(input))
            b to withContext(Dispatchers.Default) { Mfbk.unlock(b, passphrase, kdf) }
        }
        stagingDir.deleteRecursively()
        stagingDir.mkdirs()
        val payload = File(stagingDir, "payload.db")
        val staged = File(stagingDir, "staged.db")
        try {
            // 3. Decrypt and verify every chunk; the payload stays SQLCipher-encrypted.
            val manifest = (resolver.openInputStream(source) ?: throw RestoreFailed("READ")).use { raw ->
                val input = BufferedInputStream(raw)
                val again = Mfbk.readHeader(input)
                if (again.header != block.header) throw BackupException(BackupError.CORRUPT)
                val reader = Mfbk.Reader(input, again, bmk)
                val m = reader.manifest()
                BufferedOutputStream(FileOutputStream(payload)).use { reader.payloadTo(it) }
                m
            }
            bmk.fill(0)
            // Re-encrypt into staging under this device's DEK.
            MahdiDatabase.loadNative()
            val payloadKey = MahdiDatabase.rawKeyLiteral(manifest.payloadDbKey.let(::unhex))
            // CREATE: ATTACH opens with the main connection's flags and must create staged.db.
            val src = SQLiteDatabase.openDatabase(
                payload.absolutePath, payloadKey, null, SQLiteDatabase.OPEN_READWRITE or SQLiteDatabase.CREATE_IF_NECESSARY, null, null,
            )
            try {
                val dekText = session.withDek { MahdiDatabase.rawKeyText(it) }
                src.execSQL("ATTACH DATABASE ? AS staged KEY ?", arrayOf<Any?>(staged.absolutePath, dekText))
                src.rawQuery("SELECT sqlcipher_export('staged')", null).use { it.moveToFirst() }
                src.execSQL("PRAGMA staged.user_version = ${src.version}")
                src.execSQL("DETACH DATABASE staged")
            } finally {
                src.close()
            }
            payload.delete()
            // 4. Validate the staged database.
            val book = validate(staged, manifest)
            val case = conflictCase(block.header.lineageId, block.header.dataGeneration)
            StagedRestore(block.header.createdAt, block.header.appVersion, manifest.copy(payloadDbKey = ""), case, block.header.archiveId, staged)
                .also { pendingBook = book }
        } catch (t: Throwable) {
            stagingDir.deleteRecursively()
            throw t
        }
    }

    @Volatile private var pendingBook: String? = null

    private fun validate(staged: File, manifest: Manifest): String {
        val key = session.withDek { MahdiDatabase.rawKeyLiteral(it) }
        val sdb = SQLiteDatabase.openDatabase(staged.absolutePath, key, null, SQLiteDatabase.OPEN_READWRITE, null, null)
        try {
            fun q(sql: String): Cursor = sdb.rawQuery(sql, null)
            fun rows(sql: String): Int = q(sql).use { it.count }
            fun one(sql: String): String? = q(sql).use { if (it.moveToFirst()) it.getString(0) else null }

            if (rows("PRAGMA cipher_integrity_check") != 0) throw RestoreFailed("INTEGRITY")
            if (one("PRAGMA integrity_check") != "ok") throw RestoreFailed("INTEGRITY")
            if (rows("PRAGMA foreign_key_check") != 0) throw RestoreFailed("INTEGRITY")
            if (sdb.version != db.openHelper.readableDatabase.version) throw RestoreFailed("SCHEMA")
            val hash = "SELECT identity_hash FROM room_master_table WHERE id = 42"
            val live = db.openHelper.readableDatabase.query(hash).use { if (it.moveToFirst()) it.getString(0) else null }
            if (one(hash) != live) throw RestoreFailed("SCHEMA")
            val unbalanced = one(
                """SELECT COUNT(*) FROM (SELECT e.id FROM journal_entry e LEFT JOIN journal_line l ON l.entry_id = e.id
                   WHERE e.status = 'POSTED' GROUP BY e.id
                   HAVING COALESCE(SUM(CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0) <> 0
                       OR COUNT(l.id) < 2)""",
            )
            if (unbalanced != "0") throw RestoreFailed("LEDGER")
            val trial = one(
                """SELECT COALESCE(SUM(CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0)
                   FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id WHERE e.status = 'POSTED'""",
            )
            if (trial != "0") throw RestoreFailed("LEDGER")
            val summary = summarize(::q, manifest.summary.deviceModel)
            if (summary.counts != manifest.summary.counts || summary.netWorthBookMinor != manifest.summary.netWorthBookMinor ||
                summary.baseCurrency != manifest.summary.baseCurrency
            ) {
                throw RestoreFailed("MANIFEST")
            }
            return summary.baseCurrency
        } finally {
            sdb.close()
            key.fill(0)
        }
    }

    private suspend fun conflictCase(lineage: String, generation: Long): RestoreCase {
        val entries = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM journal_entry").use { it.moveToFirst(); it.getLong(0) }
        if (entries == 0L) return RestoreCase.C0_EMPTY
        if (meta(LINEAGE) != lineage) return RestoreCase.C4_OTHER_BOOK
        val local = meta(GENERATION)?.toLongOrNull() ?: 0L
        return when {
            generation == local -> RestoreCase.C1_IDENTICAL
            generation < local -> RestoreCase.C2_LOCAL_NEWER
            else -> RestoreCase.C3_ARCHIVE_NEWER
        }
    }

    /**
     * Step 5: swap the validated staging database in; the old one is kept for "Undo restore".
     * [setBook] receives the restored book currency before the swap (and the old one back if
     * the swap fails). Runs to completion even if the caller's scope is cancelled.
     */
    suspend fun commit(staged: StagedRestore, setBook: (String) -> Unit) = withContext(NonCancellable + Dispatchers.IO) {
        check(staged.stagedFile.exists())
        val install = meta(INSTALL)
        val oldBook = meta(BOOK)
        setBook(pendingBook ?: staged.manifest.summary.baseCurrency)
        try {
            session.swapDatabase(staged.stagedFile)
        } catch (t: Throwable) {
            oldBook?.let(setBook)
            throw t
        } finally {
            stagingDir.deleteRecursively()
        }
        install?.let { putMeta(INSTALL, it) }
        putMeta(LAST_RESTORE, "${Instant.now()}|${staged.archiveId}|${staged.case.name}")
    }

    /**
     * The benchmark rule of 14 §8.4, run on the phone: [runs] derivations at this service's
     * parameters with the native library, then [runs] with BouncyCastle. Random inputs; nothing
     * is stored. A series that cannot run (no native library, out of memory) reports why.
     */
    suspend fun benchmarkKdf(runs: Int = 10, onRun: (Int) -> Unit = {}): Pair<KdfSeries, KdfSeries> = withContext(Dispatchers.Default) {
        val random = SecureRandom()
        fun series(f: Argon2id, offset: Int): KdfSeries {
            val ms = mutableListOf<Long>()
            return try {
                repeat(runs) { i ->
                    val pw = ByteArray(24).also(random::nextBytes)
                    val salt = ByteArray(16).also(random::nextBytes)
                    val t0 = System.nanoTime()
                    f.derive(pw, salt, params.memoryKiB, params.iterations, params.parallelism, 32)
                    ms += (System.nanoTime() - t0) / 1_000_000
                    onRun(offset + i + 1)
                }
                KdfSeries(ms)
            } catch (e: OutOfMemoryError) {
                KdfSeries(ms, "OutOfMemoryError")
            }
        }
        val native = if (NativeArgon2id.isNative) series(NativeArgon2id, 0) else KdfSeries(emptyList(), "native library not loaded")
        native to series(BouncyCastleArgon2id, runs)
    }

    fun discard() {
        stagingDir.deleteRecursively()
    }

    suspend fun undoRestore(setBook: (String) -> Unit) = withContext(NonCancellable + Dispatchers.IO) {
        session.undoRestore()
        meta(BOOK)?.let(setBook)
    }

    fun deleteUndoSnapshot() {
        session.preRestoreFile.delete()
    }

    private class NullSink : java.io.OutputStream() {
        override fun write(b: Int) = Unit
        override fun write(b: ByteArray, off: Int, len: Int) = Unit
    }

    companion object {
        const val BMK = "backup_bmk"
        const val SLOT = "backup_slot"
        const val SLOT_KIND = "backup_slot_kind"
        const val LAST_EXPORT = "backup_last_export"
        const val LAST_RESTORE = "backup_last_restore"
        const val LINEAGE = "lineage_id"
        const val INSTALL = "install_id"
        const val GENERATION = "data_generation"
        const val BOOK = "book_currency"

        /** Facts compared between the live database at export and the staged database at restore. */
        fun summarize(query: (String) -> Cursor, device: String?): BookSummary {
            val tables = query(
                "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                    "AND name NOT IN ('room_master_table', 'android_metadata') ORDER BY name",
            ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
            val counts = tables.associateWith { t -> query("SELECT COUNT(*) FROM \"$t\"").use { it.moveToFirst(); it.getLong(0) } }
            val book = query("SELECT value FROM meta WHERE key = 'book_currency'").use { if (it.moveToFirst()) it.getString(0) else null }
                ?: throw RestoreFailed("LEDGER")
            val netWorth = query(
                """SELECT COALESCE(SUM(CASE a.type WHEN 'ASSET' THEN 1 WHEN 'LIABILITY' THEN -1 ELSE 0 END *
                          CASE l.side WHEN 'D' THEN l.book_amount_minor ELSE -l.book_amount_minor END), 0)
                   FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id JOIN account a ON a.id = l.account_id
                   WHERE e.status = 'POSTED'""",
            ).use { it.moveToFirst(); it.getLong(0) }
            val (first, last) = query("SELECT MIN(entry_date), MAX(entry_date) FROM journal_entry WHERE status = 'POSTED'").use {
                it.moveToFirst()
                (if (it.isNull(0)) null else it.getString(0)) to (if (it.isNull(1)) null else it.getString(1))
            }
            return BookSummary(book, netWorth, counts, first, last, device)
        }

        fun hex(b: ByteArray): String = b.joinToString("") { "%02x".format(it) }

        fun unhex(s: String): ByteArray {
            require(s.length % 2 == 0)
            return ByteArray(s.length / 2) { s.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
        }

        fun sha256(input: InputStream): String = input.use {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(65_536)
            while (true) {
                val n = it.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
            hex(md.digest())
        }

        /** Words of a generated passphrase, for display. */
        fun generate(): List<String> = Passphrase.generate()
    }
}
