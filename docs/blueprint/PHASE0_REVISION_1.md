# Phase 0 — Revision 1 change report (2026-12-14)

| Item | Value |
|---|---|
| Trigger | Owner decisions of 2026-12-14 (`docs/spec/OWNER_DECISIONS_2026-12-14.md`), items 1–6 |
| Base | Phase 0 commit `b52470e` + owner commit `9c0b553` (`MASTER_PROMPT.md`) |
| Code written | **None** (per instruction) |
| Phase 1 | **Not started.** Waits for approval of this revision |

## 1. Owner items and outcome

| # | Owner item | Outcome | Status | Main documents |
|---|---|---|---|---|
| 1 | D-03: no mandatory random Recovery Key; restore after phone loss without daily burden; explain risks before adopting anything | See §1.1 | **Open** — Q-01…Q-03 | `14_…` (new), `07_…`, `08_…` §7 |
| 2 | D-04: IQD, USD, digital assets (BTC, ETH); separate fiat from digital; per-asset precision; historical and current valuation | See §1.2 | **Accepted**; sub-questions Q-04…Q-06 | `13_…` (new), `02_…`, `03_…`, `04_…`, `05_…`, `09_…` |
| 3 | D-06: natural edit → save; reversals and audit internal and invisible | See §1.3 | **Accepted** | `04_…` W-20, `12_…` §4, `02_…` |
| 4 | D-08: minSdk 36, compileSdk 37, targetSdk 37, after verifying security libraries | See §1.4 | **Accepted** | `01_…` §4, `07_…` §2.5, `00_…` §5, `TEST_REPORT.md` E-14…E-18 |
| 5 | UX/UI as a top engineering priority | See §1.5 | Priority **Accepted**; numeric targets Proposed | `12_…` (new), `06_…`, `10_…` §5a |
| 6 | Compare the master prompt with Phase 0; update gaps and conflicts | See §1.6 | Done; Q-09/Q-10 raised | `docs/spec/README.md`, `REQUIREMENTS_TRACEABILITY.md` §0 |

### 1.1 D-03 — backup recovery

- The backup root key (BMK) is now **random**, not derived from a Recovery Key.
- Each recovery method the user enables stores its own key slot in the archive header.
- Five methods were analysed, each with its risks:

| Method | What it is | Assessment |
|---|---|---|
| M1 | Recovery Key | Now **optional** |
| M2 | Backup password | Brute-force table included |
| M3 | Google Block Store | Unverified |
| M4 | Escrow next to the backups | Rejected |
| M5 | Passkey PRF | Future |

- Four packaged options (A–D) were compared. **Option B is recommended but not adopted.**

### 1.2 D-04 — currencies and digital assets

- Separate types: `Money` (Long) for fiat, `AssetQuantity` (BigInteger atomic units) for digital assets. BTC uses 8 decimals and ETH uses 18.
- A separate `asset` table and CoA group 1400.
- Timestamped `asset_price` gives both current and historical valuation.
- New workflows W-21…W-26 with worked numbers.
- Digital assets are excluded from Available Cash by default.

### 1.3 D-06 — seamless edit

- New `txn` + `txn_version` model.
- Saving an edit is a single DB transaction that performs:
  - a hidden mirror reversal;
  - the new entry;
  - settlement re-linking;
  - lot replay (cascade);
  - an audit row.
- New invariants INV-13…15.
- An Advanced view, off by default, shows the accounting details.

### 1.4 D-08 — SDK levels

- SQLCipher 4.21.0 and argon2kt 1.6.0 were inspected: minSdk ≤ 36 and native libraries aligned for 16 KB pages. BouncyCastle's Argon2 is available as a fallback.
- Checksums match Maven Central.
- Android 17 = API 37; AGP 9.5.x; androidx.biometric 1.4.0; Room 2.8.5.
- Target-37 consequences were added to the design.

### 1.5 UX as an engineering priority

- Principles U1–U8.
- Step targets: expense in 2 taps + digits.
- Keypad-first Quick Add.
- Command-center dashboard with reorder, resize and presets.
- Motion system with reduce-motion support.
- Performance budgets on the S25 Ultra.
- SUS ≥ 80 at phase gates.
- Plain-language glossary.
- New requirements REQ-UX-01…10.

### 1.6 Master prompt comparison

- `MASTER_PROMPT.md` is the **same text as Addendum v1.0**; it adds no new requirement.
- Clause audit: 0 unmapped clauses.
- 1 conflict fixed (INV-05).
- The file mentions an earlier "original master prompt" and "approved phases", neither of which exists in the repository (Q-09/Q-10).

## 2. Decision status after Revision 1

Full table: `00_PHASE0_OVERVIEW.md` §4 and `TECHNICAL_DECISIONS.md`.

| Status | Decisions |
|---|---|
| **Accepted** (owner) | D-04, D-06, D-08 |
| **Open** (needs owner answer) | D-03 (Q-01…Q-03), D-09 (Q-07), D-14 (Q-05) |
| **Proposed** (awaiting approval) | D-01, D-02, D-05, D-07, D-10, D-11, D-12, and new D-13, D-15, D-16, D-17, D-18 |
| **Superseded technical decisions** | TD-018 (Recovery Key root) → TD-033 · TD-022 (minSdk 26) → TD-034 |

## 3. Errors and conflicts found and fixed during this revision

