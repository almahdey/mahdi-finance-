# 07 — Security Architecture

Addendum §4. Two of its sentences drive this design:

- "Do not assume biometric authentication is encryption." A biometric match only releases a Keystore key inside secure hardware; that key then *decrypts* the database key.
- "Do not assume PIN protection alone secures database contents." The PIN is not a UI gate. It is an input to a key-derivation function, and the database cannot be opened without it (or without the biometric key).

## 1. Key hierarchy (recommended Model B — decision D-01)

```mermaid
flowchart TB
  PIN[/User PIN/] -->|Argon2id salt, m, t, p| KPIN[K_pin 256-bit<br/>derived in memory only]
  BIO[/Biometric match<br/>BIOMETRIC_STRONG/] -->|BiometricPrompt + CryptoObject| KBIO[K_bio — Keystore AES-256-GCM<br/>auth-required per use<br/>invalidated on new enrollment<br/>StrongBox if available — expected on S25 Ultra, checked at runtime]
  KDEV[K_dev — Keystore AES-256-GCM<br/>no user auth · unlockedDeviceRequired<br/>device-bound, non-exportable]

  DEK[(DEK — 256-bit random<br/>SQLCipher raw key)]
  KPIN -->|AES-GCM wrap| WPIN[W_pin = Enc_K_pin DEK]
  WPIN -->|AES-GCM wrap| WPIN2[W_pin' = Enc_K_dev W_pin<br/>file: keys/dek.pin]
  KBIO -->|AES-GCM wrap| WBIO[W_bio = Enc_K_bio DEK<br/>file: keys/dek.bio]
  DEK --> DB[(mahdi.db<br/>SQLCipher AES-256 page encryption + HMAC)]

  BMK[BMK — Backup Master Key<br/>random 256-bit, per book] -->|stored inside DB| DB
  REC[/Recovery methods<br/>passphrase: P4, D-20 · Block Store / Recovery Key: D-03, P8<br/>see 14_BACKUP_RECOVERY_OPTIONS/] -.each wraps BMK in a key slot.-> BMK
  BMK -->|wraps per-archive key| ARCH[(.mfbk archives)]
```

