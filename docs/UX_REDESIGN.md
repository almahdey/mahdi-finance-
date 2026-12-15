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

## 5. Independent review of the real screenshots

The CI job `screens` installs the debug build on a Pixel 6-size emulator (API 36), seeds a
six-month demo book through the app's own posting engine (`androidTest/DemoBook.kt`), and walks
18 screens in Arabic and in English (`androidTest/ScreenshotTour.kt`). The 36 PNGs are published
on the pre-release `screens-<branch>`. Every review below was done on those captures, not on
mock-ups.

| Reviewer | Brief | Result |
|---|---|---|
| A: first-time user, not an accountant (AR and EN) | Can each screen be understood in five seconds? Jargon, trust in the numbers, speed of entry, Arabic quality | 22 findings (1 blocker, 8 major) |
| B: visual and product design critic | Distinctive or template? Consistency, gold discipline, charts, RTL polish, older screens | 17 findings (6 major); verdict "partly futuristic" |
| C: verifier | Check every A and B finding against the pixels and the demo data; resolve conflicts | 30 confirmed, 8 partly, 1 not a defect; 5 new issues |

What changed in response (round 2, commit `2f32002`, and follow-ups):

- **Jargon (A1, A2):** per-person accounts read "Ali owes you", "You owe Ali", "Unpaid wages from
  …" (Arabic: لك عند…، دَين … عليك، أجور لم تستلمها من…). Ledger codes and empty system accounts
  appear only with "precise accounting terms" on. "Book currency" became "Main currency".
- **Numbers that contradicted each other (A3–A5):** the 30-day outlook says it counts dated
  payments only, and explains that planned work and unpaid wages are not cash until paid. Wage
  receipts say they pay for hours already counted. Activity day headers show earned and spent
  side by side instead of a net that mixed earnings with cash.
- **Transfers (A6):** default to a same-currency account and show labelled From/To pods with
  balances.
- **Home at a glance (A7):** the month's earned and spent are on the first screen.
- **Estimates (C):** Planning shows last month's recorded total instead of an extrapolated pace.
- **Arabic polish (A10–A13, B4, B5, B14):** one bidi rule for signed figures and percentages; a
  non-breaking space between code and number; د.ع and $ in Arabic on every screen; axis labels
  wrap or thin out instead of colliding; wording revised (سجّل instead of حفظ, العملة الأساسية …).
- **Gold discipline (B3, B9):** gold marks the primary action, "now" and the single alert;
  links are light, switches are teal (a selected state), limit bars are neutral until spending
  runs ahead of the month, then red.
- **Template look (B1, B2, B10, B12, B16):** row glyphs without discs; Accounts rebuilt on the
  shared row; the wealth composition uses a palette validated for colour-vision deficiency
  (OKLCH lightness 0.48–0.70, chroma ≥ 0.10, adjacent ΔE ≥ 13) with a one-column legend; the
  lock keypad matches the Quick Add keypad; Security opens with a status read-out.
- **Charts (B6, B7):** the net-worth line labels its range; the estimate is named at its end;
  past bars are brighter.

Not changed, with the reason:

- **Investments are valued at what you paid** (C, N1). The last price you enter is shown for
  reference. Valuing holdings at that price would change net worth and the engine; it is an
  owner decision, not a display fix.
- **Real backdrop blur** (B11). Compose on Android has no backdrop blur for arbitrary content; the
  glass is a layered gradient with an edge light.
- **Home quick-action keys** (C, N2) stay: the brief asks for quick actions on Home, and they open
  Quick Add already set to the right kind.

### Final review (D) and round 3

A fourth reviewer compared the round-2 captures with the originals, finding by finding:
18 fixed, 21 improved, 4 unchanged, none regressed; every number reconciled across Home,
Activity, Planning, Wealth and Accounts. Verdicts: jargon hidden, fast entry, edit/delete and
optional lock **pass**; Home at a glance, Arabic RTL and consistency **mostly pass**;
"futuristic and distinctive" **partial** ("cleaner but plainer").

Round 3 (commit `1cdd879`) answered the remaining items that are display decisions:

- **One bold element:** the Home reading sits in a single instrument console — layered glass,
  a gold bloom behind the number, an edge light and head-up-display corner brackets. It is the
  only framed surface on the screen; everything else stays on the open field.
- **Earned is not received:** Home says how much of the month's earnings is still unpaid.
- **Legibility:** net-worth scale labels sit on a dark plate where the line passes under them.
- **One name per thing:** holdings are named the same on Wealth and Accounts.
- **Security:** neutral read-out; the lock explained once, above its switch.

One reviewer note was checked and not acted on: the Arabic "500,000−" on the upcoming list is
the number rendered left-to-right with its minus in front (as on Activity), which is correct.
