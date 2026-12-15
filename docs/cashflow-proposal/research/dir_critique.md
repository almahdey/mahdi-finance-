# CASH FLOW: critique of the three directions and what to build

**Verdict:** build **CURRENT**, narrowed: a river of liquidity only, anchored on a zero baseline and still when idle. Graft in Orbit's navigation geometry and its "how soon is it cash" tiers, and Observatory's Forecast table and restraint.

Checked: the sample sums add up in all three documents. `minSdk = 36` (app/build.gradle.kts), so the API 26–32 fallbacks in Orbit and Observatory are wasted work. Contrast ratios are my own WCAG measurements.

## 1. Scores (1–5)

Weights: Home understood in 5 seconds 20 · financial truth 20 · speed and one-hand use 15 · distinctiveness 12 · Compose, performance and accessibility 10 · RTL 8 · scale 8 · Forecast 7.

| Criterion (weight) | ORBIT | OBSERVATORY | CURRENT |
|---|---|---|---|
| 5 s (20) | **3.** Clear readout, but the star means net worth while the headline is liquidity. Hollow bodies "could read as empty". | **2.** Net-worth headline on a 0–60M gauge. An 18,000 IQD spend moves the needle 0.08°. | **4.** "The only big number", a plain-language gate line, pools with printed amounts. The river needs its legend. |
| Truth (20) | **4.** "لا يشمل 1,750 $" line, equation readout, "يشمل تقديرات". The forecast's "3,914,900" is false precision. | **4.** One shared scale. But "owed to you in hollow teal" breaks its own "teal = spendable now only". | **4.** Braided transfers, gate, "Mark wages received" plus FX difference (the UI for the D1 fix). But "+$1,750 (3 Dec)" in the river beside a gated $1,750 reads as double counting. |
| Speed (15) | **3.** Tight dial (R88, 52dp targets), but unlabelled nodes and bodies mid-screen. | **2.** Claims "≈35% larger than a bar". I measure 54,600 dp², 1.9× an 80dp bar. Edge targets are ≈320dp from the opposite thumb. | **4.** Pools at thumb height; drag one pool onto another to transfer. But an 11sp label (below its own 12sp floor) and re-expansion "after 800 ms idle". |
| Distinctive (12) | **3.** The obvious reading of "universe"; the eclipse says nothing about flow. | **2.** A needle gauge is the stock BI widget. | **5.** The name made literal. |
| Compose/a11y (10) | **3.** A semantics node per body; costs: particles, collision pass, shader. | **4.** Cheapest to draw, but the dial is "one summary node". | **3.** Real composables for the ports, but ≤64 particles plus a band shader is the heaviest idle load. |
| RTL (8) | **4.** Explicit mirror / never-mirror lists; but it hedges with an LTR time setting. | **3.** A counter-clockwise gauge reads as falling. | **4.** One start→now→end grammar everywhere; but LRI around "amount + د.ع" puts the currency on the wrong side. |
| Scale (8) | **2.** "At most 6 bodies per ring", then "+N" blobs. | **2.** The wallet is 1.7° of arc. | **3.** Pools scroll; per-account strands blur past 4 teal steps. |
| Forecast (7) | **4.** Timing whiskers ("usually 7–20 days late"), source tags. | **5.** Home horizon opens into Forecast; readings table; confidence as a count. | **4.** Conservative-band warnings, currencies kept apart; symmetric bands are hard to read. |
| **Weighted** | **3.27** | **2.89** | **3.94** |

## 2. Strongest idea / fatal flaw

- **ORBIT.**
  - *Strongest:* distance from the star is time to cash (متاح الآن / قريباً / طويل الأجل: now / soon / long-term). Unpaid wages sit apart from cash by construction.
  - *Fatal:* the system "stays still" and has no time axis. In an app called CASH FLOW, Home says nothing about flow, Forecast is a separate chart bolted on, and the 6-per-ring cap breaks at 25 accounts.
