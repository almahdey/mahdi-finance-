# 12 — UX and Interaction Design ("Smart Financial Command Center")

Source: owner decision #5 (2026-12-14):

> "Ease of use is a top engineering priority. No rigid classic accounting interface. Dark Premium, interactive, modern, fluid, with considered animation, fast navigation, minimum steps to record a transaction, customizable dashboard. The user must feel they run a smart financial center, not old accounting software."

This document turns that into **measurable engineering requirements** (REQ-UX-xx). Each one has a target, a test method and a phase.

## 1. Principles

| # | Principle | Practical consequence |
|---|---|---|
| U1 | **The accounting engine is invisible by default.** | No Dr/Cr, account codes, "journal", "reversal" or "accrual" in the default UI. Plain-language glossary (§8). An **Advanced view** toggle (Settings, default off) reveals the journal, accounting lines and version history. |
| U2 | **Amount first, decisions later.** | Quick Add opens directly on a numeric keypad. Everything else is pre-filled by deterministic smart defaults and changed only if wrong. |
| U3 | **Undo beats confirm.** | Reversible actions (save, edit, delete) happen immediately with a 10-second *Undo*. Confirmation dialogs only for irreversible/high-impact actions (restore, key rotation, data wipe). |
| U4 | **Every number is alive.** | Tap any figure to see how it was calculated and which records it comes from (also satisfies §8 traceability). |
| U5 | **Motion explains, never decorates.** | Animations show where things came from or went (shared elements, value changes). Nothing blocks input. "Remove animations" is honoured. |
| U6 | **Fast is a feature.** | Hard performance budgets (§6), measured in CI and on the owner's S25 Ultra. |
| U7 | **One hand, big screen.** | On a 6.9″ display, primary actions sit in the lower half (Quick Add, keypad, Save). Top areas are for reading only. |
| U8 | **Personal, not generic.** | The dashboard is user-arranged; presets exist for common profiles. |

## 2. Minimum-step targets (REQ-UX-01)

Taps are counted after unlock. Typing digits counts as one step.

| Task | Flow | Target |
|---|---|---|
| Expense in a frequent category | Quick Add → type amount → (predicted category already selected) → **Save** | **2 taps + digits** (3 if the category must be changed) |
| Expense in another currency | Same, plus a currency chip (IQD ⇄ USD) | 3 taps + digits |
| Log a standard work shift | Quick Add → **Work** → "Standard shift · Employer A · today" pre-filled → **Save** | **3 taps** |
| Employer payment | Calendar or notification "Employer A owes 1,000,000" → **Record payment** (amount and sessions pre-filled; advance offset suggested) → **Save** | **2–3 taps** |
| Transfer between own accounts | Quick Add → **Transfer** → amount → from/to (smart defaults) → **Save** | 3 taps + digits |
| Buy BTC/ETH | Quick Add → **Investment** → asset chip → amount (fiat or quantity) → **Save** | 4 taps + digits |
| Repeat a previous transaction | Swipe a transaction row → **Duplicate** → **Save** (date = today) | 2 taps |
| Edit a transaction | Tap row → **Edit** → change → **Save** (D-06, §4) | 2 taps + change |

Measured with scripted UI tests (step counter) and in usability sessions (§7).

## 3. Interaction design of key surfaces

### 3.1 Quick Add (S-30…S-37)

- **Opens instantly (≤ 150 ms)** as a bottom sheet with the keypad focused and the type chips on top: Expense (default) · Income · Transfer · Work · Debt · Investment · Advance. The last used type is remembered.
- **Keypad:**
  - large keys and a `000` key (Iraqi amounts are often in thousands);
  - inline calculator (`25,000 × 8`, `+`, `−`);
  - Arabic-Indic or Western digits per setting;
  - haptic tick on each key.
- **Smart defaults (deterministic, local, explainable — not AI):**
  - account = last used for that type;
  - category = most frequent for similar amount, time of day and weekday over the last 90 days (a frequency table);
  - employer = most recent;
  - date = today.
  - Each default shows a small "why" on long-press.
- **Inline validation** in plain language. The Save button is disabled with a reason instead of an error dialog.
- **Templates:** pin up to 8 favourites (e.g. "Generator subscription 50,000") as one-tap chips.
- Android **app shortcuts** (long-press the launcher icon): "Add expense", "Log work", "Transfer". They pass through the lock screen (biometric), then go straight to the form.

### 3.2 Dashboard — command center (S-10, S-11)

