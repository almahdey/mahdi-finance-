# 14 — Backup Recovery Options (decision D-03, revised)

Owner requirements (2026-12-14):

| ID | Requirement |
|---|---|
| R1 | Restoring backups must be possible after losing the phone. |
| R2 | No daily security burden. |
| R3 | No **mandatory** random Recovery Key. |
| R4 | No method is adopted before its risks are explained. |

**Status of this decision: NOT ADOPTED.** This document explains the options and their risks, and gives a recommendation. Nothing is final until the owner chooses (questions Q-01…Q-03 at the end).

> **Note on "daily burden":** none of the options below adds anything to daily use. The only daily security interaction is unlocking the app (biometric, or PIN as fallback), which is separate from backup recovery. A recovery method is configured **once** and used only when restoring onto a new phone.

## 1. What has to be recovered

```mermaid
flowchart LR
  FK[Per-archive file key<br/>random] -->|encrypts| ARCH[(.mfbk archive on Drive)]
  BMK[Backup Master Key BMK<br/>random 256-bit, one per financial book<br/>stored inside the encrypted DB] -->|wraps| FK
  M1[M1 Recovery Key] -.wraps BMK.-> SLOT1[slot in archive header]
  M2[M2 Backup password<br/>Argon2id heavy] -.wraps BMK.-> SLOT2[slot in archive header]
  M3[M3 Google Block Store<br/>E2E-encrypted cloud copy] -.stores BMK.-> BS[(Block Store)]
  M5[M5 Passkey PRF<br/>future] -.wraps BMK.-> SLOT5[slot in archive header]
```

**Architecture change from Phase 0:** the BMK is now **random and independent** of any recovery method. Before, it was derived from the Recovery Key. Each enabled recovery method only *wraps* the BMK, stored as a **key slot** in every archive header (the same idea as LUKS disk encryption). Consequences:

- Methods can be added, changed or removed without changing the BMK and without re-encrypting payloads.
- Every archive is self-contained: any one enabled method opens it.
- On a new phone the app needs **one** working method to obtain the BMK. Daily backups never ask for anything, because the BMK is already inside the unlocked database.

## 2. Candidate methods

### M1 — Random Recovery Key (now optional)

- **What the user does:** once, saves a 32-character key (paper, password manager, printed PDF).
- **To restore after losing the phone:** Google account + the key.
- **Strength:** 160-bit random. Offline guessing is infeasible (~2.3 × 10³⁷ years at 1,000 guesses/s).
- **Main risk:** **loss of the key.** A paper slip kept for years gets lost. If the phone and the key are both lost, backups are gone permanently.
- **Verification status:** standard cryptography; no external dependency.

### M2 — Backup password (user-chosen, separate from the app PIN)

- **What the user does:** once, accepts a generated **6-word passphrase** (default) or sets a custom one. See §8 for the approved P4 design. *(Rev 2)*
- **To restore:** Google account + the password.
- **Key derivation:** Argon2id with *heavy* parameters (target 256 MiB, t = 4, about 1–2 s on the S25 Ultra). This cost is paid only when setting the password and when restoring, never on daily backups.
- **Main risk 1 — offline guessing.** Anyone who obtains the archives (e.g. someone who takes over the Google account and installs this app) can try passwords offline; there is no server to limit attempts.

  Average time to find the password, assuming an attacker manages ~1,000 Argon2id guesses per second (a multi-GPU/CPU rig — an order-of-magnitude assumption):

  | Password type | Search space | Average time to crack |
  |---|---|---|
  | 6-digit number | 10⁶ | **~8 minutes** — forbidden |
  | 8-digit number | 10⁸ | **~14 hours** — forbidden |
  | Typical human password | ~2³⁰ | **~6 days** — rejected by the strength check |
  | 3 random words | 4.7 × 10¹¹ | ~7 years — too weak; not offered |
  | 8 random characters [a-z0-9] | 2.8 × 10¹² | ~45 years |
  | 4 random words | 3.7 × 10¹⁵ | ~58,000 years |
  | **6 random words (generated default, Rev 2)** | 2.2 × 10²³ (≈ 77.5 bits) | **~3.5 × 10¹² years** |

  Mitigation (Rev 2): the default is a generated 6-word passphrase. Custom passphrases follow the rules in §8.3; a strength estimator is only a rejection filter, never proof of entropy.
