# Direction: CURRENT (التيار)

## 1. Concept

CASH FLOW takes its name literally. Your money is one river: its width is what you can spend, income joins as tributaries, spending leaves as distributaries, and it passes a thin gold "now" line into a misty forecast whose banks widen with uncertainty. Accounts are pools whose liquid level is their balance, and moving money between them is visibly pouring, never new water, so double counting cannot be drawn.

**The memorable element: light means certainty.** Real money is lit water. Everything past the gold Now weir is matte mist. Earned but unpaid wages wait behind a gate upstream.

The roots are local. Iraq is the land between two rivers, Minard's flow map is the precedent for band width as quantity, and Arabic speakers order time right to left (Tversky et al., 1991).

**Spatial grammar on every screen:** the start side (right in Arabic) is the past and money received, the centre is now and you, and the end side is the future.

## 2. Home

### Wireframe (Arabic RTL, 360×780 dp, English glosses)

```
x  0                                                360
   ┌────────────────────────────────────────────────┐ 0
   ├ status ────────────────────────────────────────┤ 24
   │ (⋯ tools) (alerts 1)               CASH FLOW   │ top bar 48
   ├────────────────────────────────────────────────┤ 72
   │  Net     Debts     Investments    LIQUIDITY    │ lens rail 40
   │                                   ‿‿gold‿‿     │
   ├────────────────────────────────────────────────┤ 112
   │              Available liquidity               │
   │              8,785,200 IQD                     │ reading 84
   │        8,235,000 IQD + $420.00                 │ centred on Now axis
   │        your rate 1,310 IQD per $, 14 Dec       │
   ├────────────────────────────────────────────────┤ 196
   │ ⚠22 Jan›  ⚑5 Jan wages?  ┃  +$1,750 (3 Dec)↘   │
   │ ··░░▒▒▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓┃█████▓████████████   │ river 208
   │ ░░▒▒▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓┃██████████████████   │ weir at x=180
   │ ··░░▒▒▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓┃████████▓█████████   │
   │ ⚑10 Jan school ⚑1 Jan ⚑19 Dec┃ ↙fuel −25,000    │
   │ 14 Jan            today            15 Nov      │
   ├────────────────────────────────────────────────┤ 404
   │ Owed to you, not counted yet: $1,750 + 295,000 IQD ›│ gate 28
   ├────────────────────────────────────────────────┤ 432
   │  ┌────┐  ┌────┐  ┌────┐  ┌────┐  ┌──           │
   │  │████│  │    │  │    │  │    │  │             │ pools 116
   │  │████│  │▄▄▄▄│  │▂▂▂▂│  │▁▁▁▁│  │             │
   │ 6,800,000 1,250,000 $420.00  185,000           │
   │ Salary acct Cash IQD Cash USD e-wallet         │
   ├────────────────────────────────────────────────┤ 548
   │ ⚠ May drop below your 1,000,000 IQD floor ~22 Jan ›│ next 48
   ├────────────────────────────────────────────────┤ 596
   │                ◌      ◉      ◌                 │ valve dome
   │          ◌           Home          ◌           │ 604–740
   │                     ( + )                      │
   └────────────────────────────────────────────────┘ 756 (+24 gesture)
```

- **Reading.** "السيولة المتاحة" (available liquidity), then **8,785,200 د.ع** in Saira Semi Condensed 34sp, then the native-currency split and the dated rate. It is the only big number, centred on the Now axis.
- **River.**
  - Past 30 days sit on the start side, the next 30 days on the end side, with the weir at x=180.
  - The band is symmetric; its width is consolidated liquidity (120 dp = the largest value in view).
  - Each account is a teal strand at one of four lightness steps, at least 2 dp wide, with 1 dp seams between strands.
  - Inflows curve in from the upper bank, outflows peel off the lower one, and only the three largest on each side get labels.
  - A transfer between your own accounts is a braid crossing inside the river, so the width doesn't change.
  - Upcoming events are pins in the mist: rent 450,000 IQD on 19 Dec, generator subscription (اشتراك المولدة) 75,000 IQD on 1 Jan, school fees 3,000,000 IQD on 10 Jan. A warning beyond the horizon is an amber marker on the end edge.
  - Long-press and drag to scrub: a staff gauge shows "12 كانون الأول: 7,940,000 د.ع".
  - A permanent legend reads "Width is your money. Bright is real, faint is expected."
