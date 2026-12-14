# MAHDI FINANCE — UX/UI redesign: personal financial command center

Status: implemented on `claude/mvp-m1-foundation` (PR #2). Engine, schema, the 81 golden
vectors, backup format and encryption are unchanged.

## 1. Direction

Three directions were explored and critiqued before building (HORIZON: one trajectory as the
spine of Home; ORBITAL: instrument read-outs, bullet bars, an annunciator line; STRATA:
"available now" first, contextual verbs on every item). The build combines them:

- **Spine** (HORIZON): net position drawn as a trajectory with a gold "now" point and an
  estimated continuation; scrubbing it reads out any month.
- **Instruments** (ORBITAL): income vs spending as bullet bars against the previous period,
  a daily-spending strip, and one annunciator line for the most urgent fact.
- **Answers first** (STRATA): the largest number on Home is *money available now*, and every
  item that asks for action carries its verb (Pay, Collect, Record).

What makes it a command center rather than a bank app: no stack of cards. Home is one
continuous instrument panel on a deep-space field with a faint atmospheric glow; panels are
glass only where grouping carries meaning (sheets, the alert band, the security note).
Gold marks the present moment everywhere: the "now" point on the trajectory, today on the
daily strip, the active tab, the one primary action.

## 2. Design system

| Token | Value | Use |
|---|---|---|
| bg | `#05070C` | deep-space field |
| surface 1–3 | `#0D1119` `#131925` `#1B2231` | graphite layers (sheets, wells) |
| text 1/2/3 | `#EEECE6` `#A4AAB6` `#747C8A` | primary, secondary, tertiary ink |
| gold / bright / dim | `#D9B670` `#F4DFA8` `#8C6E39` | signature, primary action, "now" |
| electric / teal | `#5E9BFF` `#38D7C9` | selected data state, estimates only |
| positive / negative | `#41D49B` `#FF6E7A` | money in / out, always with a sign or word |
| warning | `#F2B451` | attention |

Type: **Readex Pro** for words (Arabic and Latin from one family, so mixed lines keep one
rhythm), **Saira** for figures (tabular, slightly condensed; Arabic-Indic digits fall back to
Readex). Both under the SIL Open Font License (`assets/licenses`). Scale: hero 44/50 light,
figures 30/20/15, title 22, heading 17, body 15, caption 13, micro 12.

Icons: one line-icon set (Phosphor geometry, MIT) drawn as vectors in `ui/design/Icons.kt`;
direction-sensitive icons are auto-mirrored in Arabic.

Charts (`ui/design/Charts.kt`): trajectory with projection cone, bullet bars with a
previous-period notch, income/spending columns, daily strip, cash path, progress and goal
rings, composition bar. Time always runs left to right, also in Arabic (the convention of
Arabic financial print), and every chart has a spoken description.

Motion: only in answer to a touch (sheets rise in 220 ms, Quick Add slides in, undo pill);
nothing animates on its own. The system "remove animations" setting is honoured.

## 3. Information architecture

Bottom command bar: **Home · Planning · [Add] · Activity · Wealth**. The gold Add sits in the
centre. More (accounts, categories, currencies, work and wages, advances, debts, investments,
settings, security, backup) opens from the gear on Home.

| Screen | Answers |
|---|---|
| Home | Money available now (after goal set-asides), what's left after this month's dues, net position and its trend, income vs spending for weeks / 6 / 12 months against the previous period, the next 30 days as a cash path, the few things that need attention. Sections can be hidden in Settings. |
| Quick Add | Amount on a large keypad, one category tap, save. Account, date and note are prefilled from the last entry of the same kind and change in one tap each. The save button states the result ("Save 25,000 on Groceries"); a consequence line shows what is left in the account. Hourly work: hours × rate (prefilled from the employer). Transfers read "not spending". |
| Activity | Month switcher, spent/earned summary, daily strip (tap a day to filter), filters (spending, income, moves, debts, investments), search, date groups with the day's net. A tap opens the transaction sheet: edit, delete (asked once, then Undo), restore. |
| Planning | This month's spending against limits with a pace marker, limits with a Record verb, goals with rings and the monthly amount needed, commitments (pay / collect), expected income, the 30-day outlook. |
| Wealth | Net position, own vs owe, composition (cash, investments, digital, property, owed to you), holdings with the date of their last valuation or recorded price, debts with Pay. Property kind (land, property, gold, vehicle, business) is set per holding. No market data is fetched or invented. |

Plain terms throughout; the journal (debit/credit lines) appears only when "precise
accounting terms" is turned on in Settings.

## 4. Security model (unchanged strength, optional lock)

- The database is SQLCipher-encrypted in every mode. Without a PIN the database key is
  wrapped by a non-exportable Android Keystore key (AES-GCM) that only this app on this
  device can use.
- The app lock is **off by default** and explained in Settings → Security. Turning it on
  wraps the same database key with an Argon2id-derived PIN key (attempt throttling as before);
  biometric unlock can then be added. Turning it off asks for the current PIN.
- Screenshots and the recents preview stay blocked (`FLAG_SECURE`); no network permission.