- **Main risk 2 — forgetting.** A password used once every few years is easy to forget. Mitigation: an *optional* reminder asks for the password every 6 months (10 seconds, can be disabled — see Q-03).
- **Verification status:** standard cryptography (Argon2id libraries verified in TEST_REPORT E-15/E-16).

### M3 — Google Block Store (automatic; no extra secret)

**⚠ Unverified.** The official documentation could not be reached from this environment (the pages returned 404 or the host was blocked). What follows is my understanding and **must be verified before adoption**, including a real test on the owner's S25 Ultra in P8.

- **What the user does:** nothing. The app stores the BMK in Google Block Store (part of Google Play services), flagged for cloud backup.
- **How it is protected (to verify):** if the device has a screen lock, Google encrypts this data end-to-end, protected by the phone's **screen lock** (PIN/pattern/password). Guesses are rate-limited by Google's secure hardware. The app would use M3 **only** if the API reports end-to-end encryption is available; otherwise M3 stays off. Without E2EE it degrades to M4.
- **To restore:** set up the new phone **with Google's restore** (cloud restore or device-to-device during setup), signed into the same Google account, entering the **old phone's screen lock** when asked. The app then finds the BMK automatically, so no password is typed.

| Risk | Detail |
|---|---|
| **Availability (to verify)** | It may only work through Google's setup/restore flow. If the new phone is "set up as new", or data is moved with **Samsung Smart Switch**, the Block Store data may not arrive. In that case M3 fails and another method is needed. This is why M3 is never recommended as the *only* method. |
| **Confidentiality** | Whoever knows the **Google account credentials and the old phone's screen lock** can restore the backups **without the app PIN**. Realistic case: phone theft after shoulder-surfing the screen lock — a known theft pattern. Android/Samsung theft-protection features reduce, but do not remove, this risk. |
| **Trust and dependency** | Relies on Google's E2EE implementation and on the API remaining available. |

### M4 — Google-account-only escrow (key stored next to the backups)

- No secret at all: whoever controls the Google account (and can run this app) can read all financial history.
- **Rejected.** Encryption would then protect only against parties outside Google, which does not meet the intent of §4/§5.

### M5 — Passkey-derived key (WebAuthn PRF via Credential Manager)

- Potentially ideal: a synced passkey (Google Password Manager), unlocked with biometric, derives the key. Nothing to remember, strong cryptography.
- **⚠ Unverified:** PRF-extension support in Android Credential Manager / Google Password Manager could not be confirmed. Higher complexity.
- **Not proposed for v1.** Revisit in P8 if verification shows stable support.

## 3. Comparison

| | M1 Recovery Key | M2 Backup password | M3 Block Store | M4 Escrow | M5 Passkey PRF |
|---|---|---|---|---|---|
| One-time setup effort | Save a key | Choose a passphrase | None | None | Create a passkey |
| Daily burden | None | None (optional 6-monthly check) | None | None | None |
| Needed to restore after phone loss | Google account + key | Google account + password | Google account + Google restore flow + old screen lock | Google account | Google account + passkey |
| Risk of **permanent loss** | Medium (key lost) | Medium (forgotten) | Medium (restore path not used / Smart Switch / API change) | Low | Low–medium (unverified) |
| Who could read backups | Only a holder of the key | Holder of the password, or a successful offline guesser (strength-dependent) | Holder of Google account + old screen lock | **Anyone controlling the Google account** | Holder of the passkey |
| Bypasses the app PIN on a new phone? | No (needs the key) | No (needs the password) | **Yes** | **Yes** | No |
| Verified here | Yes | Yes | **No** | n/a | **No** |

## 4. Recommendation (proposed — not adopted)

**Option B = M2 (backup password) + M3 (Block Store, only if verified and E2EE available); M1 optional.**