- **Hero zone:** Net Worth and Available Cash as two clearly separate figures, each with a 30-day sparkline. Swipe to reach Allocated and Forecast (still separate cards, never summed — §7 of the addendum).
- **Card grid:**
  - edit mode with long-press;
  - drag to reorder, resize (S / M / L), add from a card catalogue, remove;
  - presets "Worker", "Investor", "Minimal";
  - persisted in `dashboard_card`.
- **Card catalogue:** Net Worth · Available Cash · Allocated · Forecast · Owed to me (receivables) · Advance bridge · Upcoming 7 days · This month (earned vs spent) · Cash flow · Budgets · Portfolio (investments + digital assets, each with its own figures) · Debts · Insights · Recent.
- **Live updates:** after a save, affected figures animate to their new value (≤ 400 ms tween). No tween when balances are hidden or reduce-motion is on.
- **Privacy:** one-tap eye toggle; "Hide on launch" option.

### 3.3 Lists, search and details

- Transactions grouped by day with sticky headers and running daily totals. Infinite scroll at 120 Hz (paging).
- **Swipe actions:** edit, duplicate, delete (with undo). Long-press for multi-select (bulk categorize/delete).
- **Global search** (pull down on any list): amount, note, category, account, employer, asset — results in < 100 ms for 50k transactions (FTS index inside the encrypted DB).
- **Detail screens** open with a **shared-element transition** from the tapped row or card.

### 3.4 Charts (Analytics)

- Draw-in on first display (≤ 400 ms).
- Scrub with a finger: value bubble plus a **haptic tick at each data point**.
- Pinch/double-tap to change period. Tap a bar or slice to drill into source transactions.
- "View as table" toggle for accessibility.
- Forecast series are always dashed and labelled.

### 3.5 Navigation

- Bottom bar with the 5 destinations (§6 of the addendum), remembered per-tab scroll position and back stack.
- **Predictive back** with system animations; edge-to-edge (mandatory at target SDK 35+).
- Tab switch ≤ 100 ms.
- Adaptive layout (two panes on wide windows: DeX, landscape, split-screen). Android 17 removes the opt-out of resizability for apps targeting API 37, so this is required, not optional.

## 4. Seamless edit (D-06) — interaction contract

What the user experiences:

1. Tap a transaction → detail.
2. Tap **Edit** → the same form used to create it, pre-filled from the stored form snapshot.
3. Change anything (amount, date, category, account, type, currency, rate, employer…).
4. Tap **Save** → back to the list with the row updated and a 10-second **Undo**.

The user never sees reversal entries, account codes or "versions".

The rare cases that need a decision get **one plain-language question**, never an accounting one. Examples:

| Situation | What the user sees |
|---|---|
| Employer already paid more for a session than its new amount | "Employer A already paid 200,000 for this shift; the new amount is 150,000. What is the extra 50,000? [Advance for future work] [Bonus] [To be refunded]" |
| Later sales depend on this purchase (lot replay) | A one-line note under Save: "Profit on 2 later sales will be recalculated." No dialog. |
| The edit would make a later sale impossible (sold more than now bought) | Inline: "You sold 0.006 BTC after this purchase; the quantity can't be below 0.006 unless you also edit that sale." Save disabled. |

Internals (engine side, see `04_…` W-20): reversal + replacement, cascade replay, settlement re-linking and audit — all in one database transaction.

## 5. Visual and motion system (extends `06_…` §3)

| Element | Specification |
|---|---|
| Theme | Dark Premium tokens from `06_…` §3.1 (charcoal/graphite, restrained gold). Subtle depth through tonal elevation, not shadows. |
| Typography | IBM Plex Sans Arabic / Plex Sans with tabular figures. Hero figures 34–40 sp on the S25 Ultra. |
| Motion scheme | Spring-based (Compose `spring()`); exact Material 3 motion APIs pinned in P1 |
| Durations | Micro 100–150 ms (press, toggle) · standard 250–300 ms (sheet, card expand) · emphasized 400–500 ms (screen transition, chart draw-in) |
| Shared elements | List row → detail, dashboard card → module, Quick Add chip → form |
| Haptics | Key tick, save confirmation, chart data-point ticks, error buzz; respects system haptics settings |
| Reduce motion | System "Remove animations" (animator scale 0) → all transitions become instant; tested |
| Iconography | One consistent outlined set; direction-aware mirroring in RTL |
| Empty states | Illustrated, with a single primary action ("Add your first account"), never fake numbers |

## 6. Performance budgets (REQ-UX-03) *(Rev 2, owner B-10)*

