# 08 — Backup, Restore and Google Drive Architecture

Addendum §5. The app works fully without Google Drive. Drive is an optional destination for an encrypted archive that the app produces locally anyway.

## 1. Components

```mermaid
flowchart LR
  subgraph Device
    DB[(mahdi.db<br/>SQLCipher)]
    BS[BackupService]
    OUT[(Outbox<br/>app-private dir)]
    RS[RestoreService]
    STG[(Staging dir)]
    SNAP[(Pre-restore snapshots)]
    WM[WorkManager<br/>UploadWorker · PruneWorker]
    SAF[Storage Access Framework<br/>ACTION_CREATE_DOCUMENT / OPEN_DOCUMENT]
  end
  subgraph Google
    AC[AuthorizationClient<br/>play-services-auth]
    DRV[(Drive appDataFolder<br/>hidden, app-only)]
    UD[(User-visible Drive<br/>via Drive's document provider)]
  end
  DB -->|sqlcipher_export to temp DB<br/>with ephemeral key| BS
  BS -->|.mfbk: chunked AES-256-GCM| OUT
  OUT --> WM -->|resumable upload<br/>scope drive.appdata| DRV
  WM -->|verify checksum + size| DRV
  AC -. access token .-> WM
  OUT -->|manual export| SAF --> UD
  DRV -->|download| STG
  SAF -->|import file| STG
  STG --> RS
  RS -->|integrity + ledger checks| RS
  RS -->|1 snapshot current| SNAP
  RS -->|2 atomic swap| DB
```

## 2. Archive format `.mfbk` (version 1)

```
┌────────────────────────────────────────────────────────────────┐
│ magic "MFBK" (4) │ format_version u16 │ header_len u32          │
├────────────────────────────────────────────────────────────────┤
│ HEADER (CBOR or JSON; plaintext, authenticated as AAD)         │
│   archive_id (UUID) · created_at (UTC) · app_version           │
│   schema_version · lineage_id · install_id · data_generation   │
│   wrapped_file_key: AES-256-GCM(BMK, file_key) + nonce         │
│   recovery_slots[]: one per enabled method (D-03, 14_…)        │
│     {method, kdf params + salt, AES-GCM(KEK_method, BMK)}      │
│     (Block Store holds the BMK itself → no slot needed)        │
│   chunk_size (65536)                                           │
│   → contains NO amounts, names, counts or balances             │
├────────────────────────────────────────────────────────────────┤
│ ENCRYPTED MANIFEST (first GCM chunk)                           │
│   record counts per table · first/last entry date              │
│   net worth (book) at backup time · base currency              │
│   SHA-256 of payload · device model (optional)                 │
│   payload_db_key (ephemeral SQLCipher key of the payload DB)   │
├────────────────────────────────────────────────────────────────┤
│ ENCRYPTED PAYLOAD (GCM chunks; nonce = 8-byte random prefix ‖  │
│   u32 counter; AAD = header hash ‖ chunk index ‖ is_final)      │
│   payload = SQLCipher DB produced by sqlcipher_export, itself  │
│   encrypted with the ephemeral payload_db_key                  │
├────────────────────────────────────────────────────────────────┤
│ trailer: total chunk count + final flag (inside last chunk)    │
└────────────────────────────────────────────────────────────────┘
```

- **No plaintext on disk at any point.** `sqlcipher_export` writes to a temporary database encrypted with a random *ephemeral* key (`ATTACH … KEY`). That still-encrypted file is streamed through the GCM writer and then deleted. The ephemeral key travels only inside the encrypted manifest. On restore, the outer layer is decrypted first, then the payload DB is attached with its ephemeral key and `sqlcipher_export`ed into a staging DB keyed with the device's current DEK. Double encryption costs little and avoids ever writing SQLite pages in plaintext.
- **Truncation, reordering and tampering** are detected: a final-chunk flag and the chunk index are in the AAD; the header is in every chunk's AAD.
- A plaintext header is needed to find the key-derivation input before decryption. It intentionally holds only random identifiers, versions and timestamps.

## 3. Backup flows

### 3.1 Manual backup (§5)

1. User taps "Back up now". The vault must be unlocked, which it is while the app is in use.
2. BackupService:
   1. Takes a read transaction.
   2. Runs `sqlcipher_export` to a temporary DB.
   3. Streams the result into an encrypted `.mfbk` in the outbox.
   4. Computes SHA-256 of the archive file.
   5. Re-opens the archive and fully decrypts it as a check (catches writer bugs).
   6. Inserts a `backup_record` row (CREATED).
3. If Drive is connected, upload runs immediately (§4). Otherwise the archive stays as a **local backup** (kept: last 3).
4. Optional "Export to file…" through SAF (§6).

### 3.2 Scheduled backup (§5) — under the Model B key design (D-02)