| Option | Methods | Permanent-loss risk | Confidentiality | Fit with R1–R3 |
|---|---|---|---|---|
| A — Max convenience | M3 only | **Highest** (single unverified path) | Google account + old screen lock | R2 ✓ R3 ✓, R1 uncertain |
| **B — Recommended** | **M2 + M3** (+ M1 optional) | **Low** (two independent paths) | Weakest link: Google + screen lock, **or** Google + cracking a strong passphrase | R1 ✓ R2 ✓ R3 ✓ |
| C — Max security | M1 (+ M3 optional) | Medium (key custody) | Strongest | R3 ✗ unless M1 is optional and M3 alone is accepted |
| D — Knowledge only | M2 only | Medium (forgetting) | Strength-dependent | R1 ✓ R2 ✓ R3 ✓ |

Why B:

- In the common case (new phone restored from a Google backup), restore needs **nothing typed** (M3).
- In the cases where M3 is not available, a passphrase the owner chose (M2) still works and does not depend on Google's E2EE.
- Neither method adds daily friction.

The app requires **at least one** method before the first backup and warns if only one is enabled.

**Accepted risk if B is chosen:** backups become readable by anyone who obtains (Google account + old screen lock) **or** (Google account + the passphrase). Choosing B means accepting this explicitly.

## 5. Restore experience on a new phone (Option B)

1. Install MAHDI FINANCE. It may come back automatically with Google restore.
2. "Restore from Google Drive" → Google authorization → list of backups (date, device, size, verified).
3. If Block Store holds the BMK for this book → decryption happens automatically → preview.
4. Otherwise → "Enter your backup password" (or Recovery Key if M1 is enabled) → preview.
5. Confirm → staged, verified restore (`08_…` §5) → set a new app PIN and biometric.

## 6. Changing or removing a method

| Action | Effect |
|---|---|
| Change password / rotate Recovery Key | New archives get the new slot. Old archives still open with the old secret. The app offers to **re-wrap retained archives** (re-upload, a few MB each). This is the default when the reason is "I think it leaked". |
| Disable M3 | The BMK is deleted from Block Store. Archives are unaffected. |
| Suspected compromise of the BMK itself | Generate a new BMK → full new backup → delete old archives (offered). |

## 7. Questions for the owner

| ID | Question | Recommendation |
|---|---|---|
| **Q-01** | Which option: A, B, C or D? | **B** |
| **Q-02** | If M3 is used: do you accept that a person with your Google account and your old phone's screen lock could restore your backups without the app PIN? | Accept, given theft-protection features are on; otherwise choose D |
| **Q-03** | Backup-password reminder: off, or every 6 months (one 10-second check)? | Every 6 months, dismissible |

Until answered, D-03 stays **Open**. P8 also starts with a **verification spike** for M3 (and M5) on the owner's device before any M3 code is written.

## 8. Approved P4 design — passphrase export/import (owner, 2026-12-14) *(Rev 2)*

**Scope.** Q-10 option B moves a minimal encrypted export/import to P4. It uses the passphrase method (M2) **only**. Block Store (M3) and the optional Recovery Key (M1) stay deferred to D-03 at P8.

### 8.1 Key path, with no device dependency (B-11 item 11)

```
passphrase ──Argon2id(salt, m, t, p from header)──► KEK (32 B)
KEK ──AES-256-GCM unwrap (slot in header)──► BMK (32 B)        ← wrong passphrase fails here (GCM tag)
BMK ──AES-256-GCM unwrap (wrapped_file_key)──► file_key
file_key ──► manifest + payload chunks (AES-256-GCM, header in AAD)
manifest ──► payload_db_key (ephemeral SQLCipher key of the payload DB)
```

- Every input to this chain is in the `.mfbk` file or in the user's head. **No Android Keystore key, no Block Store, no device identifier and no Google account secret is used.**
- The chain lives in `:core:backup-format`, a pure-JVM module with no Android classes. That makes Keystore independence testable by construction (TBK-17).
- The BMK is random per book. On the device it is stored only inside the encrypted database.
- After a restore, the new device creates a **new** DEK wrapped by its own Keystore keys and a new PIN/biometric. The BMK carries over inside the restored database, so later exports keep working with the same passphrase.
- The archive format is the P8 `.mfbk` v1 (`08_…` §2), so P8 reuses it rather than replacing it.

