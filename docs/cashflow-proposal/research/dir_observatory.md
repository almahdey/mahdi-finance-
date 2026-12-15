# CASH FLOW: direction "OBSERVATORY"

## 1. Concept

CASH FLOW is a night-time observatory instrument. Everything you own and owe is measured on one calibrated dial, which stands on a horizon line: the past behind the reading-start edge, the forecast fading into haze toward the other. The dial answers "where do I stand", the horizon "where am I heading", and a bezel under the thumb switches instruments.

**Memorable element: the needle stops where your debts end.** The liabilities arc runs backward from the end of the assets arc, and the point where it stops is net worth. Assets − liabilities is drawn on one scale, so nothing can be counted twice.

## 2. Home: "the Instrument"

The wireframe is drawn in Arabic RTL layout (start = right), with English placeholders.

```
x  0                          180                          360
y ┌────────────────────────────────────────────────────────┐
24│ [menu]          [ IQD (o) | $ ( ) ]       (o 2) alerts  │ rail 48
72│ Liabilities  Investments  Liquidity  [ Overall ]        │ detents 48
120│                           30                           │
  │            45   .━━━━━━━━━━━━━━━━━━━━.   15             │ scale r150
  │              .━━   gold: land, ISX, gold   ━━.          │ assets r122–136
  │             ┃  .── rose: debts <───.  hollow  ┃         │ debts r108–116
  │  needle >  ┃  │     Net worth          │ teal   ┃        │
  │            ┃  │   49,758,250 IQD       │ liquid ┃        │ glass lens r100
  │            ┃  │     ~ $33,965          │        ┃        │
  │             ┃ │  Available liquidity   │       ┃         │
  │              ┃ .  9,013,000 IQD       .      ┃          │
  │          60   ━.                    .━    0             │ arc ends y≈366
  │                   at your rate 1,465                    │
  │                         v now                           │
404│ future: haze cone ┄┄┄┄┄┄┄┄┄┄┄┄┄|━━━━━━━━━━━ past 30 d   │ horizon 96
  │ ~6.9M end Feb   o?wage  vrent   |   ^salary              │
500│ (!) Liquidity may drop below your floor on 28 Jan      │ annunciator 56
556│ in 4 days   Rent   Bank account          750,000 IQD    │ next event
606│                       .─( Home )─.                      │ bezel apex
  │         (Forecast)   /            \   (Planning)        │
  │  (Invest.)          (    +  60dp   )        (Activity)   │ hub y720
780└────────────────────────────────────────────────────────┘
```

**Elements** (sample rate 1 $ = 1,465 د.ع)

- **Rail:** an alert lamp, a ○ د.ع ○ $ toggle for consolidated totals (accounts keep their own currency), and a menu.
- **Detents:** الصورة الكاملة / السيولة / الاستثمارات / الالتزامات.
- **Dial (272 dp, 270°):** one auto-ranged scale for all rings, here 0–60 million د.ع. In RTL it sweeps counter-clockwise from bottom-right.
  - **Outer ring, assets:**
    - Liquidity in teal: cash 2,750,000 د.ع, cash $1,200.00, bank 4,120,000 د.ع, e-wallet 385,000 د.ع.
    - Owed to you, in hollow teal outline: unpaid wages $1,750 (70 h × $25) and 185,000 د.ع of reimbursements. In net worth, never in liquidity.
    - Investments in gold: ISX 6,400,000, gold 5,600,000, land 30,000,000 (your estimate), crypto $300.
  - **Inner ring, liabilities, in dusk-rose:** 4,443,000 د.ع, running back 20°.
  - **Needle:** net worth, 49,758,250 د.ع.
- **Glass lens:** net worth, ≈ USD, and available liquidity in teal. Under it: "بسعرك 1,465 د.ع للدولار، حدّثته 12 كانون الأول". Tap to edit.
- **Horizon:** liquidity over time.
  - Past 30 days: solid teal.
  - "Now": a hairline at x = 180 rising into the dial's open mouth.
  - Next 60 days: an electric-blue line in a haze cone.
  - Ticks: ▲ confirmed, △? uncertain, ▼ outflow.
  - Tap to open Forecast.
- **Annunciator (only when needed):** "قد تنخفض سيولتك عن الحد الأدنى (2,000,000 د.ع) يوم 28 كانون الثاني إذا تأخر الأجر". It matches an amber notch on the horizon.
- **Below the fold:** the next 3 events, then the latest transactions as plain rows. On scroll, the dial shrinks to a 56 dp sticky bar.

**Readability**
- Figures are never set on curves or inside arcs; graphics carry only proportion.
- Saira tabular figures at 7:1 contrast or better.
- Amounts are wrapped in bidi isolates, so RTL never detaches the minus sign or swaps the currency.
- Shortened forms appear only on scale ticks.
- The lens steps from 30 sp to 24 sp; past 11 glyphs, the full figure moves to the ledger.
- Converted values always show ≈ and the rate. A transfer between your own accounts never moves the needle.

