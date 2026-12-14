# 09 — Financial Intelligence Rules

Addendum §8. There are two layers. Only the first is required for the app to be complete.

| Layer | Where | Network | Default | Can write financial data? |
|---|---|---|---|---|
| **Deterministic engine** (reports, metrics, insight rules) | `:core:reporting` (pure Kotlin) | None | Always on | No; read-only |
| **External AI assistant** (optional) | `:core:ai` | Yes (user-configured provider) | **Off** | No. It can only create `suggestion` rows. The user confirms; `PostingService` validates and posts. |

## 1. Deterministic insight rules (local, no AI)

Each insight is a pure function: `(snapshot) → Insight?`.

```kotlin
data class Insight(
  val ruleId: String,              // e.g. "INS-RCV-AGE"
  val severity: Severity,          // INFO, ATTENTION, WARNING
  val messageKey: String,          // localized template
  val figures: Map<String, Money>, // the numbers quoted in the message
  val sources: List<SourceRef>,    // entry/session/rate/price IDs (required, non-empty)
  val assumptions: List<Assumption>// explicit, e.g. "horizon = 30 days"
)
```

Initial rule set (Phase 7):

| Rule | Trigger | Sources cited |
|---|---|---|
| INS-RCV-AGE | Employment receivable older than N days (default 30) | Work sessions + accrual entries |
| INS-ADV-GAP | Advance outstanding > earned unpaid for that source (uncovered gap) | Advance receipt entry, receivable lines |
| INS-AC-NEG | Available Cash < 0, or projected < 0 within the horizon (Base scenario) | Liquid balances, commitments, scenario assumptions |
| INS-OVERALLOC | Allocations > liquid balances | Allocation rows, balances |
| INS-CAT-SPIKE | Category spend this month > 3-month median × 1.3 (and above a minimum amount) | Expense lines in both periods |
| INS-BUDGET | Budget line ≥ 80% / 100% used | Budget line + expense lines |
| INS-RATE-STALE | A held currency's latest rate older than 7 days | `fx_rate` row |
| INS-PRICE-STALE | A holding valued with a stale price (digital assets > 24 h, others > 7 days) or at cost | `asset_price` row |
| INS-CONCENTRATION | One asset (e.g. BTC) > X% of net worth (default 40%) | Valuation snapshot + prices |
| INS-DEBT-DUE | Installment due within 7 days or overdue | Installment + debt |
| INS-DOUBLE | Income override flagged as a possible double count (W-02) | Both entries |
| INS-NO-BACKUP | No verified backup in 30 days | `backup_record` |

**Rule constraints (§8):**

- `sources` must be non-empty; this is enforced at construction (throws otherwise). An insight without sources cannot exist.
- Thresholds are explicit `assumptions` and are displayed.
- Tapping an insight opens its sources.

## 2. Optional external AI (Phase 9, decision D-12)

| §8 requirement | Design |
|---|---|
| Optional, disabled by default | `setting.ai_enabled = false` on install. The module is not initialised and makes no network calls unless the user enables it in S-90. |
| Documented in privacy settings | S-90 states: what is sent (aggregated snapshot fields), to whom (the provider the user configured), when (only on an explicit "Ask" action), retention (per the provider's policy, linked), and how to disable it. |
| Must not invent data | The prompt contains a **closed data snapshot**: balances, totals and IDs from `:core:reporting`. Responses must use a strict JSON schema in which every number references a snapshot field or a source ID. The parser rejects any figure that does not match a snapshot value or an explicitly labelled assumption. Market prices are never accepted from the AI. |
| Recommendations cite sources | Each AI recommendation is rendered only if its `sources` resolve to existing records; otherwise it is dropped and logged as "unverifiable". |
| Actions need user confirmation | An AI proposal such as "record this expense" becomes a `suggestion` (PROPOSED). The user sees a pre-filled Quick Add form; only *Confirm* posts, via the normal validation. Accept/reject is recorded in the audit log. |
| Deterministic reports without external APIs | All reports and insights in §1 run offline. AI is an add-on, never a dependency. |
| Data preview | Before the first request (and from a toggle later), the user sees exactly what will be sent. |
| Credentials | The provider API key is entered by the user, stored only inside the encrypted DB, and never logged. |

**Product owner decision:** the provider and model choice for Phase 9 is deferred. Phase 9 can also be dropped from v1 without affecting any other requirement.