### 8.2 Generated passphrase (default)

| Item | Specification |
|---|---|
| Word list | A uniform list of **7,776** unique words (EFF large list, CC BY 3.0). Vendored in the app with its SHA-256 pinned in a test. The licence attribution is shown in About |
| Generation | **6 words**, each chosen independently with `SecureRandom` by rejection sampling, so there is no modulo bias |
| Entropy | 6 × log₂ 7,776 = **77.55 bits**, exact by construction |
| Offline guessing | At 1,000 Argon2id guesses/s (multi-GPU assumption), the average time is about 3.5 × 10¹² years |
| Confirmation | The user re-types the words once. The app then decrypts the new slot immediately to prove the passphrase opens it |

### 8.3 Custom passphrases (allowed, never assumed strong)

- They must be at least **20 characters** and must not appear in a bundled list of common or breached passwords (offline).
- A strength estimator may **reject** a candidate. It is **never** used as proof of entropy.
- The UI labels a custom passphrase "strength not verifiable" and requires an explicit acknowledgement. The generated passphrase remains the recommended option.
- A periodic passphrase-check reminder (Q-03) is decided with D-03 at P8.

### 8.4 Argon2id configuration (documented and benchmarked)

| Parameter | Value |
|---|---|
| Variant / version | Argon2id, v1.3 (0x13) |
| Memory m | **256 MiB** (262,144 KiB), fixed |
| Iterations t | **4** (initial value; tuned only by the benchmark rule below) |
| Parallelism p | **1** (identical on the native library and the BouncyCastle fallback) |
| Salt / output | 16 random bytes per slot / 32 bytes |
| Storage | m, t, p and the salt are written into the slot, so restore always uses the archive's own parameters on any device |

**Benchmark rule.** At the start of P4, the KDF is measured on the release build on your S25 Ultra: 10 runs with argon2kt and 10 with BouncyCastle, recording median and P90.

- Target: a native median of **1.0–3.0 s**.
- If the median is below 1.0 s, raise t. If above 3.0 s, lower t, but never below 3. m is not lowered.
- The final values are recorded in TEST_REPORT before any export ships.
- A restore on the CI x86_64 emulator (API 36) must finish key derivation in under 15 s.

**Reference already measured (TEST_REPORT E-23).** These figures come from a container JVM, not from the phone:

| Measurement | Result |
|---|---|
| BouncyCastle 1.87 against the RFC 9106 §5.3 Argon2id test vector | **MATCH** |
| 256 MiB, t=4, p=1 | median **1,082 / 1,143 ms** in two sessions (4-vCPU Xeon 2.3 GHz, JDK 21) |
| 64 MiB, t=3, p=1 (PIN parameters) | median 153 / 183 ms |

### 8.5 Restore that never harms existing data

| Step | Action | On failure |
|---|---|---|
| 1 | Read the header from the user-selected file (SAF stream). Nothing is written | Show an error; existing data untouched |
| 2 | Derive the KEK and unwrap the BMK | **Wrong passphrase → GCM failure. Nothing written** |
| 3 | Decrypt chunks into an app-private staging area, verifying every GCM tag, the chunk order, the final flag and the manifest SHA-256 | Delete staging; existing data untouched |
| 4 | Open the staged DB and validate it: `cipher_integrity_check`, `integrity_check`, `foreign_key_check`; schema version supported (migrate in staging if older); every POSTED entry balanced; trial balance and record counts equal to the manifest | Delete staging; existing data untouched |
| 5 | Only now: if data exists, take an encrypted pre-restore snapshot, then **atomic rename swap**. On a clean install, move the staged DB into place | Crash-safe: either the old DB or the new DB is complete, never a mix |
| 6 | Re-key to a new DEK (new Keystore keys, new PIN/biometric). Delete staging | Retry is possible; the snapshot is kept |

### 8.6 Acceptance tests (P4 gate; `10_…` §5)

TBK-17…TBK-23. **Rule:** recovery is reported as working only after TBK-18 (cross-device, CI) and TBK-19 (S25 Ultra reinstall) pass and are recorded in TEST_REPORT.