- Schedule: daily or weekly (default weekly), with options "Wi-Fi only" and "only while charging" for upload.
- **Archive creation** needs the database key, so it happens at the **end of an unlocked session** (lock or app backgrounded) when `now ≥ next_due`. Typical time is ≤ 1–2 s for a personal ledger; budget and test with 50k lines.
- **Upload** does not need the database key, only an OAuth token. A WorkManager `UploadWorker` with network constraints uploads outbox archives in the background, retries with exponential backoff and survives reboots.
- If the app is never opened, no new data exists, so missing a scheduled archive loses nothing. The rule "backup when due at session end" covers every change ever made.

## 4. Google Drive integration

| Topic | Design |
|---|---|
| Authorization | Explicit, user-initiated: S-70 "Connect Google Drive" → `Identity.getAuthorizationClient(ctx).authorize(AuthorizationRequest(scopes = [drive.appdata]))` → the Google consent screen. **Verified:** Google's Android docs recommend `AuthorizationClient`; later calls return a token "without any user interaction" while the grant stands; `revokeAccess()` exists. |
| Scope | `https://www.googleapis.com/auth/drive.appdata` only (hidden, app-specific folder). Its sensitivity classification is to be verified in Phase 8 (believed non-sensitive/recommended). It affects whether Google app verification is required for distribution beyond test users. |
| Background token | UploadWorker calls `authorize()`. If the result `hasResolution()` (consent needed again), the job stops and a notification asks the user to open the app. There is no silent failure: S-70 shows "Drive authorization needed". |
| Tokens at rest | None stored by the app (Play services manages the grant). Only the account email is stored, encrypted in the DB, for display. |
| API client | Minimal REST v3 client on OkHttp: `files.create` (resumable upload, `parents=["appDataFolder"]`), `files.list` (`spaces=appDataFolder`), `files.get` (metadata and `alt=media`), `files.delete`. This avoids the large `google-api-client` dependency tree, and it is testable with MockWebServer. |
| Drive file metadata | name `mahdi-<UTC yyyyMMddTHHmmssZ>-g<generation>.mfbk`; `appProperties`: `fmt=mfbk1`, `schema`, `gen`, `lineage`, `install`, `sha256`. **No financial data** in names or properties. |
| Upload verification (§5) | After upload, `files.get(fields=id,size,sha256Checksum,md5Checksum,appProperties)`; compare size and checksum with the local file. A match → `VERIFIED`; a mismatch → delete the remote file, mark `FAILED`, retry. (`sha256Checksum` availability to be verified in Phase 8; `md5Checksum` fallback.) |
| Version history (§5) | S-70 lists all archives in appDataFolder: date, app/schema version, size, verified status, "this device / other device". |
| Retention | Keep the last 10, plus 1 per month for 12 months. Pruning runs **only after** a new archive is VERIFIED, and never deletes archives from another `install_id` without asking. |
| Disconnect | `revokeAccess()` + clear the stored email. Remote archives remain until the user deletes them (an option is offered). Local data is untouched. |
| Quota/errors | 403 storage quota → stop, notify, keep the outbox. 401 → re-authorize. 5xx/network → retry with backoff. Each outcome is recorded in `backup_record.error_code`. |
| No Drive | Everything else works. Backups go to the local outbox and manual export (SAF). |

## 5. Restore

### 5.1 Restore preview (§5)

1. Pick a source: a Drive version (download to staging) or a file (SAF open).
2. Read the header (plaintext). If the BMK is not available locally (new device), obtain it from the first recovery method that works: Block Store automatically, if enabled; otherwise the backup password or Recovery Key opens its slot (`14_…` §5). Then unwrap file_key and decrypt the **manifest** only.
3. Show (S-71): backup date, app/schema version, origin device, record counts, date range of entries, net worth (book) at backup time, and the **conflict analysis** (§5.2).

### 5.2 Conflict detection (§5 "never overwrite a newer local database silently")

Local `meta` holds `lineage_id` (created with the book), `install_id` and `data_generation` (+1 per committed write).

| Case | Condition | Behaviour |
|---|---|---|
| C0 | Local database empty or new install | Normal confirmation |
| C1 | Same lineage, archive.gen = local.gen | "Identical to your current data" — nothing to restore |
| C2 | Same lineage, archive.gen < local.gen | **Local is newer.** Show how many entries and changes will be lost and the latest local entry date. Requires **typed confirmation** ("RESTORE" / "استعادة"). Snapshot first. |
| C3 | Same lineage, archive.gen > local.gen | Archive is newer (e.g. continued on another device). Standard confirmation; snapshot first. |
| C4 | Different lineage | "This backup is a different financial book." Typed confirmation; snapshot first. |

**No merging in v1.** Restore replaces the whole database, with a guaranteed undo snapshot. Record-level merge is a sync feature, out of scope per assumption A-01.

### 5.3 Safe restoration (§5 "never delete local records when backup or restoration fails")