**Switching views**
- **Consolidated:** tap a detent, tap a ring, or swipe sideways on the dial (haptic detents). The chosen ring re-scales to 270° and the others dim to 12%. In Liquidity mode the lens reads "9,013,000 د.ع + 2,748,750 مستحقة لك (غير مقبوضة)".
- **Ledger:** each mode adds a table of name, native balance, and converted value. It is the accessible version of the ring.
- **Single account:** tap a segment (it snaps to the nearest, and a 12 dp bead marks it) or a ledger row. The lens and horizon re-scope to that account, and 48 dp actions appear: إضافة مال / صرف / تحويل, with history / edit / currency in the overflow.

**Two taps or fewer**
- **Tap the hub:** a sheet opens with the keypad focused, Spend preselected, ○ د.ع ○ $, the last account, recent categories, and "اليوم". Separators appear as you type.
- **Long-press the hub and drag:** an arc offers Spend / Add money / Transfer / Log hours. Release to open the sheet preset.
- **From an account:** tap the segment, then Spend.
- **After saving:** a 6 s undo bar, and the needle moves.

**The wealth bubble, adapted**
- **Kept:** the central sphere, as the glass lens.
- **Rejected:** value-sized account bubbles.
  - Area misleads: land vs. wallet is 78:1, so an 80 dp land bubble leaves a 9 dp wallet that can't be tapped or labelled.
  - IQD strings don't fit inside circles.
  - Force layouts destroy spatial memory and TalkBack order.
  - Bubbles can't subtract debt.
- **Instead:** accounts are segments on an orbit, measured by arc length, in a stable order.

## 3. Navigation: "the Bezel"

**Geometry**
- The visible cap of a 524 dp disc centred 88 dp below the screen, at (180, 868).
- The cap's top is at y 606 in the centre and ≈ 678 at the edges.
- Icons sit on a 224 dp radius, 72 dp apart:
  - Home at the apex (180, 646).
  - Planning and Forecast at (252 / 108, 658).
  - Activity and Investments at (324 / 36, 694).
- In RTL, right to left: Activity → Planning → Home → Forecast → Investments (past → long term, echoing the horizon). LTR mirrors this.
- The Quick Add hub (60 dp) sits at (180, 720).
- Targets are 48×56 dp, 54 dp or more apart. Labels are 12 sp.

**States**
- **Resting:** 174 dp at the apex, 102 dp at the edges.
- **Sunk:** while scrolling, labels fade and the cap drops 24 dp.
- **Expanded:** swipe up for a radius-170 half-dial over a scrim. The inner ring holds the 5 destinations. The outer ring holds work hours, reimbursements, reports, statements library, backup, and settings: one gesture away, not hidden.

**Gestures:** tap an item. Drag along the cap to "turn the bezel": a gold index ticks from detent to detent (haptic) and navigates on release. Long-press the hub for actions.

**Active indicator:** a gold 2×10 dp notch on the cap edge and a filled ivory icon. Inactive icons are #8C93A0.

**Reach:** every target lies on the thumb's arc. Top-corner rail items are duplicated in the expanded bezel.

**RTL:** order and directional glyphs mirror. The hub stays centred. The drag follows the finger.

**Not covering content:** 182 dp of bottom padding, a scrim gradient, snackbars above the apex, and the bezel hides with the keyboard.

**TalkBack**
- A `selectableGroup` of `Role.Tab` items ("التوقعات، علامة تبويب 4 من 5").
- Order: content first, then the destinations in reading order, then the hub.
- The hub's custom actions replace the long-press arc.
- Dragging is off under TalkBack; "فتح القائمة الكاملة" is a custom action.

## 4. Forecast: "the Horizon"

The Home strip expands to the full screen.

- **Range detents:** 1 / 3 / 6 / 12 months. Resolution is automatic, with an override chip.
- **Chart:** in RTL, "now" sits near the right edge.
- **Realistic line (electric blue):** solid through confirmed events, dashed after.
- **Cone (conservative to optimistic):** rendered as haze that thickens as confidence falls. Uncertainty looks like poor visibility, never a crisp line.
- **Floor:** an amber dashed line at your 2,000,000 د.ع minimum.
- **Ticks:** confirmed income ▲; uncertain income △ ("أجر مستحق $1,750، متوقع 5 كانون الثاني، غير مؤكد: تأخر مرتين"); outflows ▼.
- **Scrubbing:** a reticle shows the date, realistic balance, range, and events.
- **Warnings:** each conservative crossing of the floor, with its cause and a fix ("أجّل شراء الهاتف أسبوعين").
- **Readings table:** three columns (conservative / realistic / optimistic). Rows: value at range end, lowest point and its date, months of runway. Each column links to its sources.
  - Confidence is stated as clarity: "وضوح التوقع: متوسط (4 من 9 تدفقات غير مؤكدة)".