- **Gate line.** Wages (70 h × $25 = $1,750), work expenses to reimburse (95,000 IQD) and 200,000 IQD Karim owes you. None of it counts as liquidity until received. "Mark wages received" records the IQD actually paid and shows the exchange-rate difference.
- **Pools rail.**
  - One vessel per account (68×80 dp), largest first from the start side.
  - Fill height is the balance divided by the largest pool in view: a bar chart in liquid form.
  - The amount is printed below the glass, never on the water.
- **Next line.** One item; an alert outranks an event. Tapping it opens what's coming up and all alerts. The bell holds the alert history.
- **Below the fold.** Recent activity (5 rows and "All activity"), the next 7 days, "You own 66,322,700 / You owe 7,593,000 / Net 58,729,700 IQD", and the daily statement.

**Readability.**
- Numbers never sit on liquid: they go on the background or an 80% plate, at 7:1 contrast or better.
- Figures are tabular, at least 14sp in lists and 12sp on the river.
- Every amount carries its currency inside an LTR isolate (U+2066…U+2069). IQD has no fractions; USD has cents.
- Figures crossfade (200 ms) and never count up.
- Forecasts round to three significant figures, prefixed "نحو" (about).

**Lenses** (السيولة liquidity, الاستثمارات investments, الديون debts, الصافي net):
- **Investments:** the channel becomes a still lake with no particles. Holdings: ISX shares 3,400,000 IQD (your price, 10 Dec), gold 50 g × 131,000 = 6,550,000 IQD, land 45,000,000 IQD (your valuation, June). A price older than 7 days turns stippled "ice" with its date shown. Prices are never invented.
- **Debts:** rose strands for the car loan (7,200,000 IQD) and the $300 owed to your brother.
- **Net:** a hatched rose core sits inside the asset river; the clear water around it is net worth. A loan widens the river and the core equally, and net worth visibly doesn't move.

**Single account.**
- Tap a pool: the other strands drain to 15% opacity, the reading switches to that account, and an action row appears: أضف مالاً (add money), اصرف (spend), حوّل (transfer), السجل (history), ⋯ (edit, currency).
- Tap the pool again, or the "All accounts ×" chip, to return.
- Drag one pool onto another to start a transfer.

**Two taps to add or spend.** Either:
- tap the hub, type, then Save (account, currency, category and date come preset), or
- focus a pool, tap "اصرف", type, then Save.

An Undo snackbar shows for 6 s above the dome.

**Wealth bubble: adapt, don't adopt.**
- Circle area is a weak encoding (Cleveland & McGill): a 185,000 IQD wallet beside 45,000,000 IQD of land becomes dust beside a moon, and "12,450,000 د.ع" won't fit inside small circles.
- A central "wealth" sphere invites the question of whether it includes debts and unpaid wages.
- Orbits say nothing about time, and the product is called *Cash Flow*.

So I keep what the owner loves: luminous, living liquid volumes. Value moves into height and width, and labels move outside the glass.

## 3. Navigation: the valve

**Geometry (dp).**
- **Hub (Quick Add):** ⌀56 gold disc centred at (180, 712), touch target ⌀64. It sits on the Now axis, and the weir line continues down to it at 8% opacity.
- **Ring:** radius 84, drawn as a hairline arc from −80° to +80°.
- **Ports:** at θ = −72°, −36°, 0°, +36°, +72° (negative = start side). Centres are (180, 628), (180±49, 644) and (180±80, 686). Touch targets are ⌀48, with 52 dp between neighbours.
- **Order:** Investments, Activity (past), **Home** (top), Forecast (future), Planning.
- **Footprint:** x 76–284, y 604–740, behind a radial #05070C scrim (96%→0% over 150 dp).

**States.**
- **Active:** a filled gold-bright icon and a 20 dp gold meniscus on the ring; it slides between ports in 280 ms.
- **Labels:** only the active label shows, at (180, 668) inside the ring, at 11sp. While the thumb is on the ring, all labels appear at r=118. "Always show labels" uses r=104.
- **Collapsed** (scrolling down): the ports fold into the hub (180 ms), leaving a 56 dp footprint. The valve expands again on scroll-up or after 800 ms idle.
- **Quick Add open:** the hub rotates to "×" and the ports leave the semantics tree.
- **Hidden** while the keyboard is up.
- **Badge:** an amber dot on Forecast while a shortage warning stands.