The interaction targets are unchanged. Each one now belongs to exactly one of three layers, because they measure different things and fail for different reasons.

### 6.1 Layer A: UI response latency (gate)

This is the time from the input event (finger lift) to the end of the first frame that shows the result. No cryptography and no database open happen inside this window; the app is already unlocked.

| Interaction | Budget (median) |
|---|---|
| Tab switch | ≤ 100 ms |
| Quick Add sheet open (keypad focused) | ≤ 150 ms |
| Save → dashboard figures updated (includes the DB write transaction) | ≤ 200 ms |
| Search results (50k transactions, FTS) | ≤ 100 ms |
| Scrolling and animations | 120 fps target; < 1% janky frames |

**How it is measured**
- Start: the `deliverInputEvent` slice of the tap in the Perfetto system trace.
- End: the end of the first RenderThread `DrawFrame` after the app trace marker `MF:<interaction>:ready`. The marker is emitted when the target state is composed; for Save it is emitted after the DB commit.
- Jank is measured with Macrobenchmark `FrameTimingMetric`, using `frameOverrunMs` > 0.

### 6.2 Layer B: initialization (gate)

This covers process start, key derivation, the Keystore, the database open and the first query. Here cryptographic and I/O work is part of the measured time on purpose.

| Path | Budget (median) | Start → end |
|---|---|---|
| Cold start → lock screen visible | ≤ 600 ms | Process start → `timeToInitialDisplay` (Macrobenchmark `StartupTimingMetric`, `StartupMode.COLD`) |
| Biometric → dashboard fully rendered | ≤ 700 ms | `onAuthenticationSucceeded` → `reportFullyDrawn` |
| PIN → dashboard fully rendered | ≤ 1.2 s | Last PIN digit → `reportFullyDrawn` |

**Diagnostic component timings.** These are recorded every run but are **not gates**. Each is a trace section, so a missed budget can be traced to its cause:

| Section | What it covers |
|---|---|
| `MF:kdf.pin` | Argon2id PIN derivation, calibrated to 300–700 ms on device (`07_…` §5). Container reference for 64 MiB, t=3: 153–183 ms median (TEST_REPORT E-23) |
| `MF:keystore.unwrap` | Keystore unwrap |
| `MF:db.open` | SQLCipher open with the raw key, up to the first page read |
| `MF:dash.query` | First dashboard query |
| `MF:dash.compose` | First composition of the dashboard |

The component sums are reported beside the end-to-end figure. Component budgets are set at P3, from the first device measurement.

The backup-passphrase KDF (256 MiB, about 1–3 s) runs **only** during export setup and restore, never at unlock. It is benchmarked separately (`14_…` §8.4).

### 6.3 Layer C: end-to-end task completion

| Measure | Status | Method |
|---|---|---|
| Step count per task (§2) | **Gate** | Scripted UI test with a tap/screen counter; the result is deterministic |
| Scripted system time per task | Recorded and trended; not a gate | A UiAutomator script performs the §2 task with no think time. The figure is the sum of system latency only |
| Human time on task | Supplementary | Usability sessions (§7) |

### 6.4 Reproducible benchmark protocol: S25 Ultra release build

| Item | Fixed setting |
|---|---|
| Build | `benchmark` variant: release code path (R8 full mode, minified, non-debuggable, `profileable`), Baseline and Startup Profile installed. Gate runs use `CompilationMode.Partial(BaselineProfileMode.Require)`; one informative run uses `CompilationMode.None` |
| Dataset | A deterministic generator with a fixed seed: 50,000 transactions over 5 years, 12 accounts, IQD/USD, BTC/ETH, 40 categories, 2 employers. The generator version and the SHA-256 of its canonical output are recorded |
| Device record | Model, One UI/Android build, security patch, app commit SHA, battery % and temperature at start |
| Device state | Reboot, then 5 min idle. Airplane mode, plus Wi-Fi only if ADB over Wi-Fi is used. Power saving off; performance profile "Standard"; refresh rate "Adaptive"; brightness fixed; other apps force-stopped; battery ≥ 50% |
| Thermal | Before each iteration, wait until `PowerManager.currentThermalStatus == NONE` and battery temperature is < 35 °C |
| Runs | 1 warm-up (discarded) + **10 iterations** per scenario |
| Statistic | **Gate = median ≤ budget.** P90, min and max are reported. A P90 above 1.5× the budget is flagged for investigation; it is not a gate |
| Primary runner | Jetpack Macrobenchmark from a computer over USB or wireless ADB. The output JSON and Perfetto traces are committed under `benchmarks/<phase>/` |
| Fallback (no computer) | The owner performs the scripted scenarios by hand while on-device System Tracing (Developer options) records Perfetto traces. Because the app's `MF:` markers bound every measurement, human pacing does not affect Layer A or B values. The traces are analysed by the same `trace_processor` script |
| Biometric path | Cannot be automated on a real sensor. It is always measured with the fallback method: 10 real unlocks |
| CI emulator | Runs the same scenarios as a regression signal (> 20% slower than the previous run triggers an investigation). The numbers are **never** used as gate evidence |

