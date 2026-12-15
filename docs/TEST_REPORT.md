# MAHDI FINANCE V1.0 — Test report

Results recorded here come from CI runs on branch `claude/mvp-m1-foundation`, or from the owner's phone where stated. Nothing is recorded that was not run.

## 1. Current verification run

| | |
|---|---|
| CI runs | [49453040662](https://github.com/almahdey/mahdi-finance-/actions/runs/49453040662) (pull request, head `d939cd9`): green. Push runs on the same app code (`1cdd879`, all five jobs green, including screenshots and cross-device): [49452934009](https://github.com/almahdey/mahdi-finance-/actions/runs/49452934009), [49452931309](https://github.com/almahdey/mahdi-finance-/actions/runs/49452931309) |
| Preview APK | "MAHDI FINANCE V1.0 preview · build 49", `mahdi-finance-49.apk` (14,736,996 bytes), SHA-256 `d528a88d92ebdbea506e854602d52d1e8ae13a9dc1b75368c6872a19e703e191` (checked against the release's `SHA256SUMS.txt` after download) |
| Screenshots | 36 real captures (18 screens, Arabic and English) on the pre-release [`screens-claude-mvp-m1-foundation`](https://github.com/almahdey/mahdi-finance-/releases/tag/screens-claude-mvp-m1-foundation) |

| Check | Result |
|---|---|
| Money oracle (independent Python implementation) | 81/81 golden vectors; 20,000 random cases (seed 20261214), 0 failures |
| JVM tests (core engines + app) | 134 run, 0 failed (adds the insights, forecast and period engine tests) |
| Lint | 0 errors, 51 warnings |
| Instrumented tests, API 36 x86_64 emulator | 29 run, 0 failed (includes the screenshot tour, which skips without its argument) |
| Release APK smoke test (R8-minified; UI Automator) | PASS: install; requested permissions only `USE_BIOMETRIC`, `USE_FINGERPRINT` and the app's receiver permission; no `ALLOW_BACKUP`; first run **without** a PIN (Keystore-wrapped key); Home and the four destinations; app lock turned on (Argon2id PIN wrap); backup passphrase with native Argon2id |
| TBK-18 cross-device restore | PASS on the pull-request run: exported on API 36, restored on a separate fresh API 37.0 emulator; tables hash-identical, balances equal, trial balance 0 |
| UI flows | Pass: `AppFlowTest` (setup without a PIN, the five destinations, More, turning the lock on, locking and unlocking with the PIN, turning it off, reopening without a PIN) and `FormFlowTest` (income, expense and transfer through Quick Add; edit from Activity; delete with confirmation, then Undo restores the same transaction; balances and a zero trial balance checked) |
| Screenshot tour (`screens` job) | Pass in Arabic and English on a Pixel 6-size emulator with a six-month demo book |

Two flaky failures were seen while the redesign was being finished and are recorded here:
a corrupted emulator image download (infrastructure; the job was re-run) and one
`AppFlowTest` run where PIN key derivation outlasted a 20 s wait on a slow emulator (the
same commit passed on the other two runs; the test now waits up to 90 s).

## 2. Backup and recovery acceptance tests (`10_TEST_STRATEGY.md` §4–5, `14_BACKUP_RECOVERY_OPTIONS.md` §8)

| Test | Status | Where |
|---|---|---|
| TBK-12 no plaintext in the archive | Pass | `BackupDeviceTest.exportRestoreUndoWithProductionKdf`: no account name (EN/AR), table name, SQLite header or balance in the archive bytes; `MfbkTest`: the header carries no financial data |
| TBK-14 custom-passphrase gate | Pass | `PassphraseTest.customPassphraseRules`, `BackupDeviceTest.weakCustomPassphraseIsRefusedByTheService`: under 20 characters, digits only, alphabet/keyboard runs and the bundled common/leaked list (1,604 entries, SHA-256 pinned) are refused; the dialog requires the "strength not verifiable" acknowledgement |
| TBK-17 Keystore independence | Pass | `MfbkTest`: a pure-JVM restore at production parameters using only the file and the passphrase |
| TBK-18 cross-device | **Pass** | CI job `cross-device`: export on an API 36 emulator, restore on a separate fresh API 37.0 emulator with a new device key; per-table SHA-256, balances per account and currency, and the trial balance compared |
| TBK-19 clean install on the S25 Ultra | **Pending (owner)** | See §4 |
| TBK-20 wrong passphrase | Pass | `BackupDeviceTest.wrongPassphraseAndTamperingChangeNothing`: the live DB is unchanged |
| TBK-21 corrupt or tampered archive | Pass | `MfbkTest` (every single-byte flip, truncation, trailing data, chunk swap, dropped final chunk) and `BackupDeviceTest` (rejected before any swap) |
| TBK-22 crash injection | Pass | `RestoreFaultDeviceTest`: a process death after the close, between the renames and after the swap, for restore and for undo; the book is always complete (old or restored) and the snapshot survives |
| TBK-23 generator | Pass | `PassphraseTest`: 7,776 unique words, pinned SHA-256, χ² over 10⁶ draws, exactly 6 words |
| TBK-10, 11, 13, 15, 16 | Not in this MVP | Drive upload, scheduled backups, extra recovery methods and Block Store are deferred to D-03 at P8 (owner decision, Q-10) |

**Recovery status.** Under the D-20 rule, recovery is reported as working only after TBK-18 **and** TBK-19 pass. TBK-18 passes. TBK-19 has not run yet, so recovery is **not yet** reported as working.

## 3. KDF measurements (`14_…` §8.4)

| Where | Implementation | Parameters | Result |
|---|---|---|---|
| CI emulator (2 vCPU, shared) | argon2kt (native) | 256 MiB, t=4, p=1 | 1,981 ms in the run above; 782–4,146 ms across earlier runs |
| CI emulator (2 vCPU, shared) | BouncyCastle (fallback), max heap 576 MiB with `largeHeap` | 256 MiB, t=4, p=1 | 6,233 ms in the run above; 4,536–14,123 ms across earlier runs; output identical to native |
| S25 Ultra, release build | both, 10 runs each | 256 MiB, t=4, p=1 | **Pending (owner)**: More → Backup & restore → Key derivation benchmark → Run, then Copy results |

The §8.4 limit for a restore on the CI emulator is under 15 s; every native measurement is below it. Emulator timings vary several-fold between runs, so they do not stand in for the phone. The final t is set from the S25 median (target 1.0–3.0 s; never below t=3; m is never lowered).

## 4. Owner steps for TBK-19 and the benchmark

1. Install the preview APK on the S25 Ultra. Choose IQD and tap Start (no PIN is needed; the app lock is optional under More → Security). Add a few transactions in IQD and USD.
2. More (gear on Home) → Backup & restore → Key derivation benchmark → Run. When it finishes, tap Copy results and send the text.
3. Set up the backup passphrase (6 words; write them down), then Export a backup to Downloads or Drive.
4. Note Net worth and two account balances. Uninstall the app; this destroys its Keystore keys.
5. Reinstall, tap Start, then More → Backup & restore → Restore, choose the file, and enter the 6 words.
6. Check that Net worth and the noted balances are identical.
