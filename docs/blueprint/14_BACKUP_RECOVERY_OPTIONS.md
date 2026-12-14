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

- **What the user does:** once, chooses a password or passphrase. The app can suggest a 4-word passphrase.
- **To restore:** Google account + the password.
- **Key derivation:** Argon2id with *heavy* parameters (target 256 MiB, t = 4, about 1–2 s on the S25 Ultra). This cost is paid only when setting the password and when restoring, never on daily backups.
- **Main risk 1 — offline guessing.** Anyone who obtains the archives (e.g. someone who takes over the Google account and installs this app) can try passwords offline; there is no server to limit attempts.

  Average time to find the password, assuming an attacker manages ~1,000 Argon2id guesses per second (a multi-GPU/CPU rig — an order-of-magnitude assumption):

  | Password type | Search space | Average time to crack |
  |---|---|---|
  | 6-digit number | 10⁶ | **~8 minutes** — forbidden |
  | 8-digit number | 10⁸ | **~14 hours** — forbidden |
  | Typical human password | ~2³⁰ | **~6 days** — rejected by the strength check |
  | 3 random words | 4.7 × 10¹¹ | ~7 years — minimum acceptable |
  | 8 random characters [a-z0-9] | 2.8 × 10¹² | ~45 years |
  | **4 random words** | 3.7 × 10¹⁵ | **~58,000 years** — recommended |

  Mitigation: a strength estimator blocks weak passwords. The minimum is about 3 random words; 4 are recommended.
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