**Engineering means**
- Baseline Profiles and R8 full mode.
- Immutable UI state.
- Compose stability checks (compiler reports in CI).
- Paging for lists.
- Balance caches (`02_…`).
- No work on the main thread over 4 ms (StrictMode in debug).

## 7. Usability verification (REQ-UX-04) *(Rev 2)*

- **When:** at the P4, P5, P7 and P10 gates. Each is a 20-minute task session with the owner, plus 2–3 additional Arabic-speaking users when possible.
- **Tasks:**
  - log an expense;
  - log a shift;
  - record an employer payment with advance offset;
  - transfer;
  - buy BTC;
  - edit a transaction;
  - find last month's food spending;
  - hide balances;
  - customize the dashboard.
- **Gate evidence** comes from objective checks only:
  - the step counts of §2 (scripted, §6.3);
  - Layer A and B budgets (§6.4);
  - task completion without assistance;
  - errors observed.
- **Supplementary owner feedback.** This is recorded in TEST_REPORT.md but is not pass/fail:
  - SUS questionnaire score;
  - human time on task;
  - free comments.

  With 1–4 participants, SUS is a structured opinion, not a statistically valid measure. It is never reported as one, and it is used only to rank backlog items.
- A task that fails, needs assistance, or misses its step target becomes a P-next backlog item before the gate can pass.

## 8. Plain-language glossary (default UI vocabulary)

| Engine term | English UI | Arabic UI |
|---|---|---|
| Assets / Liabilities | What you own / What you owe | ما تملكه / ما عليك |
| Employment Receivable | Owed to you by {employer} | مستحق لك من {صاحب العمل} |
| Wage Income (accrual) | Earned from work | مكتسب من العمل |
| Settlement | Payment received | دفعة مستلمة |
| Income Advance Liability | Advance — to be settled | سلفة — يجب تسويتها |
| Allocation | Set aside for {goal} | مخصّص لـ {الهدف} |
| Realized gain/loss | Profit/loss from sale | ربح/خسارة متحققة من البيع |
| Unrealized gain/loss | Paper profit/loss (at current price) | ربح/خسارة غير متحققة (بالسعر الحالي) |
| Opening Balance Equity | Starting balances | الأرصدة الافتتاحية |
| Available Cash | Available to spend | المتاح للصرف |
| Forecast Cash | Expected (forecast) | متوقع (تقديري) |
| Reversal / version | — (never shown in default mode) | — |

## 9. UX requirements added to traceability

| ID | Requirement | Verification | Phase |
|---|---|---|---|
| REQ-UX-01 | Minimum-step targets of §2 | Step-count UI tests + usability sessions | P4–P6 |
| REQ-UX-02 | Accounting details hidden by default; Advanced view toggle | UI test: no Dr/Cr/codes in default mode | P4 |
| REQ-UX-03 | Performance budgets of §6, split into UI latency / initialization / end-to-end layers | §6.4 protocol on the S25 Ultra `benchmark` build: median of 10 ≤ budget (CI indicative only) | P1, P3, P4, P10 |
| REQ-UX-04 | Usability protocol (§7). Objective task checks gate; SUS is supplementary owner feedback | Recorded sessions + scripted step counts | P4, P5, P7, P10 |
| REQ-UX-05 | Customizable dashboard: reorder, resize, add/remove, presets | UI tests | P4/P7 |
| REQ-UX-06 | Motion system with reduce-motion support | Screenshot/animation tests at animator scale 0 and 1 | P1 |
| REQ-UX-07 | Seamless edit (§4) | UI tests per edit case; audit-log assertions | P4–P6 |
| REQ-UX-08 | Undo for reversible actions instead of confirmation dialogs | UI tests | P4 |
| REQ-UX-09 | Smart defaults are deterministic and explainable | Unit tests of the frequency model; long-press "why" UI test | P4 |
| REQ-UX-10 | Global search ≤ 100 ms on 50k rows | Benchmark test | P7 |
