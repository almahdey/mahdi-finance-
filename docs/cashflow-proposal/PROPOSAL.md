# CASH FLOW: product redesign and design proposal (Phase 1)

**Status: proposal for approval.** No application code, database schema, financial logic,
dependency or build setting was changed to produce it.

**Mockups:** every picture under `mockups/png/` is a mockup with illustrative data,
generated from `mockups/*.py` (HTML rendered by Chromium). None is a screenshot of an
implemented screen.

**Research and working documents:** `research/`.

Language: Arabic is the default interface language; English is fully supported. Sample figures
use one consistent book (rate 1 USD = 1,310 IQD, the user's own rate entered on 14 Dec 2026).

---

## 1. Product vision and design principles

**Vision.** CASH FLOW shows a person, in one glance, how much money they can actually spend now,
what is theirs but not in hand yet, and where their money is heading, without asking them to think
like an accountant. Under the surface stays the existing double-entry engine, so every number is
exact.

**Principles (each one is testable).**

1. **Real vs expected is visible everywhere.**
   - Recorded money is lit (teal).
   - Money not received yet is blue and dotted or dashed.
   - A gold **Now line** separates the two on Home, Forecast and history.
2. **One big number per screen.** Home's is *available liquidity*. Everything else on the screen
   explains it: what it includes and what it excludes.
3. **Every amount carries its currency.** "1,750.00 $" and "2,292,500 د.ع" are never shown bare.
   Thousands separators appear everywhere, also while typing.
4. **Nothing is counted twice and nothing is invented.**
   - Earned-unpaid wages, reimbursement claims and loans to others are never liquidity.
   - Prices and valuations always show their date and source.
5. **Two taps for daily actions.** Add money and spend are one tap to open, one tap to save, with
   Undo.
6. **Still until money moves.**
   - Motion answers an action (money arrives, a transfer pours).
   - Nothing moves for decoration on screens you read.
7. **Plain words.** No debit/credit, receivable or accrual in the default interface. A "precise
   accounting terms" switch keeps the full ledger reachable.
8. **Arabic first.** Layout, wording and the direction of time are designed in Arabic, then mirrored
   for English, not the other way round.

---

## 2. Brand identity and logo direction

![Brand board](mockups/png/00-brand.png)

**Name.** `CASH FLOW`, a Latin wordmark in every language. Its Arabic companion line is
«مركز قيادة أموالك» (the English line on the splash: "Your personal money command center").

**Mark.** A basin seen in section: the shape of a pool or a river bed, with no ring.
- On one side of a gold vertical **Now line** the water is lit teal: money already recorded.
- On the other side the surface is a dotted blue line: money expected.
- A bead sits where the Now line meets the water.

The mark draws the product's one rule, real versus expected. It reads at 24 px and in one colour
(themed icons), and contains no initials, person or place. It does not mirror between languages:
the lit side sits on the right, which is the past side in Arabic, the default language.

A first ringed version read as a gauge or a pie chart in the design review and was redrawn.

**Wordmark.** Saira, tracked about 0.12 em. The same gold hairline separates CASH and FLOW, so the
wordmark carries the mark's Now line.

**Launcher icon.** Adaptive icon: the mark on a graphite field, plus a monochrome layer for
themed icons. Launcher label: "CASH FLOW".

**Splash.** Android's own launch screen (the SplashScreen API, used on every supported version):
- the mark as an animated vector icon inside the system's icon circle;
- the wordmark as the branding image;
- one line of trust («مشفّر على هذا الهاتف، بلا إنترنت»).

There is no second, custom splash screen after the system one. See `mockups/png/00-splash.png`.

**Where the brand changes** (user-facing only):
- launcher name and icon;
- splash and lock screen wordmark;
- the biometric prompt title ("Unlock CASH FLOW");
- About;
- backup file name (`cashflow-2026-12-15.mfbk`) and the "not a backup" message;
- the KDF benchmark text;
- report and export headers.

**Package identity (decision D4).**
- The Android `applicationId` is `com.mahdi.finance` and is not shown in the app.
- Changing it would install a *different* app: existing data would stay with the old one and move
  only through a backup and restore.
- **Recommendation:** keep the applicationId now, so updates keep the data. Revisit it once, before
  any store listing, with a guided backup-and-restore migration.
- Internal class names (`MahdiApp`, `Theme.Mahdi`) and the signing secret name can be renamed
  without user impact.

**Upgrade continuity blocker.** Today every CI build is signed with a different key, because
`MAHDI_SIGNING_SEED` is not set. Android therefore refuses to install a new build over an old one;
the user must uninstall, which destroys the data unless a backup exists. A stable signing key
(owner action) is a **precondition** for the "no data loss on upgrade" requirement.

---

## 3. Colour system and typography

| Role | Colour | Allowed for | Contrast on #05070C |
|---|---|---|---|
| Void | #05070C | background | n/a |
| Graphite | #0D1119 / #131925 / #1B2231 | sheets, wells, tracks | n/a |
| Ivory | #EEECE6 | primary text, signed changes (with + / − and ▲▼) | 17.1:1 |
| Secondary / tertiary ink | #A4AAB6 / #8A92A0 | labels / captions | 8.6:1 / 6.4:1 |
| **Gold** | #D9B670 (bright #F4DFA8) | **Now and your hand only:** the Quick Add hub, the nav bead, the Now line, one primary button per screen. **Never data.** | 10.4:1 |
| **Teal** | #38D7C9 | spendable now (liquidity, recorded inflows) | 11.3:1 |
| **Electric** | #5E9BFF | not real yet: forecast, owed to you, scenarios. Always dotted or dashed. | 7.3:1 |
| Stone | #A4AAB6 | investments (a precise list, not a colour show) | 8.6:1 |
| Slate hatch | #646C80 | what you owe (a shadow, not an alarm) | 3.8:1 (non-text) |
| **Coral** | #FF6E7A | the **only** alert colour: △ may happen, ● is happening; always with a sentence | 7.5:1 |

**Retired colours.**
- Green #41D49B: indistinguishable from teal, 1.06:1.
- Amber #F2B451: indistinguishable from gold, 1.05:1.
- Rose debt tones.

These pairs fail under colour-vision deficiency. Shape (solid, dotted, hatch) always carries the
meaning too.

**Selected states** (chips, radio buttons, tabs) are ivory, never teal or gold. This keeps teal
for "spendable" and gold for "now and your hand". A lint rule in the codebase will forbid Teal and
Gold outside their approved components.

**Typography.**
- **Saira** with tabular figures for every amount, keypad and chart scale.
- **Readex Pro** for all words, Arabic and Latin from one family.
- Both fonts are already bundled under the SIL OFL.
- Hero amount: 46/300. Title: 26/600 Readex. Body: 15. Caption: 12.5.
- Western digits are the default (format with `ar-IQ-u-nu-latn`). Arabic-Indic digits ٠–٩ are
  offered at first run and set in Readex, because Saira has no ٠–٩.

---

## 4. Main navigation concept

![Navigation states](mockups/png/14-navigation.png)

An **arc of five destinations around a gold Quick Add hub**, anchored at bottom-centre.

**Geometry** (dp, on a 412×892 screen):
- The hub is a 60 dp disc, with a 64 dp touch target, centred 66 dp above the bottom inset.
- Five destinations sit on a radius of 96 dp at 0°, ±39° and ±78° from vertical.
- Targets are 48 dp and always labelled (12 sp).

**Order, start → end:** Investing, Activity, **Home** (apex), Forecast, Planning.
- The past (Activity) sits on the past side and the future (Forecast) on the future side, matching
  the time rule (§20).
- In Arabic the start side is the right.

**States.**
1. **Resting:** the active item is filled, with a 6 dp gold bead that slides along the track in
   240 ms.
2. **Long-press the hub** (400 ms) for Add money, Transfer, Spend and Hours. These are also TalkBack
   custom actions.
3. **Swipe up on the hub, or ⋯ in the top bar,** opens the **Tools** sheet:
   - work and wages, reimbursements;
   - reports, statement library;
   - backup, settings;
   - all accounts, currencies and rates.
4. **Scrolling down folds the arc into the hub;** scrolling up restores it. Never under TalkBack;
   hidden while the keyboard is up.
5. **Automatic fallback:** a standard 5-item bar with a docked Quick Add button. It switches on at
   font scale ≥ 1.3, in landscape and on wide screens, and is also available as a setting.

**One-hand reach.** All targets lie within about 270 dp of either thumb. The two far ends hold the
least-used destinations.

**Accessibility.** The arc is a `selectableGroup` of five `Role.Tab` items, read after the page
content.

---

## 5. Full information architecture

```
Home (السيولة)            Planning (التخطيط)        Activity (النشاط)
 ├ available liquidity     ├ spending limits          ├ search
 ├ river + Now bead        ├ planned purchases        ├ filters: type, account,
 ├ account pools → account ├ goals + savings split    │  currency, date range
 │   ├ add / spend /       ├ debts & repayment plans  └ transaction sheet
 │   │  transfer / recurring├ commitments (recurring)     edit · delete · undo
 │   ├ history             └ "what you owe" plan
 │   └ edit · currency
 ├ wealth tiers (now / yours-not-received / long-term / you owe = net)
 ├ alert (conditional) · coming up · recent · today's statement

Forecast (التوقعات)        Investing (الاستثمار)       Quick Add (hub)
 ├ horizon 1/3/6/12 mo     ├ by type (all classes)     spend · income · transfer ·
 ├ river w/ scenario band  ├ Iraq Stock Exchange       work hours; long-press:
 ├ warnings + fixes        │   ├ Market (directory)    add money / transfer /
 ├ scenario table          │   └ My stocks             spend / hours
 ├ what-if simulator       ├ property, land, gold
 └ sources & confidence    ├ funds/ETF/bonds, crypto
                           └ private business (%)
Tools (⋯ / swipe up): Work & wages · Reimbursable expenses · Reports & exports ·
Statement library · Backup & restore · Settings (language, display currency,
security, precise terms) · All accounts · Currencies & rates · About
```

**Simplified away (merged, not lost):**
- "Exchange" becomes a transfer between different currencies; the rate field appears by itself.
- "Opening balance" becomes the new account's "How much is in it now?".
- "Advances" moves into Work.
- "Debts" becomes people in Planning.
- "Analysis" becomes the Forecast and Activity summaries.
- "Calendar" becomes Coming up and Forecast.

---

## 6. Home: the financial universe

![Home](mockups/png/01-home.png)

From top to bottom:
1. **Reading.**
   - Available liquidity, one number: **8,785,200 د.ع**.
   - Its composition: 8,235,000 د.ع plus 420.00 $ at your rate of 1,310, dated.
   - **What is left after the next 30 days of bills:** 4,610,200 د.ع (bills 4,175,000).
   - What it **excludes**: 3,578,125 د.ع that is yours but not received. That is wages of
     $1,750 + $687.50, refunds of 185,000 and a loan to Karim of 200,000, each listed on tap.
   - A compact ○ د.ع ○ $ switch changes the display currency; records keep their own currency.
2. **The river.**
   - Recorded liquidity for the last 30 days is lit teal water on a **zero baseline**.
   - The next 30 days are expected mist, with the conservative–optimistic band.
   - The gold Now line carries the **Now bead**: the owner's "central bubble", here meaning
     liquidity only.
   - Pins mark large known events; hollow pins are uncertain ones.
   - Exact readings sit on dark plates where the river starts and where the expected path ends; no
     figure is ever set on the water.
   - The **gold Now line** continues from the bead down to the Quick Add hub, behind every panel.
     Adding money literally pours into "now".
   - A one-line legend, shown on first run only, explains the river: "Height is your liquidity. Lit
     is recorded, mist is expected."
3. **Account pools.**
   - Equal 60 dp circles in the user's own order. Fill height = balance ÷ the largest liquid balance.
   - The exact amount and currency are printed **below** the glass.
   - Tap a pool to open the account. "+" adds an account, which then appears automatically as a new
     pool. Past six pools comes "All accounts (n)".
   - Sizing bubbles by value was rejected: land against a wallet is 243:1, which leaves the wallet
     an untappable dot, and area is read inaccurately.
4. **Wealth tiers.** One line by "how soon it becomes cash": available now 8,785,200 · owed to you
   3,578,125 · long-term 55,343,000 · you owe −7,593,000 → **net 60,113,325 د.ع**
   ("includes estimates"). Each total is computed once, so nothing is double counted.
5. **Alert (only when needed),** worded as a condition with a date: "If wages are 20 days late,
   liquidity may fall below your 1,500,000 floor on 15 Jan".
6. **Below the fold:** next 30 days (dated, with uncertain items in blue), recent activity, and
   today's statement.

**Consolidated vs single views.**
- Home is consolidated by default.
- Tapping a pool focuses that account: same reading, its own river and actions.
- The tiers line opens Liquidity, Owed to you, Investing, or What you owe as lists with exact
  figures.

---

## 7. Account management

![Accounts](mockups/png/03-accounts.png)

**Account page.**
- The pool enlarged, with the balance and one line of plain description ("Bank, Iraqi dinar,
  counted as liquidity").
- Four actions: **Add money, Spend, Transfer, Recurring**.
- History as plain rows.
- Edit (name, type, currency) is behind the pencil icon.

**New account: four fields, one screen.**
1. Name.
2. Type, as chips: Cash, Bank, E-wallet, Credit card.
3. Currency, as radio buttons: ○ دينار ○ دولار ○ أخرى…
4. "How much is in it now?"

Advanced options (account number; exclude from liquidity) live later, on the account page. The
new account appears on Home at once.

**Renaming.** "Cash on Hand" becomes **«السيولة النقدية» / "Cash liquidity"**.

**Changing an account's currency (decision D12).**
- *Allowed directly* only while the account has no records.
- *Otherwise* a guided "move to a new account in USD" that records an exchange at your rate and
  archives the old account.
- History is never rewritten. Posted entries are immutable by design (database triggers), and that
  stays.

---

## 8. Quick transaction entry

![Quick Add](mockups/png/02-quick-add.png)

**The screen.**
- One full-height sheet with a type radio row: Spend · Income · Transfer · Work hours.
- A large amount with **live separators** (25,000) and a gold caret.
- **○ د.ع ○ $** as radio buttons.
- A live "left in account" line.
- Account chips (last used first) and eight category tiles (recent first, "Others" for the rest).
- Date, note and receipt chips, preset to today, none and none.
- A keypad: 000 for IQD, a decimal point for USD.
- One gold Save button that states the result: "Save IQD 25,000 on Food".

**Recording "25,000 dinars on groceries from cash" takes three taps after the digits:** the hub,
Food (often already preselected from recents), Save. Undo stays for 6 seconds.

**Smart defaults.**
- The last account used for each type.
- The account currency drives the currency radio.
- Recent categories.
- A transfer between different currencies shows a rate field pre-filled with your rate.
- Work hours prefill the employer's rate and currency.

**Edit, delete and undo.** From any transaction sheet:
- **Edit** opens the same Quick Add, prefilled.
- **Delete** asks once, then shows Undo.
- The ledger keeps its reversal-and-replacement history, invisibly.

**Attachments (new).**
- Receipt photos are stored **encrypted** inside the app's storage and included in backups.
- Size cap and compression are decision D13.

---

## 9. Work hours and reimbursable expenses

![Work](mockups/png/04-work.png)

**Hours and wages tab.**
- "Wages earned, not received": **2,437.50 $** with the tag *not spendable yet*.
- Broken down so it reconciles with the sessions listed:
  - November: 70 h × 25.00 $ = 1,750.00 $, expected about 5 Jan;
  - December so far: 27.5 h = 687.50 $;
  - total about 3,193,125 د.ع at your rate.
- Two actions: **I received wages** and **Log hours**.
- Sessions list, with a calendar view.
- One sentence explains why wages are never counted twice.

**Reimbursable expenses tab** (new, adjacent and separate):
- Each record has:
  - a description and a configurable category (Transport, Medical, Safety/PPE, Accommodation,
    Meals, Other);
  - amount and original currency, date, employer or project;
  - status: Not submitted → Claimed → Partly / Fully reimbursed;
  - amount reimbursed, the outstanding balance, and a receipt.
- **Accounting:** paying the expense moves cash into a per-employer claim. It is not an expense, not
  income and not liquidity. Receiving the refund moves the claim back to cash.
- Header: "Waiting to be reimbursed **185,000 د.ع**", tagged *not wages, not liquidity*.

---

## 10. Multi-currency interaction flows

![Wage received in another currency](mockups/png/05-wage-fx.png)

**Rules.**
- Every input shows its currency.
- Small choices are radio buttons.
- Amounts are kept in their original currency with the rate used.
- Totals are converted to the display currency with the rate and its date shown.
- Converted figures are marked ≈ when the rate is yours rather than the transaction's own.

**Mandatory scenario: 70 h × $25 = $1,750, paid in IQD.**

| Step | What the user sees | What the engine records |
|---|---|---|
| Log 70 h at $25 | "Wages earned, not received: 1,750.00 $ (outside liquidity)" | Dr claim on the employer **in USD** 1,750.00 / Cr wage income, at 1,310 (book 2,292,500) |
| Receive 2,275,000 IQD | Entitlement 1,750.00 $ · Received 2,275,000 د.ع · Rate on receipt 1,300 (from the two amounts) · Covers 1,750.00 $ · **Still owed 0.00 $** · Exchange difference −17,500 د.ع | Dr Salary account IQD 2,275,000 / Cr USD claim 1,750.00 (book 2,292,500) / Dr FX loss 17,500 |
| Partial: receive 1,300,000 IQD | Covers 1,000.00 $ · **Still owed 750.00 $** · FX difference −10,000 | Cr USD claim 1,000.00 (book 1,310,000) / Dr IQD 1,300,000 / Dr FX loss 10,000 |
| Receive in USD | Enter 1,750.00 $ into a USD account | Same-currency settlement (works today) |

**Never:**
- comparing USD against an IQD balance;
- calling a correct payment an overpayment;
- counting the wage as liquidity before it arrives;
- counting it again when it arrives.

The root cause of today's defect is in §24 (D1).

**Transfers between currencies.**
- Choose from and to; when the currencies differ, a rate line appears, pre-filled and editable.
- The received amount is computed and editable.
- An exchange difference is shown only for claims settled at a different rate, not for a plain
  exchange.

---

## 11. Planning

![Planning](mockups/png/06-planning.png)

**Sections:**
- **Spending limits:** a bar per category, a gold "today" marker, and coral once spending runs
  ahead of the month.
- **Planned purchases:** each is dated and linked to Forecast. The new phone is flagged "risky if
  wages are late".
- **Goals and savings allocation:** rings, plus the monthly amount needed.
- **Debts and repayment plans:** per person, with payoff date from the plan.
- **Commitments:** recurring rent, generator subscription, loan instalments.

Last month's real total replaces any "at this pace" extrapolation; one large early payment such as
rent made that misleading.

---

## 12. Forecast and scenario simulation

![Forecast](mockups/png/07-forecast.png)
![What if](mockups/png/08-scenario.png)

**The screen.**
- A horizon selector: 1 / 3 / 6 / 12 months. Daily resolution up to 3 months, weekly to 6, monthly
  to 12.
- The headline is rounded and qualified: "about 4.1 million د.ع on 15 Mar (realistic)", with
  **confidence stated as a count**: "4 of 11 items uncertain".

**The river.**
- 14 recorded days lit, then the realistic path dashed.
- The conservative–optimistic band as dotted mist.
- **Your floor** as a coral dashed line.

**The warning names a cause, a date and a fix:**
- "In the conservative case (wages 20 days late) liquidity falls below your 1,500,000 floor on
  15 Jan, the day of the phone purchase."
- "Suggested fix: move the phone to 26 Jan."

**Scenario table:**

| | Conservative | Realistic | Optimistic |
|---|---|---|---|
| On 15 Mar | 1,085,200 | 4,102,700 | 4,552,700 |
| Lowest point (date) | 803,700 (24 Feb) | 2,174,700 (4 Feb) | 3,218,700 (27 Jan) |

**What it is based on.** Each assumption is tagged:
- *you entered*: rent, loan, fees, the phone;
- *from your history*: everyday spending ≈ 38,000 a day;
- *assumption*: wage dates and the rate 1,310.

**Income model.**
- Wage receipts come from work sessions and rates, with dates from the employer's payment history
  (for example "usually 7–20 days after month end").
- Earned-unpaid wages are expected inflows, **never** current cash.
- Recurring income and other expected income are entered by the user.
- Every inflow is *confirmed* or *uncertain*.

**Expense model.**
- Recurring commitments, debt instalments, planned purchases and investment contributions.
- Everyday spending from your own history: median daily spend of the last 90 days, by scenario.

**Scenarios.**
- **Conservative:** wages late by the 90th-percentile delay, spending at the 75th percentile, no
  uncertain extras.
- **Realistic:** median delay, median spending.
- **Optimistic:** earliest typical delay, lower spending.

**What-if simulator.** Stackable chips:
- delayed salary, reduced income, unexpected expense, large purchase;
- new investment, debt repayment, exchange-rate change.

Sliders set the size. Results are numbers: lowest point (before → after) and first day below the
floor. **The recorded plan never changes**, and scenarios can be saved and compared.

**Multi-currency.**
- USD inflows (wages) stay in USD in the detail rows and convert at the rate assumption shown.
- The rate-change chip re-runs the conversion.

---

## 13. Investments

![Investing](mockups/png/09-investments.png)

**All asset classes behind one model**, each showing only the fields it needs:

| Class | Key fields |
|---|---|
| Listed stocks (ISX and others) | quantity, price, fees, dividends, bonus/rights issues |
| Funds / ETFs, bonds and fixed income | units or face value, coupon, maturity |
| Gold and metals | grams, price per gram |
| Land, real estate | your valuation and its date |
| Private company / project | ownership %, invested amount, distributions |
| Crypto | units, price |
| Other | free valuation |

Every class also has a purchase date, cost basis with fees, and the original currency.

**For each holding:**
- cost;
- current value at **your latest price or valuation, with its date and source**;
- paper gain (unrealised) and realised gain (FIFO, as today), in ivory with ▲/▼, never teal: teal
  means spendable money only;
- dividends and distributions;
- history.

**Never fabricated.** "No price yet" and "not valued yet" are shown as such.

**Decision D8.** Should net worth use the latest recorded valuation, labelled "includes estimates",
instead of cost?
- Today the engine reports investments **at cost**.
- The recommendation is valuation when one exists, else cost.
- The change touches reporting, not posting.

---

## 14. Iraq Stock Exchange: Market and My stocks

![ISX](mockups/png/10-isx.png)

**Market.**
- A bundled company directory: ticker, Arabic and English name, sector and platform, stamped "as of
  Dec 2026, source ISX".
- Your own price per company, with its date; "no price yet" when there is none.
- Two actions: **Import a daily bulletin** (a file the user downloaded) and **Open the ISX site**.
- No live prices are fetched, because the app has no internet permission.

**My stocks.**
- Holdings with quantity, average cost and your latest price, plus value and paper gain
  (+60,000 for BBOB).
- Prices always carry their unit ("0.30 د.ع للسهم", "IQD 10 a share"). Decimals are trimmed, so
  "10.000" can never be read as ten thousand.
- Dividends this year.
- Actions: Buy, Sell, Dividend, Bonus issue.
- Share prices keep three decimals, because a share can trade below one dinar. Values round to whole
  dinars, and fees enter cost.
- Selecting a listed company when recording a purchase links the holding to it.

Data realities are in §25.

---

## 15. Activity

![Activity](mockups/png/11-activity.png)

- Search by amount, note or category.
- Filters:
  - type: all, spending, income, transfers, work;
  - account;
  - currency;
  - month or a custom date range.
- Month summary: spent / received.
- **The Now line in history.**
  - The next expected items (a recurring instalment, wages "not certain") sit **above** a gold
    "Now · 8,785,200" divider, in dotted blue.
  - Recorded history continues below the divider.
  - The same real-versus-expected rule holds as on Home.
- Date groups with plain rows:
  - Transfers between your own accounts are neutral and never counted as spending.
  - Work hours are blue: yours, not received.
  - Received money is teal.
- A tap opens the transaction sheet: edit, delete with one confirmation, then Undo.
- The journal appears only with precise terms on.

---

## 16. Statement library

![Library](mockups/png/12-library.png)

**Features.**
- Four categories: money and investing; discipline; charity and giving; contentment, trust in God
  and provision.
- Search, favourites, and a daily featured statement, also shown on Home.

**Every text carries a label:**
- Qur'an verse;
- narration, quoted;
- narration, paraphrased;
- editorial statement.

It also carries an exact source and a verification level.

**Sourcing rules** (full method in `research/library_research.md`):
- **Qur'an**
  - Arabic from Tanzil (CC BY), verbatim.
  - English from one licensed translation: Qarai is recommended, one edition fixed.
- **Nahj al-Balagha**
  - Cited by Subhi al-Salih numbering, with the other editions' numbers stored.
- **al-Kafi**
  - Cited by volume, book, chapter, page and hadith number, with the edition named.
- **No attribution without a source.**
  - Known misattributions are excluded, for example «لو كان الفقر رجلاً لقتلته».
- **Two independent checks against a primary text,** plus a scholar sign-off for every religious
  item.

**Status today.** A verified **sample of 40** entries exists:
- Its Qur'an verses were cross-checked between two independent texts.
- The narrations were located by exact-phrase search only, verification level L1. The pages could
  not be opened from this environment.

The full 1,000 is a content project; see §27.

---

## 17. Settings and optional security

![Settings](mockups/png/13-settings.png)

**Settings.**
- Language: radio buttons.
- Display currency for totals: radio buttons.
- Precise accounting terms: off by default.

**Security and privacy read-out:**
- data encrypted on this phone (always);
- no internet access (always);
- last backup.

**App lock:** optional and **off by default**. It is a 6-digit PIN with optional fingerprint;
encryption is the same either way.

**Block screenshots: off by default (decision D6).**
- Today the app always sets `FLAG_SECURE` and blocks the recents preview, as the spec required.
- The proposal removes it by default and keeps it as an option for people who want it.
- Hide amounts at launch is also optional.

**Backup and restore are unchanged:**
- an encrypted file;
- a six-word passphrase;
- staged restore with Undo.

---

## 18. Back navigation behaviour specification

**One rule.** Back closes the **innermost** thing that is open. It never skips a layer, and it never
jumps to Home while an intermediate step exists.

**Order of precedence**, each consuming the gesture:
1. The keyboard: it closes the keyboard (system behaviour, preserved).
2. A transient picker or menu (account picker, date picker, category "Others", dropdown).
3. A dialog (confirm delete, rate edit).
4. A bottom sheet (transaction details, Tools, new account).
5. A form with unsaved input: one confirmation, "Discard this entry?", with **Keep editing**
   focused.
6. A form or detail screen: back to the screen that opened it.
7. A non-Home tab root: back to Home.
8. Home: the app closes. The system's predictive back preview shows this.

**Per interaction:**

| Where | Back does |
|---|---|
| Quick Add, keypad, amount typed | closes the picker if open; else asks to discard if anything is typed; else closes Quick Add |
| Quick Add → "Others" categories | returns to Quick Add with the amount kept |
| Account page → Spend | returns to the account page, not Home |
| Activity → transaction sheet → Edit | Edit → sheet → Activity (three steps) |
| Wage receipt with amount typed | discard confirmation, then Work |
| Forecast → What if | What if → Forecast; unsaved scenario asks to save once |
| Settings → Backup → passphrase dialog | dialog → Backup → Settings → previous tab |
| Tools sheet | closes the sheet only |
| Tab switch history | tabs keep their own stacks; back on a tab root returns to Home |

**Implementation contract.**
- Each layer registers a `BackHandler` that is enabled only while that layer is open.
- Layer order follows composition order.
- One instrumented test per row above drives the **system back** (key event) and the predictive
  gesture.
- The present code uses tab navigation with `popUpTo(start)` and overlay handlers. The structural
  risks are listed in §24 (D2). The exact jump the owner saw must be reproduced on a device as the
  first task of implementation.

---

## 19. Motion and interaction guidelines

**Purpose.** Motion shows **what changed and where money went**. Nothing animates while idle.

| Event | Motion | Duration |
|---|---|---|
| Money arrives | the Now bead pulses once; the pool level rises | 600 ms / 400 ms spring |
| Spend saved | the pool level falls; the amount crossfades | 400 ms |
| Transfer | a thin stream from pool to pool (≤ 24 particles) | 600 ms |
| Conversion | the in-flight label "1,750.00 $ → 2,275,000 د.ع" | 700 ms |
| Nav switch | the bead slides along the arc | 240 ms |
| Sheet open/close | rise/fall with scrim | 280 ms / 220 ms |
| Quick Add open | slides from the hub | 220 ms |
| Arc fold on scroll | ports fold into the hub | 180 ms |
| Scenario change | the dashed ghost line morphs | 300 ms |

**Rules.**
- Numbers crossfade and never count up.
- **Reduced motion** (system setting): everything becomes a 120 ms crossfade, with no particles and
  no pulse.
- Haptics: a light tick on nav detents and on Save, a stronger one on delete.

---

## 20. Arabic RTL and English LTR

**Mockups in both languages:**
- Home: `01-home` (Arabic, English, Arabic scrolled).
- Quick Add: `02-quick-add` (Arabic; English with USD).
- Wage receipt: `05-wage-fx` (Arabic; English, partial).
- Forecast: `07-forecast`.
- Activity: `11-activity`.
- Splash: `00-splash`.
- Also in English: Accounts (`03`), Work (`04`), Planning (`06`), What if (`08`), Investing (`09`),
  ISX My stocks (`10`), Library (`12`), Settings (`13`).

**Rules.**
- **Time follows reading direction.** In Arabic the past is on the right and the future on the left,
  on every chart. English mirrors this, with a "Today" label and an arrow toward the future.
  - This differs from the current app, which draws time left-to-right in both languages (decision
    D2). Test it with 5 Iraqi users in week 1 and flip the whole app if it fails.
- **Amounts.**
  - The number is a left-to-right isolate; the sign lives inside the isolate.
  - Arabic puts the currency after the number ("2,275,000 د.ع", "420.00 $"); English puts it before
    ("IQD 2,275,000").
  - A non-breaking space keeps code and number together.
  - User-entered names sit in first-strong isolates (FSI).
- **Mirroring.**
  - Mirror: navigation order, chevrons, back, sliders, progress, timelines.
  - Do not mirror: the logo, the clock-like rings, digits, or the "+" glyph.
- **Copy.**
  - Arabic copy is written in Arabic, not translated: سجّل, لك ولم تستلمه, السيولة النقدية, العملة
    الأساسية.
  - English is written separately with the same meaning.

---

## 21. Accessibility

**Contrast.**
- All text meets WCAG AA (§3): tertiary #8A92A0 is 6.4:1 on the background.
- Text on gold buttons is 9.4:1.

**Colour is never alone.**
- Dotted = expected, solid = recorded, hatch = owed.
- Alerts carry △ or ● plus a sentence.

**TalkBack.**
- The river has a text summary ("Liquidity 8,785,200 dinars; 30-day low 5.6 million on 4 Feb…")
  and a "Show as list" action.
- Each pool is one node with name, amount, currency and its actions.
- The navigation is a tab group.
- The hub's long-press actions are custom actions.

**Font scale.**
- Layouts reflow up to 2.0×.
- The navigation switches to the standard bar at ≥ 1.3×.
- Amounts never truncate; long values narrow the Saira width axis, then wrap.

**Targets and motion.**
- Touch targets are ≥ 48 dp.
- Reduced motion is honoured (§19).
- Haptics are never the only signal.

**Locale.** Western digits by default, ٠–٩ by choice. Numbers are read as numbers by TalkBack
(digits are not spelled out).

---

## 22. Proposed user journeys

| # | Journey | Steps (target) |
|---|---|---|
| J1 | "I spent 25,000 on groceries from cash" | hub → digits → (Food preselected) → Save: **3 taps + digits** |
| J2 | Wages: 70 h at $25 logged across the month; paid 2,275,000 IQD | Work → I received wages → In IQD → amount → Save; sees **still owed 0.00 $**, FX difference −17,500 |
| J3 | Safety boots 50,000 paid for work | hub (long-press) → Spend → category Safety (work) → "Reimbursable by Al-Waha" toggle → Save; appears under *Waiting to be reimbursed* |
| J4 | Monthly check | Home alert → Forecast → warning names the phone → Planning → move the phone date → warning disappears |
| J5 | Buy BBOB shares and record a dividend | Investing → ISX → My stocks → Buy → choose BBOB from the directory → qty, price, fee → Save; later Dividend → amount → Save |
| J6 | New wallet | Home "+" pool → name, type, currency, amount → Add; a new pool appears |
| J7 | Fix a mistake | Activity → row → Edit (Quick Add prefilled) → Save; or Delete → confirm → Undo within 6 s |
| J8 | First run | language → main currency → **Start** (no PIN); lock optional later |
| J9 | New phone | install → Restore → choose file → six words → book identical |

---

## 23. Additional simplification recommendations

1. **Merge Exchange into Transfer.** A different currency on the two sides shows a rate line. One
   concept less.
2. **Drop "Opening balance" as a transaction type.** The new account's "How much is in it now?"
   posts it.
3. **People, not debt types.** A person shows "owes you" or "you owe" with one action (Paid,
   Collected). Borrow, lend, repay and collect become one screen.
4. **Advances inside Work.** "Paid before the work" is a toggle on the wage receipt, not a separate
   area.
5. **Reimbursable as a toggle on Spend.** Any expense can be marked "my employer will refund this".
6. **Category editing inline.** Long-press a category tile to rename or hide it; no separate
   management screen for daily use.
7. **Recurring from any transaction.** "Repeat monthly" on the transaction sheet feeds Forecast and
   Planning at once.
8. **One search everywhere.** The search field accepts amounts ("25000"), people and categories.
9. **Remove extrapolated paces.** Only recorded totals and explicit forecasts, never "at this pace"
   inside other screens.
10. **Defaults over questions.** Date = today, account = last used for the type, currency = the
    account's, category = most recent for the account. The form asks only what it cannot infer.

---

## 24. Technical feasibility, risks and defects found

**Architecture to preserve.**
- The pure-JVM `core` modules (`:money`, `:ledger`, `:backup`), with:
  - the 81 golden vectors;
  - exact minor units and HALF_EVEN rounding applied once;
  - the double-entry engine, FIFO lots, FX pools;
  - immutable posted entries (SQL triggers);
  - SQLCipher with a Keystore-wrapped key, Argon2id PIN wrap, and the `.mfbk` backup format.
- **The redesign is a new presentation layer plus targeted engine additions. It is not a rewrite.**

**Feasibility in Jetpack Compose (minSdk 36).**
- River and pools: one `Canvas` each with `drawWithCache`; paths are recomputed only when data
  changes; animation reads `Animatable` values in the draw phase, with no recomposition per frame.
- AGSL `RuntimeShader` (available on every supported device) only for the brief water shimmer when
  money moves, clipped and paused when idle.
- The arc navigation is a custom polar `Layout` with semantics nodes.
- Budget: ≤ 4 ms per frame on a mid-range phone, verified with Macrobenchmark frame timing.

**Engine additions:**
- a cross-currency wage settlement (D1);
- recurring rules and expected income (Forecast);
- reimbursement claims;
- valuation entries and ownership-percentage assets;
- an ISX company directory (bundled JSON);
- encrypted attachments;
- a display currency.

Every one ships with unit tests and golden cases. Room migrations get migration tests from the
current schema with real data, and the backup format moves to `.mfbk` v2, which can still restore
v1.

**Defects and issues identified (no code changed):**

| ID | Severity | Finding | Root cause / evidence |
|---|---|---|---|
| **D1** | Critical | A USD wage paid in IQD is treated as "nothing owed" and flagged as an overpayment. Choosing "bonus" counts the income twice. | `LedgerService` posts the WorkForm accrual to the employer receivable **in the wage currency** (USD). The WagePaymentForm looks up the receivable **in the deposit account's currency**: `cpCcy = ccy(depositAccountId)`, so for IQD it finds a new IQD receivable with balance 0. `Workflows.wageSettlement` is single-currency and takes `open = 0`, so the whole receipt is "over" (`OVERPAYMENT_UNCLASSIFIED`). The UI (`Forms.kt` WAGE_PAYMENT) mirrors this and shows "Earned, unpaid: IQD 0". |
| D1b | High | Advances follow the same pattern (the advance liability is keyed by the deposit currency). | `AdvanceForm` / `AdvanceRepayForm` in `LedgerService` |
| D2 | High | Back can jump further than expected. | Tabs use `popUpTo(start)`; the overlay (Quick Add) and sheets rely on handler registration order; there is no dirty-form guard and no tested back contract. Exact repro needed on device. |
| D3 | Medium | Screenshots are always blocked. | `FLAG_SECURE` and `setRecentsScreenshotEnabled(false)` in `MainActivity`, asserted by `SecurityDeviceTest.windowIsSecure` |
| D4 | Medium | Form amount fields have no thousands separators while typing. | `AmountField` is a plain `OutlinedTextField` (Quick Add's keypad does group). |
| D5 | Medium | Currency choices are dialogs; there is no display/reporting currency. | `Picker` dialogs in Forms/Accounts/Plans; the book currency is fixed (correctly), with no separate display currency |
| D6 | Medium | Personal branding appears in the UI and file names. | `app_name`, `Brand()`, the backup file name and three strings |
| D7 | High | Upgrades require an uninstall (risk of data loss). | `MAHDI_SIGNING_SEED` unset → a different signing key per build |
| D8 | Design | Net worth values investments at cost, ignoring prices you entered. | Reporting choice in the engine (decision D8) |
| D9 | Design | Forecast has no recurring rules or expected income, and cannot see undated wage claims. | Only debts, advances, planned work and goals are dated |

**Main risks and mitigations:**
- **The river is misread.** Mitigation: a permanent legend, the exact figures beside it, a "show as
  list" view, and a test with 5 users in week 1.
- **Arabic time direction.** Mitigation: the same test, with one global switch if it fails.
- **Migration bugs on real data.** Mitigation: migration tests from a copy of a seeded book, a
  backup made before every migration, and a staged rollout.
- **Library content accuracy.** Mitigation: two checks plus a scholar sign-off before release; ship
  with fewer items rather than unverified ones.
- **ISX data terms.** Mitigation: no redistribution; the user imports the files themselves.

---

## 25. Iraq Stock Exchange data sources

Full report, with cited URLs: `research/isx_research.md`.

**Caveat.** The research could read the sources only through search-engine extracts; the ISX and
regulator (ISC) sites could not be opened from this environment. Every figure must be re-checked on
the live sites.

**What ISX publishes:**
- a numbered PDF bulletin for each session: company, code, closing price, change, volume, value,
  suspensions;
- daily and monthly reports;
- a companies guide;
- the ISX60 and ISX15 indices.

Trading runs Sunday–Thursday, prices are in IQD and often below 1 dinar, and the system is Nasdaq
X-stream.

**Number of companies.** About 103–104 on the main market plus 27 on OTC; the regulator reported 118
"actively listed" in 2025. Counts differ by source.

**Licensing.**
- The ISX disclaimer allows copying for personal or internal use only, without accuracy guarantees.
- **No official public API was found.**
- Third parties (Mubasher/DirectFN, Investing.com, Twelve Data, IQWealth) either forbid reuse or sell
  quote-based licences.

**Corporate actions.** Dividends and bonus or rights issues come out as unstructured
Arabic/English news and PDFs, so they cannot be captured reliably by machine.

**What can realistically be delivered:**

| Version | Delivers | Why |
|---|---|---|
| **v1 (recommended)** | Bundled company directory dated "as of"; your own prices, dividends and bonus issues, each with date and source; links to the official bulletin. "No price yet" instead of placeholders; a "stale" badge after N trading days. | No terms issue, works offline, never fabricates |
| v2 | **Import the official daily bulletin file** the user downloaded, parsed on the phone, with checks: date matches, tickers known, change within the limit band. Values are labelled "Source: ISX bulletin No. X, date". | Plausibly personal use; fragile when the format changes |
| v3 (only with written permission) | A licensed vendor feed | Needs a contract, a server, and an internet permission, which changes the privacy promise |

---

## 26. Testing and acceptance criteria

**Financial correctness (JVM, `core`):**
- The wage scenario as golden cases:
  - full and partial receipt in IQD;
  - receipt in USD;
  - overpayment with explicit treatment;
  - a different receipt rate (FX gain and loss);
  - after an advance;
  - multiple employers and currencies.

  Each asserts balanced entries, the open claim in USD, book values, and no double counting in
  income reports.
- Reimbursement claims: open/partial/closed; never in liquidity or income.
- Forecast engine:
  - deterministic scenarios on a fixed book;
  - warnings (first day below the floor);
  - each what-if chip;
  - multi-currency conversion.
- Valuations, ownership %, bonus issues (share count and cost basis), dividends.
- All existing tests stay green: the 81 golden vectors, 20,000 random cases, and the current 134
  JVM and 29 device tests.

**Interface (device and instrumented):**
- Back contract: one test per row of §18, with key event and predictive gesture.
- Number entry:
  - typing 1000 shows 1,000;
  - the cursor position is kept when editing in the middle;
  - IQD has no decimals; USD has 2;
  - the stored value is identical.
- Quick Add J1 in ≤ 3 taps plus digits; edit/delete/undo; new account appears on Home.
- Arabic and English screenshot tour of every screen in this proposal, reviewed by an independent
  first-time user and by a design critic.
- Accessibility:
  - TalkBack traversal of Home, the nav and Quick Add;
  - font scale 1.3 and 2.0;
  - contrast checks;
  - reduced motion.
- Performance: Macrobenchmark frame timing on Home and Forecast; jank < 1%.
- Data:
  - migration from the current schema with a seeded book;
  - backup v1 → v2 restore;
  - cross-device restore (as today, TBK-18);
  - **TBK-19 on the owner's phone.**

**Acceptance criteria for the redesign:**

| # | Criterion |
|---|---|
| 1 | A first-time user names available liquidity, what is excluded and the next risk within 5 seconds on Home. |
| 2 | Daily spend in ≤ 3 taps plus digits, with Undo. |
| 3 | The wage scenario shows entitlement, received, rate, covered, remaining and FX difference, with no false overpayment and no double count. |
| 4 | Every amount everywhere has separators and its currency. |
| 5 | Back never skips a layer (§18). |
| 6 | Screenshots are allowed by default; the lock is optional and off; encryption is unchanged. |
| 7 | Forecast states its sources, assumptions and confidence, and no speculative value is shown as certain. |
| 8 | No fabricated market data; every price and valuation has a date and source. |
| 9 | The library shows only labelled, sourced items that passed review. |
| 10 | Existing data survives the upgrade (stable signing key), and backups restore. |

---

## 27. Implementation phases and estimates

**Assumptions:**
- Approval by Tue 15 Dec 2026 evening.
- Work runs Sun–Thu, about 8 focused hours a day, from **Wed 16 Dec 2026**.
- Every milestone ends with a green CI (build, device tests, screenshot tour) and a reviewed APK.
- Owner review takes ≤ 1 day per release.

Iraqi public holidays (25 Dec, 1 Jan, 6 Jan) can push dates by one day each. Estimates include CI
cycles and two review loops, and are not best cases.

| Milestone | Scope | Depends on | Tests | Est. hours | Calendar | Target (Asia/Baghdad) |
|---|---|---|---|---|---|---|
| **M0 Foundations** | brand strings and assets; remove the screenshot block (+ option); back-navigation contract; grouped amount input; currency radio; display currency | **stable signing key (owner)** | back-contract tests, input-formatting tests | 16 | 2 days | Thu 17 Dec, 18:00 |
| **M1 Wage FX fix** | engine cross-currency settlement + golden cases; advances review; new wage receipt UI | M0 | §26 wage suite | 16 | 2 days | Mon 21 Dec, 18:00 |
| **M2 Design system v2 + navigation** | tokens; arc nav + fallback; Tools sheet; Now line, river and pool components; motion primitives | M0 | nav semantics, reduced motion, screenshots | 18 | 2–3 days | Thu 24 Dec, 18:00 |
| **M3 Home** | river (history + forecast v1), pools, tiers, alerts, account focus | M2 | screenshots, TalkBack, perf | 18 | 2–3 days | Tue 29 Dec, 18:00 |
| **M4 Accounts + Quick Add v2** | new account flow, account page, Quick Add with radio currency, encrypted attachments | M2 | J1/J6/J7 flows, migration | 20 | 3 days | Sun 3 Jan 2027, 18:00 |
| **Release R1** | M0–M4 APK + tour | | full CI | | | **Mon 4 Jan 2027** |
| **M5 Work + reimbursements** | claims schema + posting, Work tabs | M1 | claims suite, J3 | 16 | 2 days | Wed 6 Jan, 18:00 |
| **M6 Forecast v2** | recurring rules, expected income, scenarios, warnings, simulator, confidence | M3 | forecast suite, J4 | 30 | 4 days | Tue 12 Jan, 18:00 |
| **M7 Planning v2 + Activity v2** | planned purchases, debt plans, savings; filters by account, currency, date | M6 | J4/J7 | 20 | 2–3 days | Sun 17 Jan, 18:00 |
| **Release R2** | M5–M7 | | full CI | | | **Mon 18 Jan 2027** |
| **M8 Investments v2 + ISX v1** | all classes, valuations, ownership %, dividends, bonus issues, ISX directory, My stocks | M2 | valuation suite, J5 | 26 | 3–4 days | Sun 24 Jan, 18:00 |
| **M9 Library UI + reports/exports + settings** | library screens and daily statement; branded PDF/CSV reports; settings and security | M2 | library labels, export checks | 20 | 3 days | Wed 27 Jan, 18:00 |
| **M10 QA and polish** | accessibility pass, performance, full tour, two independent reviews and fixes | all | §26 | 20 | 2–3 days | Mon 1 Feb, 18:00 |
| **Release R3** | complete redesign | | full CI + TBK-19 | | | **Tue 2 Feb 2027** |
| Content: 1,000 statements | draft and locate (L1), then two checks (L2/L3), scholar review | network access to primary texts (owner), a named scholar reviewer | per-item verification record | ~40 h of preparation + reviewer time | 3–5 weeks, reviewer-bound | first verified 250 with R3; 1,000 by about Tue 9 Mar 2027 |
| ISX v2 (optional) | bulletin file import and parser | sample bulletins from the live site | parser tests on real files | 12 | 2 days | after R3, on request |

**Total engineering:** about 240 hours, three releases, about seven calendar weeks.

**Blockers and owner inputs:**
- a stable signing key;
- answers to the decisions in `README.md`;
- the S25 tests (TBK-19, KDF benchmark);
- for the library: allowing network access to primary-text sites in this environment, plus a named
  scholar reviewer;
- for ISX v2: written terms or confirmation from ISX if more than personal-use import is wanted.

---

## Appendix A: independent design reviews and what changed

Both reviews were made by independent agents on the rendered mockups (`mockups/png/`), not on
descriptions. Full reports: `research/review_first_time_user.md` and
`research/review_creative_director.md`.

| Review | Verdict on the first draft | Findings |
|---|---|---|
| First-time user, no accounting knowledge (Arabic first, also English) | Activity was the clearest screen. Home was understandable but could mislead: the large number read as fully spendable despite 4,175,000 of bills due within 30 days. | 24 (1 blocker, 16 major, 7 minor) |
| Critical creative director | "Partly distinctive". The signature carried Home, Forecast and What-if; other screens fell back to stock lists and forms. | 10 ranked changes |

**Changed after the reviews** (round 2 of the mockups):
- **Blocker:** the USD keypad now has a decimal key.
- **Figures that did not reconcile:**
  - Unpaid wages now include December's hours.
  - "Owed to you" is broken down.
  - The ISX gain is the same on Investing and ISX (+50,000).
  - The what-if case now matches the conservative assumption (20 days late).
- **Honest charts:**
  - Values below zero are drawn below the zero line, hatched coral.
  - The first breach of the floor is marked △ with its date.
  - The floor value sits on a plate, and both edges of the band are drawn.
  - The Home river reaches the alert's date, with exact readings at both ends.
  - "Today" sits under the Now bead.
- **Signature extended:**
  - A real gold Now line runs from the bead to the Quick Add hub.
  - Activity shows expected items above a gold Now divider.
  - Investing marks stale valuations and excludes unvalued holdings explicitly.
- **Colour roles enforced:**
  - Selected states are ivory.
  - Gold is no longer used for tags or tab underlines.
  - Paper gains are ivory with ▲/▼ instead of teal.
- **Navigation:**
  - Labels sit radially outside their own icons, so none can be read as a neighbour's label.
  - Tools is a labelled button in the top bar, not only a gesture.
- **Brand:**
  - The mark was redrawn as a basin, with no ring.
  - The wordmark carries the gold Now hairline.
  - The splash uses the system SplashScreen API, with no second splash.
- **Words:**
  - "Paper gain" replaces "unrealised".
  - "Owed to you" replaces "entitlement".
  - "Items" replaces "flows".
  - "Safety floor" is explained.
  - Share prices carry their unit and trimmed decimals.
  - The FX difference is explained in one sentence.
- **Rendering defects fixed:** the oversized icon on the account page, the missing-glyph box in the
  daily verse, the English text collisions, and the Arabic comma in English.
- **English coverage:** 8 more screens have an English version.

**Recommended but left for implementation** (they need real components or motion, not static
mockups):
- the scrub cursor on the river, with haptics;
- the saved amount travelling along the Now line into the bead;
- a Naskh Qur'an font for verses (Readex lacks Qur'anic marks; Amiri Quran is OFL);
- Activity as a full vertical river with end-of-day balances;
- goal "pools" in Planning;
- Roborazzi screenshot tests of every screen at font scales 1.0, 1.3 and 2.0.
