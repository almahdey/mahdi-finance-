# MAHDI FINANCE — FINAL ENGINEERING SPECIFICATION ADDENDUM

Version 1.0 — Approved Product Decisions

> Source: supplied by the product owner on 2026-12-13. Stored verbatim as the
> authoritative requirements source for `REQUIREMENTS_TRACEABILITY.md`.
> This document supplements and overrides conflicting UI, security, accounting,
> and architecture decisions in the original MAHDI FINANCE master prompt.
> **The original master prompt is not present in this repository.** The file
> `MASTER_PROMPT.md` added on 2026-12-14 contains this same addendum text — see
> `docs/spec/README.md`.

The following requirements are mandatory.

## 1. APPROVED PRODUCT CONFIGURATION

Product: MAHDI FINANCE.

Platform: Native Android APK.

Design:

- Dark Premium.
- Charcoal and graphite backgrounds.
- Restrained gold accents.
- Professional wealth-management visual identity.
- Clear financial typography.
- Interactive financial charts.
- Minimal visual clutter.

Languages:

- Arabic.
- English.
- Complete RTL/LTR support.
- Runtime language switching without losing data.

Security:

- Biometric authentication.
- Independent application PIN.
- Local encrypted database.
- Android Keystore key protection.
- Configurable automatic locking.

Storage:

- Local-first.
- Full offline functionality for core features.
- Optional Google Drive integration.

## 2. ACCOUNTING CORRECTION — CRITICAL

Implement accrual-based double-entry accounting with separate cash-flow reporting.

Correct wage accounting:

When work is performed and income is earned but unpaid:

Debit: Employment Receivable.
Credit: Wage Income.

When the employer pays:

Debit: Cash or Bank.
Credit: Employment Receivable.

Do not recognize income twice.

Expected income without completed work must not create earned income or available cash.

Income advances:

When an advance is received:

Debit: Cash.
Credit: Income Advance Liability.

When earned wages are received:

Debit: Cash.
Credit: Employment Receivable.

When the advance is repaid:

Debit: Income Advance Liability.
Credit: Cash.

Maintain a separate Income Advance Bridge interface.

The advance must never be classified as earned income or duplicated in net worth calculations.

Investment purchases:

Debit: Investment Asset.
Credit: Cash.

Investment sales must remove the appropriate carrying value and separately recognize realized gains or losses.

Unrealized valuation changes must remain distinct from cash returns and realized gains.

Transfers between owned accounts must not create income or expenses.

Every journal entry must balance.

## 3. FINANCIAL DATA PRECISION

Never use Float or Double for monetary calculations.

Use precise decimal arithmetic or integer minor-unit representations with currency-specific precision.

Support different currency decimal conventions.

Store historical exchange rates.

Do not recalculate historical transaction values using today's exchange rate.

Preserve the original transaction currency and the applicable conversion rate.

Support user-defined base currency.

## 4. SECURITY SPECIFICATION

Use Android BiometricPrompt.

Implement an independent application PIN.

Never store the PIN in plaintext.

Use a secure password hashing method with appropriate salt and work factor.

Protect encryption keys using Android Keystore.

Encrypt the local financial database using a tested database encryption solution, preferably SQLCipher with a compatible Room integration.

Protect backup archives using a separate backup encryption key.

Do not assume biometric authentication is encryption.

Do not assume PIN protection alone secures database contents.

Implement configurable automatic locking, sensitive-content protection in recent-app previews, and secure error handling.

## 5. GOOGLE DRIVE SPECIFICATION

Implement Google Drive backup using the application-specific App Data Folder where appropriate.

Use explicit OAuth authorization.

The application must not require Google Drive to operate.

Implement:

- Manual backup.
- Scheduled backup.
- Encrypted archive creation.
- Upload verification.
- Backup metadata.
- Version history.
- Restore preview.
- Restore confirmation.
- Conflict detection.
- Safe restoration.
- Integrity checks.

Provide a separate manual export option for user-accessible Drive files.

Never overwrite a newer local database silently.

Never delete local records when backup or restoration fails.

Document backup-key recovery and loss scenarios.

## 6. FINAL UI DECISIONS

Use five primary navigation destinations:

1. Dashboard.
2. Analytics.
3. Quick Add.
4. Financial Calendar.
5. More.

Quick Add must support:

- Income.
- Expense.
- Transfer.
- Work session.
- Debt.
- Investment.
- Income advance.

All major modules must remain accessible through the navigation system.

The Dashboard must show actual database-derived information, not placeholder financial calculations.

Support hiding balances and configuring dashboard cards.

## 7. FINANCIAL POSITION DEFINITIONS

Display these metrics separately:

Net Worth:
Total Assets minus Total Liabilities.

Available Cash:
Cash and cash-equivalent balances minus relevant reserved allocations and near-term commitments, using explicit calculation rules.

Restricted or Allocated Funds:
Funds earmarked for goals or budgets, without treating allocations as additional assets or liabilities.

Forecast Cash:
A scenario-based projection that must never be presented as current actual cash.

Do not combine these concepts.

## 8. FINANCIAL INTELLIGENCE RULES

The financial calculation engine must operate independently of AI.

AI must not invent financial data, balances, market prices, or transaction history.

Every analytical recommendation must reference actual source records or clearly identified assumptions.

AI-generated actions must require user confirmation before modifying financial data.

Support deterministic local financial reports without external API access.

Any external AI integration must be optional, disabled by default, and documented in the privacy settings.

## 9. IMPLEMENTATION GOVERNANCE

Use the approved project phases.

Before implementation, deliver:

- System architecture.
- ER diagram.
- Chart of accounts.
- Accounting workflows.
- Navigation map.
- Screen inventory.
- Security architecture.
- Google Drive architecture.
- Test strategy.
- Development estimates.

The user must approve Phase 0 before implementation.

Maintain:

- PROJECT_STATUS.md
- TECHNICAL_DECISIONS.md
- TEST_REPORT.md
- REQUIREMENTS_TRACEABILITY.md

Every requirement must be mapped to its implementation and verification test.

Do not claim a feature is complete unless its actual implementation and tests are verified.

## 10. FINAL DELIVERY

Deliver a genuinely installable APK.

Provide source code, release instructions, database documentation, user documentation, test results, and backup restoration instructions.

Verify the APK build and installation.

Do not provide fabricated completion reports or pretend that unimplemented features are operational.

BEGIN WITH PHASE 0 ONLY.

Produce the full engineering blueprint and request approval before starting implementation.
