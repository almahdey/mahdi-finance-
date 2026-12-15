package com.mahdi.finance.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Schema v1 (02_DATA_MODEL_ERD). Money columns are INTEGER minor units; rates, prices and
 * quantities are canonical decimal TEXT. REAL is never used.
 */

@Entity(tableName = "meta")
data class MetaEntity(@PrimaryKey val key: String, val value: String)

@Entity(tableName = "setting")
data class SettingEntity(@PrimaryKey val key: String, val value: String)

@Entity(tableName = "currency")
data class CurrencyEntity(
    @PrimaryKey val code: String,
    val exponent: Int,
    val symbol: String,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    @ColumnInfo(name = "is_active") val isActive: Boolean,
    val locked: Boolean,
)

/** 1 unit of [quoteCode] = [rate] units of [baseCode] (book currency). */
@Entity(tableName = "fx_rate", indices = [Index(value = ["quote_code", "rate_date"])])
data class FxRateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "base_code") val baseCode: String,
    @ColumnInfo(name = "quote_code") val quoteCode: String,
    val rate: String,
    @ColumnInfo(name = "rate_date") val rateDate: String,
    val source: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(tableName = "counterparty")
data class CounterpartyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val name: String,
    val kind: String,
    val note: String? = null,
    @ColumnInfo(name = "default_rate_minor") val defaultRateMinor: Long? = null,
    @ColumnInfo(name = "default_currency") val defaultCurrency: String? = null,
    val archived: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "account",
    indices = [Index(value = ["code"], unique = true), Index(value = ["counterparty_id"])],
)
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val code: String,
    @ColumnInfo(name = "name_en") val nameEn: String,
    @ColumnInfo(name = "name_ar") val nameAr: String,
    val type: String,
    val subtype: String,
    @ColumnInfo(name = "parent_code") val parentCode: String?,
    @ColumnInfo(name = "currency_code") val currencyCode: String?,
    @ColumnInfo(name = "counterparty_id") val counterpartyId: Long?,
    @ColumnInfo(name = "is_liquid") val isLiquid: Boolean,
    @ColumnInfo(name = "is_restricted") val isRestricted: Boolean,
    @ColumnInfo(name = "is_placeholder") val isPlaceholder: Boolean,
    @ColumnInfo(name = "is_system") val isSystem: Boolean,
    val archived: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "journal_entry",
    indices = [Index("entry_date"), Index("txn_id"), Index("reversal_of_id"), Index(value = ["source_type", "source_id"])],
)
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    @ColumnInfo(name = "entry_no") val entryNo: Long,
    @ColumnInfo(name = "entry_date") val entryDate: String,
    val kind: String,
    val description: String,
    val status: String,
    @ColumnInfo(name = "reversal_of_id") val reversalOfId: Long?,
    @ColumnInfo(name = "source_type") val sourceType: String?,
    @ColumnInfo(name = "source_id") val sourceId: Long?,
    @ColumnInfo(name = "txn_id") val txnId: Long?,
    @ColumnInfo(name = "is_system_correction") val isSystemCorrection: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "posted_at") val postedAt: Long?,
)

@Entity(
    tableName = "journal_line",
    indices = [Index("entry_id"), Index(value = ["account_id", "currency_code"])],
)
data class JournalLineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "entry_id") val entryId: Long,
    @ColumnInfo(name = "line_no") val lineNo: Int,
    @ColumnInfo(name = "account_id") val accountId: Long,
    val side: String,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    val rate: String?,
    @ColumnInfo(name = "book_amount_minor") val bookAmountMinor: Long,
    @ColumnInfo(name = "asset_id") val assetId: Long? = null,
    @ColumnInfo(name = "quantity_atomic") val quantityAtomic: String? = null,
    val memo: String? = null,
)

/** The logical transaction the user sees (W-20). Summary columns are denormalized for lists. */
@Entity(tableName = "txn", indices = [Index("txn_date"), Index("updated_at")])
data class TxnEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    @ColumnInfo(name = "user_type") val userType: String,
    @ColumnInfo(name = "current_version") val currentVersion: Int,
    @ColumnInfo(name = "txn_date") val txnDate: String,
    val title: String,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "book_amount_minor") val bookAmountMinor: Long,
    @ColumnInfo(name = "account_id") val accountId: Long?,
    @ColumnInfo(name = "counter_account_id") val counterAccountId: Long?,
    val direction: Int,
    val note: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(tableName = "txn_version", indices = [Index(value = ["txn_id", "version"], unique = true)])
