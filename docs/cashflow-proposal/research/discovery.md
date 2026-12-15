# Discovery notes (code inspected at 287513d; no code changed)

## D1 Multi-currency wage bug — ROOT CAUSE ESTABLISHED
- Accrual: LedgerService WorkForm → subAccount(employer, EMPLOYMENT_RECEIVABLE, form.currency) — receivable in the WAGE currency (USD for $25/h). Workflows.workAccrual Dr receivable(USD) / Cr wage income.
- Receipt: LedgerService WagePaymentForm → `cpCcy = ccy(depositAccountId)`; receivable looked up/created in the DEPOSIT account's currency. Paid into an IQD account → IQD receivable (new, balance 0).
- Workflows.wageSettlement uses ONE currency (the receivable's) for every line; `open = max(0, balance(receivable))` = 0 → whole receipt is "over" → LedgerError.OVERPAYMENT_UNCLASSIFIED (UI: "exceeds what is owed").
- UI (ui/screens/Forms.kt WAGE_PAYMENT) mirrors it: rec = receivable with currencyCode == deposit unit → shows "Earned, not yet paid: IQD 0" while USD 1,750 is open; total > open → overpayment chips ADVANCE / BONUS / REFUNDABLE.
- Consequences if the user picks a chip: BONUS → IQD amount posted as extra income while the USD receivable stays open → earned income double-counted; ADVANCE → a fake liability; REFUNDABLE → misclassified. Workaround today: deposit into a USD account then exchange — forces manual conversion (the owner's complaint).
- Fix (implementation phase): engine workflow `wageSettlementCross(receivable USD, deposit IQD, receivedIQD, settledUSD, rate)`: Dr deposit IQD (value = IQD), Cr receivable USD for the settled USD amount at its carrying book value, difference → realized FX gain/loss (accounts exist: FX gain/loss per Position.kt pools). UI derives settledUSD = receivedIQD ÷ rate (user-confirmable), shows entitlement / received / remaining / book equivalents. Golden tests for 70 h × $25 = $1,750 paid fully/partly in IQD at 1,310 and at a different rate than accrual.
- Related: AdvanceForm/AdvanceRepayForm also key the ADVANCE_LIABILITY sub-account by deposit currency (same pattern; review).

## D2 Back navigation — architecture & likely causes (needs on-device repro to confirm)
- One NavHost; primary tabs use goTab(): popUpTo(start){saveState} + launchSingleTop + restoreState → any tab switch collapses to [Home, tab]; back from a tab = Home.
- Quick Add is an overlay outside the nav graph with one BackHandler (closes everything); its pickers are Sheets with their own BackHandler (precedence by registration order).
- Older screens (Forms, Accounts, Work, Plans, Backup) are routes with MfTopBar back → popBackStack; Material AlertDialogs for confirmations; DropdownMenus/Pickers as dialogs.
- No dirty-form guard; no explicit back-priority contract; predictive back (targetSdk 37) gives a system "go home" preview at the root.
- Root cause can't be proven without reproducing; candidates: tab-root collapse (popUpTo start), overlay vs sheet handler ordering, forms launched from overlays (Quick Add "More kinds" closes overlay then navigates), detail sheet state surviving navigation.

## D3 Security restrictions
- MainActivity: FLAG_SECURE + setRecentsScreenshotEnabled(false) (blocks screenshots/recents preview); SecurityDeviceTest.windowIsSecure asserts it. Spec 07 §3 requires it → needs a decision-log change.
- App lock already optional and OFF by default (this redesign); encryption unchanged (SQLCipher, Keystore-wrapped DEK, Argon2id PIN wrap).

## D4 Number formatting
- Quick Add keypad display groups thousands. Legacy forms' AmountField (components/Components.kt) is a plain OutlinedTextField: no grouping while typing, label shows code. Need a grouping input transformation with cursor mapping (Compose OutputTransformation / VisualTransformation OffsetMapping), IQD 0 decimals, USD 2.

## D5 Currency model
- Book (accounting) currency fixed at setup; every journal line stores amount + currency + book value (trigger trg_line_book_ccy_identity). Changing it rewrites history → do NOT. Add a separate *reporting/display* currency converted at the latest rate for presentation.
- Account currency: accounts have one currency; posted lines immutable (triggers). Changing currency only safe for accounts with no postings; otherwise guided "move to a new account in the other currency" (exchange + archive), preserving history.
- Pickers for currency are dialogs today (Forms/Accounts/Plans) → radio chips.

## D6 Identity
- applicationId/namespace com.mahdi.finance (not user-facing except App info). Changing applicationId = a different app; data stays with the old one → only via backup/restore. Recommend keeping applicationId for continuity now; decide before any store listing.
- User-facing "MAHDI FINANCE": app_name, Brand() wordmark, bk_err_not_backup, unlock_biometric_title, backup filename "mahdi-finance-<date>.mfbk", KDF benchmark text. Internal: Theme.Mahdi, MahdiApp, package names, MAHDI_SIGNING_SEED (rename to a neutral secret name).
- Signing: MAHDI_SIGNING_SEED unset → every build differently signed → updates need uninstall (data loss without backup). Upgrade continuity requires a stable signing key FIRST.

## D7 Gaps vs the requested scope (schema additions needed later)
- No recurring rules / expected income / scenarios (Forecast) — only dated debts, advances, planned work sessions, goal dates.
- No attachments. No reimbursable-claim entity (can map to RECEIVABLE_OTHER per employer + a claim table).
- Investments: assets (STOCK/FUND/DIGITAL…), FIFO lots, recorded prices; net worth at cost; property as FIXED_ASSET with a "kind" setting. No exchange/market entity (ISX listings), no corporate actions, no ownership-% assets (private business).
- Reporting/display currency: none.