| # | Where | Problem | Fix |
|---|---|---|---|
| C-1 | `04_…` INV-05 vs `13_…` W-24 | INV-05 allowed only fee line 5920 in a transfer. A valid BTC own-wallet transfer with a network fee (5925 + gain on the fee quantity) would have been rejected. | INV-05 widened, limited to the fee quantity |
| C-2 | `03_…` account 4330 | Cross-reference said W-09; the sale workflow is W-10 | Corrected |
| C-3 | `03_…` account 4400 | Cross-references W-15, W-16 → should be W-14, W-15, W-26 | Corrected |
| C-4 | `10_…` G-07 vs `13_…` valuation | G-07 put the ETH reward before the valuation, but the valuation excluded it. ETH would be +10,985, not +11,000. | Valuation scope stated explicitly in both places |
| C-5 | Draft of `13_…` | Remaining BTC wrongly computed in a draft check | Corrected before publication: 0.00398 BTC, −34,482.72 |
| C-6 | `14_…` / `TEST_REPORT` | Argon2 evidence pointed to E-14/E-15; correct is E-15/E-16 | Corrected |
| C-7 | Docs written before `9c0b553` | Stated the master prompt was missing | Updated: the file exists and equals the addendum |

## 4. File-by-file changes

| File | Change |
|---|---|
| `docs/spec/OWNER_DECISIONS_2026-12-14.md` | **New.** Owner message recorded verbatim |
| `docs/spec/README.md` | Rewritten: sources, comparison method and result, Q-09 |
| `docs/spec/ADDENDUM_v1.0.md` | Provenance note only (requirement text untouched) |
| `docs/spec/MASTER_PROMPT.md` | Owner's file, **unchanged** |
| `00_PHASE0_OVERVIEW.md` | Revision 1: deliverables 12–14; D-01…D-18 statuses; D-08 verification table; master-prompt findings F-1…F-6; questions Q-01…Q-10 |
| `01_SYSTEM_ARCHITECTURE.md` | Tech stack for API 36/37 (AGP 9.5.x, Gradle ≥ 9.6, Room 2.8.5 + SQLCipher 4.21.0, argon2kt + BouncyCastle, biometric 1.4.0); Android 17 consequences; `:core:prices` module |
| `02_DATA_MODEL_ERD.md` | TXN, TXN_VERSION; ASSET (replaces INSTRUMENT); ASSET_PRICE (replaces PRICE_SNAPSHOT); ASSET_BALANCE_CACHE; RECOVERY_SLOT; `quantity_atomic`; indexes, FTS |
| `03_CHART_OF_ACCOUNTS.md` | Group 1400 Digital Assets; 4331, 4340, 5925, 5931; fiat/digital seeds; DIGITAL_* posting rows; C-2, C-3 |
| `04_ACCOUNTING_WORKFLOWS.md` | W-20 seamless edit and delete; INV-13…15; INV-05 (C-1); pointer to W-21…W-26; cash-flow classes for digital assets |
| `05_FINANCIAL_POSITION_PRECISION_FX.md` | NW includes digital assets at timestamped prices; Available Cash excludes them by default; `AssetQuantity` precision; opt-in feed |
| `06_NAVIGATION_SCREENS_DESIGN.md` | Screens updated for edit, portfolio and recovery methods; new S-74 (edit history, Advanced only); 53 screens (46 M, 7 S) |
| `07_SECURITY_ARCHITECTURE.md` | Random BMK + recovery methods; threats T7, T11, T12 revised, T14 new; §2.5 S25 Ultra/Android 17 notes; FLAG_SECURE |
| `08_BACKUP_AND_GOOGLE_DRIVE.md` | `recovery_slots[]` in header; restore by first working method; loss scenarios K1, K1b, K2–K11 rewritten |
| `09_FINANCIAL_INTELLIGENCE.md` | INS-PRICE-STALE (digital > 24 h); INS-CONCENTRATION |
| `10_TEST_STRATEGY.md` | L8 = S25 Ultra/Android 17; G-06…G-08; edit and digital-asset suites; TBK-13…16; UX tests §5a; TSEC-10 RFC 9106 cross-check; API 36/37 CI; 16 KB check |
| `11_PHASE_PLAN_AND_ESTIMATES.md` | Rewritten; see §5 below |
| `12_UX_INTERACTION_DESIGN.md` | **New** |
| `13_CURRENCIES_AND_DIGITAL_ASSETS.md` | **New** |
| `14_BACKUP_RECOVERY_OPTIONS.md` | **New** |
| `TECHNICAL_DECISIONS.md` | D-01…D-18 summary; Accepted/Superseded updates; TD-033…TD-045 |
| `REQUIREMENTS_TRACEABILITY.md` | §0 clause audit; 23 rows updated; REQ-OWN-01…16, REQ-UX-01…10; 121 requirements |
| `TEST_REPORT.md` | E-14…E-21 |
| `PROJECT_STATUS.md`, `README.md` | Revision 1 status, blockers, document index |

## 5. Effect on estimates

| | Phase 0 | Revision 1 |
|---|---|---|
| Subtotal | 96–132 days | **113–156 days** |
| Total incl. contingency (without AI) | 115–158 days | **136–187 days** (≈ 6.5–8.9 months) |

**Main drivers of the increase:**
- digital assets (P6);
- the seamless edit engine and cascade (P2/P4);
- the UX and motion work, plus performance budgets (P1/P4/P7);
- multiple recovery methods and the Block Store spike (P8).

New risks R-13…R-17.

## 6. Verification performed in this revision

See `TEST_REPORT.md` E-14…E-21:
- library AAR/JAR inspection, with checksums matching Maven Central;
- Android 17 / toolchain facts;
- master-prompt comparison;
- recomputation of all worked examples and the brute-force table;
- Mermaid render: 12 diagrams, 0 failures.

**Not verified here:**
- Block Store behaviour (TBK-16 device spike);
- Room's custom open-helper support (P3 spike, D-18);
- Drive scope classification and checksum field;
- anything that requires the Android SDK, an emulator or the device.

## 7. Questions for the owner

Listed in `00_PHASE0_OVERVIEW.md` §7 (Q-01…Q-10).
