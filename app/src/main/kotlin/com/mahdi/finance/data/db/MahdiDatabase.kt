package com.mahdi.finance.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        MetaEntity::class, SettingEntity::class, CurrencyEntity::class, FxRateEntity::class,
        CounterpartyEntity::class, AccountEntity::class, JournalEntryEntity::class, JournalLineEntity::class,
        TxnEntity::class, TxnVersionEntity::class, WorkSessionEntity::class, IncomeAdvanceEntity::class,
        DebtEntity::class, GoalEntity::class, AllocationEntity::class, BudgetEntity::class,
        AssetEntity::class, InvestmentLotEntity::class, AssetPriceEntity::class, AuditLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MahdiDatabase : RoomDatabase() {
    abstract fun ref(): RefDao
    abstract fun accounts(): AccountDao
    abstract fun ledger(): LedgerDao
    abstract fun txns(): TxnDao
    abstract fun work(): WorkDao
    abstract fun plan(): PlanDao

    companion object {
        const val NAME = "mahdi.db"

        @Volatile private var nativeLoaded = false

        /**
         * Opens (or creates) the SQLCipher database with the raw 256-bit DEK (07 §1). The key is
         * passed as SQLCipher's raw-key literal x'…' so no extra KDF runs. Throws if the key is wrong.
         */
        fun loadNative() {
            if (!nativeLoaded) {
                System.loadLibrary("sqlcipher")
                nativeLoaded = true
            }
        }

        fun open(context: Context, dek: ByteArray, name: String = NAME): MahdiDatabase {
            loadNative()
            val key = rawKeyLiteral(dek)
            val db = Room.databaseBuilder(context.applicationContext, MahdiDatabase::class.java, name)
                .openHelperFactory(SupportOpenHelperFactory(key))
                .addCallback(LedgerTriggers)
                // Single connection: SQLCipher needs the key for every pooled connection, and the
                // factory clears its copy after the first open.
                .setJournalMode(RoomDatabase.JournalMode.TRUNCATE)
                .build()
            try {
                db.openHelper.writableDatabase.query("SELECT count(*) FROM sqlite_master").use { it.moveToFirst() }
            } catch (t: Throwable) {
                db.close()
                throw t
            }
            return db
        }

        fun exists(context: Context): Boolean = context.getDatabasePath(NAME).exists()

        fun delete(context: Context) {
            context.deleteDatabase(NAME)
        }

        /** The same literal as text, for `ATTACH … KEY ?` bind arguments. */
        fun rawKeyText(key: ByteArray): String = String(rawKeyLiteral(key), Charsets.US_ASCII)

        internal fun rawKeyLiteral(dek: ByteArray): ByteArray {
            require(dek.size == 32)
            val hex = "0123456789ABCDEF"
            val buf = ByteArray(67)
            buf[0] = 'x'.code.toByte()
            buf[1] = '\''.code.toByte()
            for (i in dek.indices) {
                val v = dek[i].toInt() and 0xFF
                buf[2 + 2 * i] = hex[v ushr 4].code.toByte()
                buf[3 + 2 * i] = hex[v and 0x0F].code.toByte()
            }
            buf[66] = '\''.code.toByte()
            return buf
        }
    }
}

/**
 * Ledger guarantees enforced by SQLite itself (02 §4.2): T0–T4 plus column CHECK rules that
 * Room cannot declare. Verbatim from the approved data model.
 */