**Gestures.**
- Tap a port or the hub.
- Drag around the ring to turn the valve: SEGMENT_TICK detents, and release commits.
- Long-press the hub (400 ms) to get three pour targets: Add money (−60°, upstream), Transfer (0°), Spend (+60°).
- Swipe up on the ring for Tools: work hours and wages, work expenses, reports, statement library, backup, settings. The same Tools sheet opens from ⋯ in the top bar.

**Reach and overlap.**
- Every target is within 110 dp of bottom-centre, so either thumb reaches it.
- The hub's bottom edge (740) clears the gesture zone.
- Scrollables get 176 dp of bottom padding, and fixed content ends above y=596.

**RTL.** The sign of θ flips. Directional icons auto-mirror; "+" does not. The rotary direction follows the time axis. Light comes from the top, so lighting never mirrors.

**TalkBack.**
- The valve is a `selectableGroup` traversal group, read after the page content.
- Ports are `Role.Tab`: "التوقعات، تبويب 4 من 5، تحذير: احتمال نقص في 22 كانون الثاني" (Forecast, tab 4 of 5, warning: possible shortage on 22 January).
- The hub is a Button whose custom actions (Add money, Spend, Transfer) replace the long-press.
- At font scale 1.3 or above, the label moves above the dome.

## 4. Forecast (التوقعات)

```
┌──────────────────────────────────────────────┐
│ Forecast             [1 m][3 m][6 m][12 m]   │
│ 15 Mar, realistic: about 2,880,000 IQD       │
│ range −760,000 to 4,770,000 IQD              │
│ Confidence: high to 5 Jan, low after Feb     │
├──────────────────────────────────────────────┤
│ ┃█▓▓▓▓▒▒▒▒░░░░░·······   river: weir at the  │
│ ┃█▓▓▓▓▓▓▓▓▓▓▓▓▒▒▒░░░··   start edge, flowing │
│ ┃█▓▓▓▓▒▒▒▒░░░░░·······   to the end edge     │
│  ⚑19 Dec ⚑1 Jan ⚑10 Jan ⚠22 Jan ⚑5 Feb        │
├──────────────────────────────────────────────┤
│ ⚠ If December wages come as late as your     │
│   longest delay (21 days), you may drop below│
│   your 1,000,000 IQD floor around 22 Jan.    │
├──────────────────────────────────────────────┤
│ What if: [Salary late][Less income][Surprise │
│ cost][Big purchase][Invest][Repay][Rate]     │
├──────────────────────────────────────────────┤
│ Coming in: Confirmed / Expected / Possible   │
│ Going out: rent, generator, car loan, school │
│ Assumptions: rate 1,310 (yours, 14 Dec);     │
│ spending from your last 90 days              │
└──────────────────────────────────────────────┘
```

- **Bands.** Three nested symmetric bands:
  - **Conservative core:** confirmed income only, your worst recorded delays, 90th-percentile spending.
  - **Realistic band** around it.
  - **Optimistic wash**, stippled.

  Only the confirmed items (the rent rule, the loan schedule) are lit. Uncertainty literally widens the banks. Nodes can be daily, weekly, monthly or yearly.
- **Warnings** use the conservative band so they arrive early.
  - Where the core is thinner than your floor (two dashed hairlines), it turns amber and gets a plain sentence.
  - Below zero, the band pinches to a hairline and continues as an empty dashed channel labelled "عجز نحو 760,000 د.ع" (shortfall about 760,000 IQD). There is no drought imagery: water scarcity is real in Iraq.
- **Scenarios.** Each chip opens one slider (days late, % less, amount plus date, rate 1,250–1,500).
  - The baseline becomes a hairline ghost and the scenario river is drawn in electric blue.
  - The difference is printed: "نحو 1,150,000 د.ع أقل في 15 آذار" (about 1,150,000 IQD less on 15 March).
- **Sources.** Every inflow states its source:
  - Confirmed: you marked it.
  - Expected: 70 h × $25, paid in IQD at your employer's rate.
  - Possible: average of the last 3 months.
- **Split by currency.** Draws two rivers in their native units, so no exchange rate is assumed.

## 5. Visual system