| Key | Generated | Stored | Purpose | Lifetime |
|---|---|---|---|---|
| DEK | `SecureRandom`, 32 bytes, at first setup | Only wrapped (W_pin', W_bio). In memory while unlocked. | SQLCipher database key (raw key, no SQLCipher PBKDF2 needed) | Until rotated (`PRAGMA rekey`) |
| K_pin | Argon2id(PIN, salt) on every PIN unlock | Never stored | Wraps the DEK | Seconds |
| K_dev | Android Keystore, non-exportable | Keystore | Outer wrap of W_pin so the file is useless off-device | App install |
| K_bio | Android Keystore, `setUserAuthenticationRequired(true)`, strong biometric only, `setInvalidatedByBiometricEnrollment(true)` | Keystore | Wraps the DEK; usable only right after a successful biometric match (CryptoObject) | Until biometric enrollment changes |
| BMK | `SecureRandom`, 32 bytes, when backup is first enabled (**revised**: no longer derived from a Recovery Key) | Inside the encrypted DB, so usable only when unlocked; plus one key slot per enabled recovery method | Wraps each archive's random file key | Until explicitly rotated |
| Recovery-method secrets | **Backup passphrase (Argon2id 256 MiB, P4; D-20, accepted)**. Optional Recovery Key / Block Store copy (D-03, P8) | Never stored in clear. Slots hold the BMK wrapped by each method. The passphrase path uses **no Keystore key and no Block Store** (`14_…` §8.1) | Reach the BMK on a new phone or a clean install | `14_…` §8 |

**Separation (§4 "separate backup encryption key"):** backups never use the DEK. Leaking a backup archive does not expose the device DB key, and vice versa.

## 2. Flows

### 2.1 First setup

1. Generate the DEK and create the database with SQLCipher (`SupportOpenHelperFactory(dekBytes)` — the exact class is to be verified in Phase 3).
2. PIN entry (twice) → calibrate Argon2id parameters on this device (target 300–700 ms) → derive K_pin → W_pin → wrap with K_dev → `keys/dek.pin`. Store salt and parameters in `keys/pin.params`. These are not secret.
3. Optional biometric → create K_bio → BiometricPrompt(CryptoObject(cipher ENCRYPT)) → W_bio → `keys/dek.bio`.
4. The BMK and the recovery method(s) are set up later, when the user first enables backup (S-73; methods per D-03, `14_…`).

### 2.2 Unlock

| Path | Steps |
|---|---|
| Biometric | `BiometricPrompt.authenticate(CryptoObject(cipher DECRYPT with K_bio, IV from file))` → the TEE releases the key for that one operation → decrypt W_bio → DEK → open DB. A hooked callback without a real match yields no usable cipher, so the DB stays closed. |
| PIN | Custom keypad (no IME) → char array → Argon2id → K_pin → decrypt W_pin' with K_dev → decrypt W_pin with K_pin. A GCM tag failure means a wrong PIN, so no separate PIN hash is stored or needed. Then open DB. Wipe the char array and K_pin. |

**Attempt limiting:**

- Failures 1–4: no delay.
- 5th failure: 30 s delay.
- Each later failure doubles the delay: 1 min, 2 min, 4 min … capped at 1 h.
- The counter and the last-failure time live in `keys/pin.state`, written with a commit-before-check pattern so that killing the app does not reset them.
- After 10 consecutive failures biometric unlock is disabled until a successful PIN entry.
- **No auto-wipe by default.** Wiping destroys data on a mistyped PIN. It is an optional setting, off by default, with a warning.

### 2.3 Lock

Triggers:

- App in background longer than the timeout: Immediate / 30 s (**default**) / 1 / 5 / 15 min.
- Screen off (default on).
- Manual lock button.
- Cold start (always).

Sequence:

1. If a backup is due, write the encrypted archive to the outbox (see `08_…`).
2. Close the DB.
3. Zero the DEK bytes.
4. Clear ViewModels and back stacks.
5. Show S-02.

The JVM cannot guarantee that memory is wiped (GC copies, immutable Strings). We therefore avoid Strings for secrets (char/byte arrays only) and keep secrets' lifetime short. This is a stated residual risk, not a claim of perfect memory hygiene.

### 2.4 PIN change, biometric changes, key rotation

| Event | Handling |
|---|---|
| Change PIN | Unlock (old PIN or biometric) → new Argon2id salt → re-wrap the DEK → atomic file replace. The database is not re-encrypted. |
| New fingerprint/face enrolled on the device | K_bio is invalidated by Android → biometric unlock fails cleanly → PIN required → offer to re-enable biometric. |
| Rotate database key | Security screen → new DEK → `PRAGMA rekey` → re-wrap with K_pin and K_bio. Used after a suspected compromise. |
| Change a recovery method (password/Recovery Key/Block Store) | Re-wrap the BMK for the new method; new archives get the new slot. Old archives keep their old slots, so the app offers to re-wrap retained archives (`14_…` §6). |
| Rotate the BMK (suspected compromise) | New BMK → full new backup → offer to delete old archives. |

### 2.5 Device-specific notes (S25 Ultra, Android 17) — to confirm on the device in P3

| Item | Expectation | Verification |
|---|---|---|
| Fingerprint (ultrasonic, under-display) | Class 3 / BIOMETRIC_STRONG, so it can release K_bio through a CryptoObject | `BiometricManager.canAuthenticate(BIOMETRIC_STRONG)` + manual test |
| Samsung face recognition | Expected **not** Class 3, so it **cannot** unlock the vault (by design: only strong biometrics release keys) | Manual test; the UI explains why only fingerprint is offered |
| StrongBox (Knox Vault) | Expected available; K_bio/K_dev requested with `setIsStrongBoxBacked(true)`, falling back to TEE | `KeyInfo.getSecurityLevel()` logged in debug builds |
| minSdk 36 simplifications | `setUserAuthenticationParameters`, `setUnlockedDeviceRequired`, `setRecentsScreenshotEnabled`, per-app locales and `EXTRA_IS_SENSITIVE` are all always available. No legacy code paths are needed. | Lint `NewApi` clean |

## 3. Platform hardening

| Control | Implementation |
|---|---|
| Recent-apps preview protection | `FLAG_SECURE` on the activity window by default, so the recents thumbnail is blank and screenshots are blocked. If the user allows screenshots (setting), recents previews are still hidden via `setRecentsScreenshotEnabled(false)`, always available at minSdk 36. With target SDK 37, `setContentCaptureEnabled(false)` no longer disables content capture and `FLAG_SECURE` is the supported mechanism (verified), which is our default. |
| OS backup of app data | `android:allowBackup="false"` and `dataExtractionRules` excluding all domains. Wrapped keys are device-bound, so OS backup would produce an unusable copy; the DB is exported only through our own encrypted archive. |
| Network | `INTERNET` used only by `:core:drive`, `:core:prices` (opt-in) and `:core:ai` (opt-in). Network Security Config: cleartext disabled, system CAs only. With target SDK 37, Certificate Transparency and ECH are enabled by default (verified). |
| Logging | R8 strips `android.util.Log` in release. Custom Lint/Detekt rule forbids logging `@Sensitive` types (Money, account names, PIN, keys). |
| Error handling | Typed errors → localized, generic messages. Stack traces never shown. Crash handler writes a local, sanitized report (exception class + frames, no messages) only on opt-in. |
| Tapjacking | `filterTouchesWhenObscured` on PIN pad, restore confirmation and key-display screens. |
| Clipboard | Copying a Recovery Key or suggested passphrase marks the clip sensitive (`EXTRA_IS_SENSITIVE`) and clears it after 60 s. Amounts are not auto-copied. |
| Keyboard | Sensitive text fields set `IME_FLAG_NO_PERSONALIZED_LEARNING`; the PIN uses a custom keypad. |
| Exported components | None except the launcher activity. No content providers exported. FileProvider only for user-initiated exports. |
| Dependencies | Minimal list; versions pinned in a version catalog; Gradle dependency verification (checksums) enabled. |
| Root/emulator detection | **Not used as a security control** (unreliable, easy to bypass). Optional informational warning only. |
| Release signing | Signing key kept outside the repo (GitHub Actions secret or the owner's local keystore). APK signature scheme v2+v3. |

## 4. Threat model

| ID | Threat | Mitigation | Residual risk |
|---|---|---|---|
| T1 | Lost/stolen phone, screen locked | Android FBE + SQLCipher. DEK not in memory when the app is locked. | Low |
| T2 | Phone unlocked and handed to someone | App lock (auto-lock 30 s), PIN/biometric, hide-balances | Within the 30 s window the app may still be open → user can choose "Immediate" |
| T3 | Malicious app (no root) | App sandbox, no exported components, encrypted DB, FLAG_SECURE against screen capture | Accessibility-service malware with user-granted permission can read the screen — outside app control; documented |
| T4 | Forensic copy of storage | DB ciphertext; W_pin' needs device-bound K_dev; W_bio needs a biometric-gated key | Low |
| T5 | Rooted/compromised device while locked | An attacker with root can call K_dev and brute-force the PIN offline against W_pin: Argon2id at ~0.5 s per guess ⇒ 10⁶ 6-digit PINs ≈ 5.8 CPU-days. | **Medium.** Mitigation: offer 8+ digit or alphanumeric PIN (10⁸ ⇒ ~1.6 CPU-years). Disclosed honestly in Help. |
| T6 | Rooted device while unlocked | DEK is in memory | **High; out of scope** (no app can defend fully) |
| T7 | Drive account compromise | Archives are AES-256-GCM; the BMK is reachable only through an enabled recovery method; no plaintext metadata of financial value | **Depends on D-03**: low with a Recovery Key; strength-dependent with a backup password (offline guessing); with Block Store, Google account + old screen lock suffices (`14_…` §3) |
| T8 | Backup file leaked | Same as T7 | Low |
| T9 | Network MITM | TLS only; Google APIs; no custom endpoints | Low |
| T10 | Screenshots/recents leakage | FLAG_SECURE default | Low |
| T11 | User forgets PIN | Biometric unlock → set new PIN; otherwise restore from backup with a recovery method | Data since last backup lost if no biometric (documented) |
| T12 | User loses the secret of a recovery method | Local data unaffected; set up a new method while unlocked | Old archives unreadable via that method; still openable via any other enabled method (why Option B uses two) |
| T14 | Phone stolen after the screen lock was observed (shoulder-surfing) | App PIN/biometric still protect the local DB; Android/Samsung theft protection | If Block Store (M3) is enabled: backups restorable by the thief **with** the Google account — explicit owner question Q-02 |
| T13 | Optional AI provider receives data | Off by default; explicit data preview; aggregated data only; provider key stored encrypted in DB | Provider-side retention → documented in S-90 |

## 5. Argon2id parameters

- Baseline: memory 64 MiB, iterations 3, parallelism 1, salt 16 bytes, output 32 bytes.
- Calibration at setup: if the time exceeds 700 ms, lower memory in steps down to a floor of **19 MiB, t = 2**, which is the OWASP minimum recommendation for Argon2id. If the device is fast, increase iterations up to a 700 ms budget.
- Parameters are stored with the salt, so a device change after restore simply re-derives on the next PIN set.
- Library: `argon2kt` 1.6.0 (JNI over the reference implementation). A known-answer test vector check runs in CI.

## 6. What PIN vs. biometric each protect

| Question | Answer |
|---|---|
| Is biometric encryption? | No. It authorises the use of K_bio inside the TEE/StrongBox; K_bio decrypts the DEK; the DEK decrypts the database. |
| Can the app be opened without the PIN? | Only with a strong biometric enrolled on this device, after the PIN was set. |
| Does the PIN alone secure contents? | The PIN feeds Argon2id to derive a wrapping key. The contents are secured by SQLCipher + DEK + Keystore. The PIN is one of two ways to unwrap the DEK. |
| What if the attacker has the DB file only? | Useless without the DEK, which exists only wrapped by device-bound keys. |