```mermaid
sequenceDiagram
  participant U as User
  participant R as RestoreService
  participant S as Staging
  participant L as Live DB
  U->>R: Confirm restore
  R->>S: Decrypt payload → staging DB (re-keyed to current DEK)
  R->>S: PRAGMA cipher_integrity_check / integrity_check / foreign_key_check
  R->>S: Run migrations if schema_version < current
  R->>S: Ledger checks: INV-01/03/04 (balanced entries, trial balance = 0, A−L = Equity)
  R->>S: Compare counts and payload SHA-256 with manifest
  alt any check fails
    R-->>U: Restore aborted — live data untouched (staging deleted)
  else all pass
    R->>L: Create pre-restore snapshot (encrypted .mfbk, kept 7 days or until dismissed)
    R->>L: Close DB → atomic rename(staging → live), keep old file as live.bak until reopen succeeds
    R->>L: Re-open, re-run INV-03 → success → delete live.bak
    R-->>U: Restored. "Undo restore" available from snapshot.
  end
```

- Every step before the rename is on copies. The rename is atomic on the same filesystem. If re-opening fails, `live.bak` is renamed back.
- The audit log records the restore (time, archive id, case C0–C4).

## 6. Manual export to user-accessible Drive files (§5, decision D-07)

> **Rev 2 (Q-10 option B, D-20).** The encrypted `.mfbk` export/import with the **passphrase slot only** is delivered in **P4**. It uses the format of §2, the key path and staged restore of `14_…` §8, and the gate tests TBK-17…23.
>
> P8 adds the following on top of the same format, without changing it:
> - Drive upload;
> - scheduled backup (D-02);
> - optional Block Store and Recovery Key methods (D-03).

- "Export…" opens the system file picker (`ACTION_CREATE_DOCUMENT`). The user can choose **Google Drive** (via the Drive app's document provider), Downloads, a USB drive, etc. No additional OAuth scope.
- Formats:
  1. **Encrypted backup `.mfbk`** — restorable with "Restore from file".
  2. **Reports as PDF/CSV** — plaintext by nature; a warning dialog says so.
- Alternative if preferred: add the `drive.file` scope and upload into a visible "MAHDI FINANCE" folder. Not recommended, because it adds OAuth surface for no functional gain.

## 7. Backup-key recovery and loss scenarios (§5 "document") — revised for D-03

"Recovery method" = whichever methods the owner enables per D-03 (`14_…`). The recommended Option B has two: backup password (M2) and Block Store (M3), plus an optional Recovery Key (M1).

| # | Situation | Outcome | User action |
|---|---|---|---|
| K1 | Phone lost; new phone restored with Google restore using the old screen lock; M3 enabled | **Full recovery, nothing to type** (if M3 is verified to work on the device path used) | Install → "Restore from Drive" → choose version |
| K1b | Phone lost; M3 unavailable (new phone "set up as new", Smart Switch, or M3 off); user knows the backup password or has the Recovery Key | **Full recovery** to the last verified backup | Install → "Restore from Drive" → enter password/key → choose version |
| K2 | Phone lost **and** no enabled method works (password forgotten, key lost, M3 unavailable) | **Backups unrecoverable.** No backdoor exists by design. | — (mitigated by two independent methods and the optional 6-monthly password check) |
| K3 | Forgot app PIN; biometric still works | No data loss | Unlock with biometric → Security → set new PIN |
| K4 | Forgot app PIN; no biometric; a recovery method works | Data since the last backup is lost | Clear app data → restore (K1/K1b) |
| K5 | Forgot app PIN; no biometric; no backup | **Local data unrecoverable** (by design) | — |
| K6 | A recovery secret is exposed (password or key leaked) | Archives readable by whoever holds it plus Google access | Change that method → re-wrap retained archives (offered) → optionally rotate the BMK |
| K7 | Google account inaccessible | Local data intact; Drive backups inaccessible | Connect another account; export `.mfbk` files manually as a second copy |
| K8 | Device factory reset or Keystore wiped | Local DB unrecoverable (device keys gone) | Restore (K1/K1b) |
| K9 | Archive corrupted/tampered | Detected (GCM). Live data untouched. | Choose another version |
| K10 | App uninstalled | Local data deleted by Android; Drive appData archives remain (until the app's Drive data is deleted by the user) | Reinstall → K1/K1b |
| K11 | Thief knows the old screen lock and gets into the Google account (M3 enabled) | Thief could restore and read backups **without the app PIN** | Owner question Q-02; mitigated by theft-protection settings and by changing the Google password promptly |

The app reminds the user if no verified backup exists for 30 days, and warns if fewer than two recovery methods are enabled.

## 8. Integrity checks summary (§5)

| Stage | Check |
|---|---|
| Creation | Full decrypt-verify of the new archive before marking it CREATED |
| Upload | Remote size + checksum vs local |
| Restore download | SHA-256 vs `appProperties.sha256` |
| Decryption | GCM tag per chunk, header-in-AAD, final-chunk flag, chunk count |
| Database | `cipher_integrity_check`, `integrity_check`, `foreign_key_check` |
| Ledger | INV-01, INV-03, INV-04; cache tables rebuilt and compared |
| Manifest | Record counts + payload SHA-256 |
