package com.mahdi.finance

import android.database.Cursor
import com.mahdi.finance.data.backup.BackupService
import com.mahdi.finance.security.SessionManager
import org.json.JSONObject
import java.security.MessageDigest

/**
 * A fingerprint of the open book: per-table SHA-256 over every row (all columns, sorted),
 * balances per account and currency, the trial balance, and SQLite's integrity check.
 * Device-local bookkeeping keys in meta legitimately differ after a restore and are left out.
 */
object DbState {
    fun of(session: SessionManager): JSONObject {
        val db = session.requireDb().openHelper.readableDatabase
        val tables = db.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT IN ('room_master_table', 'android_metadata') ORDER BY name",
        ).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
        val hashes = JSONObject()
        for (t in tables) {
            val md = MessageDigest.getInstance("SHA-256")
            val where = if (t == "meta") " WHERE key NOT IN ('install_id', 'backup_last_export', 'backup_last_restore')" else ""
            val n = db.query("SELECT * FROM \"$t\" LIMIT 0").use { it.columnCount }
            db.query("SELECT * FROM \"$t\"$where ORDER BY ${(1..n).joinToString(",")}").use { c ->
                while (c.moveToNext()) {
                    for (i in 0 until c.columnCount) {
                        val v = when (c.getType(i)) {
                            Cursor.FIELD_TYPE_NULL -> "N"
                            Cursor.FIELD_TYPE_INTEGER -> "I" + c.getLong(i)
                            Cursor.FIELD_TYPE_FLOAT -> "F" + c.getDouble(i)
                            Cursor.FIELD_TYPE_BLOB -> "B" + BackupService.hex(c.getBlob(i))
                            else -> "S" + c.getString(i)
                        }
                        md.update(v.toByteArray())
                        md.update(0)
                    }
                    md.update(byteArrayOf(1))
                }
            }
            hashes.put(t, BackupService.hex(md.digest()))
        }
        val balances = JSONObject()
        db.query(
            """SELECT account_id, currency_code, SUM(CASE side WHEN 'D' THEN amount_minor ELSE -amount_minor END),
                      SUM(CASE side WHEN 'D' THEN book_amount_minor ELSE -book_amount_minor END)
               FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id WHERE e.status = 'POSTED'
               GROUP BY account_id, currency_code ORDER BY account_id, currency_code""",
        ).use { c -> while (c.moveToNext()) balances.put("${c.getLong(0)}/${c.getString(1)}", "${c.getLong(2)}/${c.getLong(3)}") }
        val trial = db.query(
            """SELECT COALESCE(SUM(CASE side WHEN 'D' THEN book_amount_minor ELSE -book_amount_minor END), 0)
               FROM journal_line l JOIN journal_entry e ON e.id = l.entry_id WHERE e.status = 'POSTED'""",
        ).use { it.moveToFirst(); it.getLong(0) }
        val integrity = db.query("PRAGMA integrity_check").use { it.moveToFirst(); it.getString(0) }
        return JSONObject().put("tables", hashes).put("balances", balances).put("trial_balance", trial).put("integrity", integrity)
    }
}