- **OBSERVATORY.**
  - *Strongest:* the Forecast readings table (3 scenarios × value at end, lowest point, runway), with confidence stated as a count ("4 من 9 تدفقات غير مؤكدة", 4 of 9 flows uncertain).
  - *Fatal:* Home is inert. Spending moves the needle 0.08°, but re-valuing land ("your estimate", 30M of 54M assets) swings it most.
- **CURRENT.**
  - *Strongest:* "light means certainty". Real money is lit, expected money is mist, and a gold Now line divides them; unpaid wages wait behind a gate.
  - *Flaw, not fatal:* metaphor creep: a still lake, a rose core in the Net lens, strands per account, symmetric width. That width is the same imprecise encoding Current cites Cleveland & McGill against when it rejects bubbles.

## 3. Build CURRENT, with these changes

**Changes to CURRENT itself**
1. **The river is liquidity only.** Drop the Investments/Debts/Net lenses from Home. In their place, one strip on Orbit's tiers: متاح الآن · لك ولم يُستلم · طويل الأجل − عليك = الصافي (available now · owed to you · long-term − you owe = net). Exact figures, plus the "يشمل تقديرات" (includes estimates) flag.
2. **Zero baseline.** The riverbed is zero and the water level is the balance. In Forecast, a shortfall drops below the axis, hatched, instead of "pinching to a hairline".
3. **One band, no per-account strands.** Add an optional "حسب العملة" (by currency) view with native-unit rivers.
4. **Pools stay in the user's order,** never "largest first".
5. **"Still until money moves"** (Orbit). Cut the particles and the 8 s surface noise.
6. **Gate copy.** "Not counted yet" is wrong, because it counts in net worth. Use "لك ولم تستلمه، خارج السيولة" (yours but not received; outside liquidity).
7. **Label the past +$1,750** as last month's wage.

**Graft from ORBIT**
- The three-line readout: total / composition with rate and its source / "لا يشمل…" (excludes).
- Forecast timing whiskers.
- Source tags: أدخلته أنت / من سجلك / افتراض (you entered / from your history / assumption).
- Log hours as a Quick Add type.
- A semantics node per element, plus a "show as list" action.
- The in-flight conversion label ("$1,750 → 2,467,500 د.ع").

**Graft from OBSERVATORY**
- The readings table, with confidence as a count.
- Warnings that name a cause and a fix ("أجّل شراء الهاتف أسبوعين": delay the phone purchase two weeks).
- Stackable scenario chips.
- A ○ د.ع ○ $ display-currency toggle (D5).
- No figures on curves.
- At most two full-saturation accents per view.
- 10% auto-range hysteresis.

**Reject**
- The eclipse (people misread area, and it ignores spending).
- Bodies sized by value.
- The gauge.
- The bezel.
- Rotary "turn the bezel/valve" drags: they duplicate taps and clash with the hub's long-press-slide.
- Orbit's outer orbit of 6 tools: "النسخ الاحتياطي" is about 85dp at 12sp on a 78dp chord.
- Re-expanding on an idle timer.
- The "still lake": Investments stays a precise list.

## 4. Rulings

**(a) Wealth bubble: ADAPT.** Keep the circles and drop size-as-value. Land against the wallet is 78:1, which leaves a 9dp wallet. Orbit's own clamp to 20–48dp admits "size shows rank, not quantity", so at that point size carries nothing.
- **Central bubble → the Now bead.** A fixed 72dp glass disc where the river crosses the Now line.
  - It means available liquidity only. "Wealth" would invite the question of whether debts and unpaid wages are in it.
  - Its figure sits above it, on the plate.
  - It pulses once when money arrives, and is still otherwise.
- **Account bubbles → equal 64dp circular pools.**
  - The fill *level* is the balance ÷ the largest liquid balance in view.
  - The exact amount and currency are printed beneath.
  - They keep the user's order. Past 6 pools comes "كل الحسابات (25)" (all accounts).
- Investments and debts never become bubbles.