| Token | Hex | Rule |
|---|---|---|
| Night | #05070C (bed #020306) | background |
| Graphite | #0D1119 / #131925 / #1B2231 | plates, sheets |
| Text | #EEECE6 / #A4AAB6 / #747C8A | tertiary 4.8:1, 12sp minimum |
| Current | #38D7C9, highlight #9FF3EA, depth #0E5F5A | real liquid money only |
| Mist | #5E9BFF at 18–40% | forecast, pending, scenarios |
| Weir gold | #D9B670 / #F4DFA8 | now and your hand: weir, hub, active bead, focused rim, primary button; one per region |
| Shoal | #F2B451 | warnings, always with a sentence |
| In / Out | #41D49B / #FF6E7A | signed text only, never water |
| Undertow | #A85F73 | debts |
| Ice | #A9BBCF, stippled | stale valuations |

Lit versus stippled texture backs up teal versus blue for colour-blind users.

**Type.**
- Readex Pro for words (12/14/16/20/24 sp; Arabic line height 1.5).
- Saira Semi Condensed with tabular figures for Latin digits (14/20/34 sp).
- Arabic-Indic digits (the ar-IQ default, switchable) use Readex tnum and the ٬ separator.
- Currency marks are 0.7× the size of the figure, in secondary colour, on the same baseline.

**Icons.** Phosphor line icons at 1.5 dp, plus four custom flow glyphs (weir, gate, gauge, pool). Hydrology words stay in the design docs; the UI says "expected", "owed to you" and "may drop below".

**Depth.** One light source, from the top. Three planes: bed, water, plates. Plates get a 1 dp highlight at 7% white. No drop shadows.

**Motion.**
- **Ambient:** surface noise at 0.08 cycles/s, plus ≤64 particles drifting downstream, in the past segment only. It runs 8 s after the screen settles or after a touch, then freezes.
- **One orchestrated moment,** cold start only: the "first pour", ≤900 ms and non-blocking.
- **Save:** a droplet falls from the hub (420 ms), the pool level springs (damping 0.8, stiffness 300), and the river re-flows from Now (500 ms).
- **Transitions:** lens change 360 ms, navigation fade-through 200 ms, 600 ms ceiling.
- **Reduced motion** (animator scale 0, in-app "Calm motion", or power save): no ambient motion or droplets, 120 ms crossfades, and a single frozen shader frame.

## 6. Feasibility in Compose (minSdk 36, so RuntimeShader is always available)

- **Cheap.**
  - River strands are cubic paths through ≤365 nodes, with geometry computed off the main thread and drawn through `drawWithCache`.
  - Pools are clipped rounded rects with a sine meniscus; only the focused one animates.
  - The valve is Canvas plus real composables for the ports, so semantics come free. Rotary input is `pointerInput` with atan2.
  - Particles are one `drawPoints` call; dimming uses `graphicsLayer` alpha.
  - Pool to account screen uses `SharedTransitionLayout`.
- **Moderate.** One AGSL water shader: 2-octave noise, a specular highlight, and a certainty-mask uniform, used as a `ShaderBrush` with a tint uniform per strand.
  - About 0.67 Mpx at xxhdpi, roughly 1–2 ms of GPU time on mid-range Adreno or Mali.
  - Time is read only in the draw phase, so animating it never recomposes.
- **Risky; avoid:**
  - Large-area `RenderEffect` blur or refraction (use pre-baked gradients).
  - Metaball morphs (use an `androidx.graphics.shapes` Morph instead).
  - Fluid simulation.
  - Text on curved paths, which breaks Arabic shaping.
- **Battery.** Ambient animation is capped at 30 fps and pauses below RESUMED, off-screen, in power save, and at thermal status MODERATE or worse. Ship baseline profiles for Home.
- **Accessibility/tests:** river summary description, swipeable weekly nodes, "View as table" action; RTL/LTR screenshot tests with a fixed time uniform.

## 7. Weaknesses and mitigations

1. **Width is imprecise to read.** Exact figures live in the reading, the gauge, the pins and the table; the river shows shape.
2. **It's a new chart form to learn.** A permanent one-line legend and a single first-touch hint.
3. **The consolidated river depends on an exchange rate.** The dated rate sits under the reading, split-by-currency needs no rate, and the Rate scenario shows the sensitivity.
4. **Tiny accounts vanish.** 2 dp minimum strands, and every pool prints its amount.
5. **Investments don't flow.** The still lake and stale-price ice; the Investments destination (ISX Market and My Stocks) stays a precise conventional list.
6. **The dome occupies the bottom centre, and icons are unlabelled at rest.** Collapse on scroll, the label readout, labels on touch, a setting for permanent labels, and 176 dp padding.
7. **Metaphor creep.** Water is the interface grammar, not a theme: gold is reserved for now and for you, motion freezes when idle, and there is one shader.