object LedgerTriggers : RoomDatabase.Callback() {
    val SQL: List<String> = listOf(
        """CREATE TRIGGER IF NOT EXISTS trg_entry_insert_draft_only
           BEFORE INSERT ON journal_entry WHEN NEW.status <> 'DRAFT'
           BEGIN SELECT RAISE(ABORT, 'LEDGER_POST_VIA_DRAFT_ONLY'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_entry_post_balanced
           BEFORE UPDATE OF status ON journal_entry
           WHEN NEW.status = 'POSTED' AND OLD.status = 'DRAFT'
           BEGIN
             SELECT RAISE(ABORT, 'LEDGER_UNBALANCED') WHERE
                (SELECT COALESCE(SUM(CASE side WHEN 'D' THEN book_amount_minor ELSE -book_amount_minor END), 0)
                   FROM journal_line WHERE entry_id = NEW.id) <> 0
             OR (SELECT COUNT(*) FROM journal_line WHERE entry_id = NEW.id) < 2
             OR ((SELECT COUNT(DISTINCT currency_code) FROM journal_line WHERE entry_id = NEW.id) = 1
                 AND (SELECT SUM(CASE side WHEN 'D' THEN amount_minor ELSE -amount_minor END)
                        FROM journal_line WHERE entry_id = NEW.id) <> 0);
           END""",
        """CREATE TRIGGER IF NOT EXISTS trg_entry_immutable BEFORE UPDATE ON journal_entry WHEN OLD.status = 'POSTED'
           BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_entry_no_delete BEFORE DELETE ON journal_entry WHEN OLD.status = 'POSTED'
           BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_line_no_update BEFORE UPDATE ON journal_line
           WHEN (SELECT status FROM journal_entry WHERE id = OLD.entry_id) = 'POSTED'
             OR (SELECT status FROM journal_entry WHERE id = NEW.entry_id) = 'POSTED'
           BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_line_no_delete BEFORE DELETE ON journal_line
           WHEN (SELECT status FROM journal_entry WHERE id = OLD.entry_id) = 'POSTED'
           BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_line_no_insert_into_posted BEFORE INSERT ON journal_line
           WHEN (SELECT status FROM journal_entry WHERE id = NEW.entry_id) = 'POSTED'
           BEGIN SELECT RAISE(ABORT, 'LEDGER_IMMUTABLE'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_line_book_ccy_identity BEFORE INSERT ON journal_line
           WHEN NEW.currency_code = (SELECT value FROM meta WHERE key = 'book_currency')
            AND NEW.amount_minor <> NEW.book_amount_minor
           BEGIN SELECT RAISE(ABORT, 'LEDGER_BOOK_CCY_MISMATCH'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_line_book_ccy_identity_upd BEFORE UPDATE ON journal_line
           WHEN NEW.currency_code = (SELECT value FROM meta WHERE key = 'book_currency')
            AND NEW.amount_minor <> NEW.book_amount_minor
           BEGIN SELECT RAISE(ABORT, 'LEDGER_BOOK_CCY_MISMATCH'); END""",
        // Column constraints (02 §4.1) as triggers, because Room entities cannot declare CHECK.
        """CREATE TRIGGER IF NOT EXISTS trg_line_check BEFORE INSERT ON journal_line
           WHEN NEW.amount_minor <= 0 OR NEW.book_amount_minor < 0 OR NEW.side NOT IN ('D', 'C')
           BEGIN SELECT RAISE(ABORT, 'LEDGER_LINE_CHECK'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_entry_status_check BEFORE UPDATE OF status ON journal_entry
           WHEN NEW.status NOT IN ('DRAFT', 'POSTED')
           BEGIN SELECT RAISE(ABORT, 'LEDGER_STATUS_CHECK'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_line_placeholder BEFORE INSERT ON journal_line
           WHEN (SELECT is_placeholder FROM account WHERE id = NEW.account_id) = 1
           BEGIN SELECT RAISE(ABORT, 'LEDGER_PLACEHOLDER_ACCOUNT'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_currency_exponent_locked BEFORE UPDATE OF exponent ON currency
           WHEN OLD.locked = 1 AND NEW.exponent <> OLD.exponent
           BEGIN SELECT RAISE(ABORT, 'CURRENCY_LOCKED'); END""",
        """CREATE TRIGGER IF NOT EXISTS trg_allocation_positive BEFORE INSERT ON allocation
           WHEN NEW.amount_minor <= 0
           BEGIN SELECT RAISE(ABORT, 'ALLOCATION_CHECK'); END""",
    )

    override fun onCreate(db: SupportSQLiteDatabase) {
        SQL.forEach { db.execSQL(it) }
    }

    override fun onOpen(db: SupportSQLiteDatabase) {
        // Idempotent: guarantees triggers exist even if a future migration recreated a table.
        SQL.forEach { db.execSQL(it) }
    }
}