**(b) Navigation: circular.** Orbit's geometry, Current's order, Observatory's labels.
- **Hub:** Quick Add, 60dp gold disc with a 64dp target. It sits at (W/2, H − navInset − 44dp): (180, 712) on a 360×780 screen.
- **Destinations:** 5 on R = 88dp at 0°, ±39°, ±78° from vertical, centred at (180, 624), (180±55, 644), (180±86, 694).
  - 58.8dp between centres; 52dp targets.
  - Permanent 12sp labels: الرئيسية، النشاط، التوقعات، التخطيط، الاستثمار.
- **Order, start→end:** Investments, Activity, **Home** (apex), Forecast, Planning. Past sits on the past side, as in (c). The ends are ≤270dp from either thumb.
- **Active state:** filled icon, SemiBold label, and a 6dp gold bead that slides 240ms along a 1dp track.
- **Hub tap:** keypad focused, Spend preselected, ○ د.ع ○ $, last account, today's date.
- **Hub long-press (400ms):** Add money / Spend / Transfer / Log hours. These are TalkBack custom actions too.
- **Tools:** swipe up on the hub, or ⋯ in the top bar, opens the Tools sheet.
- **Collapse:** fold into the hub after 24dp of scroll down; restore on scroll up or at the top. Never under TalkBack; hidden while the keyboard is up. 176dp of content padding.
- **Fallback (required, automatic):** the M3 NavigationBar with a docked gold Quick Add, same order, `Role.Tab` semantics.
  - Switches on at fontScale ≥1.3, in landscape, and at widths ≥600dp (as a rail).
  - Also available as a setting.

**(c) Time direction: one rule, time follows reading direction.**
- **The rule:** in Arabic the past is on the right and the future on the left; English mirrors this.
- **Where it applies:** every chart (Home, Forecast, history, ISX, goal fills). No user toggle (this rejects Orbit's hedge).
- **Why:** the back arrow, the pager chevrons and the nav order (Activity → Home → Forecast) already run start→end, and a chart running against them contradicts the screen. All three teams converged on this independently, and Current cites Tversky et al. (1991).
- **Mitigations:** an "اليوم" (today) line, dated ticks at both ends, and an arrowhead pointing to the future.
- **Test:** with 5 Iraqi users in week 1. If it fails, flip the whole app.
- **Digits:** default to 0–9, because Saira lacks ٠–٩.
  - Format with `ar-IQ-u-nu-latn`. I checked the JDK's CLDR data: plain `ar-IQ` outputs ١٬٧٥٠٬٠٠٠ with a U+061C minus.
  - Offer ٠–٩ at first run.
  - Isolate only the signed number (LRI…PDI); keep د.ع/$ outside.

**(d) Colour roles, decided by measurement.** Conflicts nobody resolved:
- gold vs amber: 1.05:1
- gold vs Orbit's replacement #FF9E5E: 1.06:1, and 1.00 under deuteranopia
- dusk rose vs negative: 1.08:1
- teal vs positive green: 1.06:1, which no document noticed

On #05070C, warm hues cannot hold three roles: any orange 1.5:1 from gold lands at ≤1.15:1 from coral under deuteranopia.

| Colour | Role |
|---|---|
| Gold #D9B670 | Now and your hand: the hub, the nav bead, the Now line, one primary button. Never data, and never investments, which would read as the metal. |
| Teal #38D7C9 | Spendable now. |
| Electric #5E9BFF | Not real yet: forecast mist, owed to you (dashed), scenarios, the cursor. Always with stipple or dash, because it is only 1.54:1 against teal. |
| Stone #A4AAB6 | Investments. Stale prices are stippled Ice #A9BBCF. |
| Slate hatch, #646C80 outline (3.84:1) | What you owe: a shadow, not an alarm. |
| Coral #FF6E7A | The only alert colour: △ means may happen, ● means is happening. Always with a sentence. |

Retire #41D49B, #F2B451, #FF9E5E, #D47F8C and #A85F73. Signed changes are ivory text with +/− and ▲/▼.

**(e) Signature: the gold Now line, where lit money turns to mist.** One hairline, the same on Home, Forecast and history, continuing into the Quick Add hub so "+" pours into Now. It is ownable because it draws the product's name as a rule about truth (real versus expected), and it survives screenshots and reduced motion.