data class TxnVersionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "txn_id") val txnId: Long,
    val version: Int,
    @ColumnInfo(name = "form_snapshot_json") val formSnapshotJson: String,
    @ColumnInfo(name = "entry_id") val entryId: Long?,
    @ColumnInfo(name = "reversal_entry_id") val reversalEntryId: Long?,
    val reason: String,
    @ColumnInfo(name = "changed_at") val changedAt: Long,
)

@Entity(tableName = "work_session", indices = [Index(value = ["counterparty_id", "work_date"]), Index("status")])
data class WorkSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    @ColumnInfo(name = "counterparty_id") val counterpartyId: Long,
    @ColumnInfo(name = "work_date") val workDate: String,
    @ColumnInfo(name = "start_minute") val startMinute: Int?,
    @ColumnInfo(name = "end_minute") val endMinute: Int?,
    @ColumnInfo(name = "break_minutes") val breakMinutes: Int,
    @ColumnInfo(name = "worked_minutes") val workedMinutes: Long,
    /** Snapshot of the hourly rate at the time of the session; never re-priced. */
    @ColumnInfo(name = "rate_amount_minor") val rateAmountMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "gross_minor") val grossMinor: Long,
    val status: String,
    @ColumnInfo(name = "txn_id") val txnId: Long?,
    val note: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(tableName = "income_advance", indices = [Index("counterparty_id")])
data class IncomeAdvanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    @ColumnInfo(name = "counterparty_id") val counterpartyId: Long,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "settlement_method") val settlementMethod: String,
    @ColumnInfo(name = "expected_settlement_date") val expectedSettlementDate: String?,
    @ColumnInfo(name = "received_date") val receivedDate: String,
    @ColumnInfo(name = "txn_id") val txnId: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(tableName = "debt", indices = [Index("counterparty_id")])
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val direction: String,
    @ColumnInfo(name = "counterparty_id") val counterpartyId: Long,
    @ColumnInfo(name = "account_id") val accountId: Long,
    @ColumnInfo(name = "principal_minor") val principalMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "due_date") val dueDate: String?,
    val note: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(tableName = "goal")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "target_minor") val targetMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "target_date") val targetDate: String?,
    val status: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

/** Earmark of liquid funds for a goal or budget. Never references journal tables (INV-08). */
@Entity(tableName = "allocation", indices = [Index("goal_id"), Index("source_account_id")])
data class AllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "goal_id") val goalId: Long?,
    @ColumnInfo(name = "budget_id") val budgetId: Long?,
    @ColumnInfo(name = "source_account_id") val sourceAccountId: Long,
    @ColumnInfo(name = "amount_minor") val amountMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "released_at") val releasedAt: Long?,
)

@Entity(tableName = "budget", indices = [Index("expense_account_id")])
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "expense_account_id") val expenseAccountId: Long,
    @ColumnInfo(name = "limit_minor") val limitMinor: Long,
    @ColumnInfo(name = "currency_code") val currencyCode: String,
    val period: String,
    val active: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(tableName = "asset", indices = [Index(value = ["account_id"], unique = true)])
data class AssetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val name: String,
    @ColumnInfo(name = "asset_class") val assetClass: String,
    val decimals: Int,
    @ColumnInfo(name = "quote_currency") val quoteCurrency: String,
    @ColumnInfo(name = "cost_method") val costMethod: String,
    @ColumnInfo(name = "account_id") val accountId: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(tableName = "investment_lot", indices = [Index("asset_id")])
data class InvestmentLotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "asset_id") val assetId: Long,
    @ColumnInfo(name = "acquired_date") val acquiredDate: String,
    @ColumnInfo(name = "quantity_atomic") val quantityAtomic: String,
    @ColumnInfo(name = "remaining_quantity_atomic") val remainingQuantityAtomic: String,
    @ColumnInfo(name = "cost_minor") val costMinor: Long,
    @ColumnInfo(name = "remaining_cost_minor") val remainingCostMinor: Long,
    @ColumnInfo(name = "cost_book_minor") val costBookMinor: Long,
    @ColumnInfo(name = "remaining_cost_book_minor") val remainingCostBookMinor: Long,
    @ColumnInfo(name = "txn_id") val txnId: Long?,
)

@Entity(tableName = "asset_price", indices = [Index(value = ["asset_id", "observed_at"])])
data class AssetPriceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "asset_id") val assetId: Long,
    @ColumnInfo(name = "quote_currency") val quoteCurrency: String,
    val price: String,
    @ColumnInfo(name = "observed_at") val observedAt: Long,
    val source: String,
)

@Entity(tableName = "audit_log")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val action: String,
    val entity: String,
    @ColumnInfo(name = "entity_id") val entityId: Long?,
    @ColumnInfo(name = "detail_json") val detailJson: String?,
)