- **Scenarios:** stackable chips, like filters: delayed wage, income −20%, unexpected expense, big purchase, investment, debt repayment, USD ±5%. Each draws a ghost line and shows its difference at the range end.

Every projection carries ≈ and a range, and names its scenario.

## 5. Visual system

| Token | Hex | Rule |
|---|---|---|
| Night | #05070C | sky; static star chart of range rings at 4% |
| Plate | #0D1119 / #131925 / #1B2231 | each step lighter; no shadows |
| Engraving | #2A3344 | hairlines, ticks |
| Ivory | #EEECE6 / #A4AAB6 / #747C8A | text |
| Teal | #38D7C9 | spendable now only |
| Gold | #D9B670 / #F4DFA8 | investments, needle tip, active index |
| Electric | #5E9BFF | future and cursor: forecast, reticle, focus |
| Dusk rose | #D47F8C | what you owe; quieter than "negative" |
| Amber | #F2B451 | warnings only |
| +/− | #41D49B / #FF6E7A | signed text changes, never fills |

**Accents:** colour means category. At most two accents at full saturation per view; the rest drop to 40%. Position also separates the rings, so colour is never the only cue.

**Type**
- Readex Pro for words: 15 sp body, 1.5 leading for Arabic, nothing under 12 sp.
- Saira SemiCondensed 500 for figures, at 30 / 22 / 15 sp.
- Tabular digits are mandatory; bake in `tnum` with `pyftfeatfreeze` if missing.
- Digits default to 0–9; ٠–٩ is an option.

**Icons:** Phosphor line icons at 1.5 dp, with circle-based glyphs for the five destinations.

**Depth:** sky, then a matte plate with engraved hairlines and a 1 px top highlight, then the glass lens with a fixed specular arc and no refraction. Arcs carry a soft 6 dp bloom.

**Cut:** nebulae, particles, curved text, idle pulsing.

**Motion**
- **Needle:** a spring (damping 0.72, stiffness 380) that settles in about 420 ms.
- **Arcs:** re-scaling takes 360 ms, a mode change 320 ms.
- **Bezel:** 220 ms per step; expanding takes 280 ms.
- **Lens figure:** an odometer roll of 240 ms.
- **Power-on sweep:** one orchestrated 700 ms moment on the first open of the day.
- **Reduced motion:** instant values with a 120 ms cross-fade, no sweep, static haze.

## 6. Feasibility in Jetpack Compose

- **Cheap:**
  - **Dial:** a single `Canvas` with `drawArc`, ticks cached in `drawWithCache`, and `Animatable`s read only while drawing, so animation causes no recomposition.
  - **Bezel:** a trigonometric `Layout`.
  - **Horizon:** a `Path` of about 120 points.
  - **Star chart:** a one-time `ImageBitmap`.
  - **Hit-testing:** `atan2` plus snapping to the nearest segment.
- **Moderate:**
  - **Bloom:** `BlurEffect` (API 31+), with a translucent stroke as fallback.
  - **Canvas semantics:** the dial is one summary node with per-mode actions. Per-account access goes through the ledger.
- **Risky:**
  - **AGSL haze and sheen (API 33+):** create the shader once, update uniforms only, budget 1.5 ms or less. API 26–32 falls back to an alpha gradient, and the identity must survive without the shader.
  - **Tiny segments:** the wallet is 1.7°, so it relies on snapping plus the ledger.
- **Budget:** at 120 Hz, UI ≤ 4 ms, draw ≤ 2 ms. First readout within 600 ms of a cold start on a 4 GB Helio-class phone. Baseline Profiles for Home and the bezel.

## 7. Weaknesses and mitigations

1. **Angles read less precisely than bars.** The dial gives the overall picture; exact numbers live in the lens and the ledger, on one shared scale.
2. **Land dwarfs liquidity.** The lens always prints liquidity, Liquidity mode re-scales the ring, and Home remembers the last mode.
3. **Auto-range jumps shrink arcs.** A hysteresis margin of 10% and a spoken announcement.
4. **The bezel is about 35% larger than a bar, and novel.** It sinks on scroll, uses tab semantics, and has a "classic bar" option in Settings.
5. **The instrument look can feel cold.** Plain words, warm ivory and gold. A negative net worth parks the needle in an amber sector, not red.
6. **The arcs depend on your exchange rate.** The rate and its date are always visible; native balances come first.
7. **Direction flips between languages.** One rule: the origin is always at the reading-start edge.
