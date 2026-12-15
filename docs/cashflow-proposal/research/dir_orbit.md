# Direction: ORBIT

## 1. Concept

CASH FLOW draws your money as a small solar system that stays still. Net worth is a gold star, each account is a body whose distance from the star is how soon it becomes spendable cash, and debt is a dark moon that eclipses part of the star. Nothing orbits for decoration: the system moves only when money moves, and you watch it travel, currency conversion included.

**Memorable element: the eclipse.** All liabilities form one dark disc crossing the star; its lit share equals net worth ÷ total assets. Debt-free means a whole star, insolvent means a total eclipse with a thin corona. The exact figure is always printed beside it.

## 2. Home

```
   0 ┌────────────────────────────────────────┐
     │ status                                  │ 24
  24 │ ◔ المزيد  👁 إخفاء  🔔2       CASH FLOW │ 48  brand at start (right, RTL)
  72 │          ‹  السيولة المتاحة  ›          │ lens pager 14sp
     │           6,227,400 د.ع                 │ Saira 44sp
     │     5,325,000 د.ع و 640 $ بسعر 1,410    │ 13sp secondary
     │     لا يشمل 1,750 $ أجوراً لم تُستلم     │ 13sp tertiary
 168 │   .          ┄┄┄┄┄┄┄┄┄┄┄          .      │ ring 3 faded
     │        ┄┄┄  ◌ أجور مستحقة  ┄┄┄          │ ring 2 faded, hollow
     │     ╭────── ● حساب الراتب ──────╮       │
     │     │       3,200,000 د.ع       │       │
     │   ● نقد دولار   ☀◑     ● نقد دينار     │ ring 1 in focus r=118
     │     640 $                1,850,000 د.ع │
     │     │        ● المحفظة          │       │
     │     ╰────── 275,000 د.ع ────────╯       │
 488 │ ───────────────  ═══  ──────────────────│ sheet handle
     │ △ قسط السيارة 650,000 د.ع خلال 13 يوماً │ 52  most urgent
     │ −18,000 د.ع  مطعم  المحفظة  اليوم 13:20 │ 52  latest
 598 │                  ⌂                      │
     │         ◇                 ◇             │ orbital dial
     │   ◇               (+)              ◇    │ hub centre y=712
 756 │ gesture inset                           │
 780 └────────────────────────────────────────┘
```

**Readout.** Centred, so it works in either direction. A composition line shows both currencies with the rate and its source, and a final line states what the lens leaves out, which guards against double counting.

**System** (centre 180,328; star 64dp; overview rings r = 64 / 106 / 148dp). Each ring carries a permanent label on its path: متاح الآن (now), قريباً (soon), طويل الأجل (long-term).
- **Ring 1:** solid teal discs. Cash 1,850,000 د.ع, cash $640, salary account 3,200,000, wallet 275,000.
- **Ring 2:** hollow dashed outlines with no colour, because the money is not in hand yet. Wages earned but unpaid (70 h × $25 = $1,750), reimbursements 185,000, a loan to Ali 500,000. They count in net worth, never in liquidity.
- **Ring 3:** electric discs with a thin planetary band. Land ≈95,000,000, gold 60 g ≈9,300,000, ISX shares 4,120,000, crypto $900. "≈" marks your own estimate, and the valuation date shows when you focus the body.
- **Liabilities:** car loan 7,800,000 and $1,200 owed to a brother form the eclipse. In the Liabilities lens they also become separate dark bodies on a counter-orbit.

**Body size:** diameter = clamp(20, 20 + 28·√(v / lens max), 48)dp, with a 48dp hit area. Size shows rank, not quantity. Positions follow your own order and never re-sort by value, so spatial memory holds. Drag along a ring to reorder; drag between rings to reclassify, with a confirmation.

**Lenses are camera framings:** السيولة → الاستثمارات → الالتزامات → صافي الثروة. Switch by swiping the readout or tapping a ring label. The last lens is remembered; Liquidity is the default.
- **Liquidity:** ring 1 grows to r=118 and each body gets a full name and amount below it (above it in the lower sector). The other rings fade to 25% with no labels.
- **Investments:** the same for ring 3, with the inner rings collapsed.
- **Net worth:** each ring prints its subtotal on its path, and the readout shows الأصول 119,068,900 − الالتزامات 9,492,000 = 109,576,900 د.ع.
- **Overflow:** past 6 bodies, a ring merges the rest into one "+4" body holding their sum.

**Single account.** Tap a body and it glides into the star's place (350ms); the star shrinks to a 24dp gold mark at top-start that returns you. The readout becomes the account, with three 56dp actions beneath (أضف مالاً, اصرف, حوّل). History fills the sheet; Edit and Currency go in overflow.

**Sheet (the manifest).** Collapsed: the most urgent item and the latest transaction. Expanded: the current lens as plain rows with exact amounts and currencies (every body's text twin), the next 14 days, the last 5 transactions, and the daily statement. Alerts show as an orange flare on the body, the bell count and the top sheet row.

**Add or spend in ≤2 taps.** Tap the hub: Quick Add opens with the keypad up, a type toggle (مصروف / دخل / تحويل), ○ د.ع ○ $, the account (last used or focused body), category chips, today's date, and an optional note or attachment. Separators appear while typing, and IQD has no decimal key. Save gives a 6-second Undo while the money flies to its body. Or tap a body, then اصرف.

## 3. Navigation: the orbital dial

**Geometry.** Pivot C sits at (180, 712), 44dp above the gesture inset.
- **Hub:** Quick Add, a 60dp gold disc with a 64dp hit area.
- **Destinations:** 5 nodes, 44dp visual and 52dp hit, on R = 88dp at 12°, 51°, 90°, 129° and 168°, with 58.8dp between neighbours.
- **Order, start to end:** Planning, Activity, Home (at the top), Forecast, Investments. The least-used destinations get the far ends.
- **Footprint:** 224 × 146dp, about the area of a 360 × 80 bar, with the corners left free.

**States.**
- **Resting:** a 1dp hairline track with inactive icons in #A4AAB6. The active node has a filled #EEECE6 icon, a 6dp gold moon on the track, and a 12sp label above it. The moon slides 240ms along the arc, showing which way you moved.
- **Expanded:** swipe up on the dial, or tap المزيد in the top bar. An outer orbit opens at R = 150 with 6 labelled nodes at 15°, 45° … 165°: ساعات العمل, مصاريف العمل, التقارير, مكتبة العبارات, النسخ الاحتياطي, الإعدادات. Content dims to 72%.
- **Quick types:** long-press the hub and slide to دخل / مصروف / تحويل / ساعات. This is a shortcut only; every type is also in the form.
- **Collapsed:** after 24dp of scroll down, the nodes retract into the hub, leaving a 76dp-tall hub plus moon stub. Scrolling up restores it. It never collapses while TalkBack is on.

**Reach (360 × 780).** From a right-thumb pivot near (340, 800): hub ≈183dp, Forecast ≈188, Home ≈238, far end ≈268. Only the far end is a stretch, which is why it holds the least-used destination. The layout is symmetric, so left-handed reach mirrors this.

**RTL.**
- Mirror: node order, moon direction, the lens pager and its chevrons, body placement (clockwise from 12 o'clock in LTR, counter-clockwise in RTL), and directional icons.
- Never mirror: radii, the eclipse, or digits.
- Each amount is one bidi-isolated run (FSI…PDI), so "−18,000 د.ع" never splits.

**Covering content.** Lists get 160dp of bottom padding, the scrim is radial (#05070C, 96% under the hub to 0 at R = 170), and snackbars sit at start, y ≈ 540.

**TalkBack.**
- The dial is a `selectableGroup` of 5 `Role.Tab` nodes in start-to-end order, with stateDescription "محدد" on the selected one.
- The hub is the Button "إضافة سريعة", with a custom action for each type, so no long-press is needed.
- Each canvas body has an invisible semantics node, for example "حساب الراتب، 3,200,000 دينار، متاح الآن". Bodies carry actions for add, spend and history, plus "اعرض كقائمة" (show as list).

## 4. Forecast: the trajectory

Time is linear, so this is an honest line chart, with the orbit language in its markers. In Arabic, today sits at the right (start) side.

```
┌ التوقعات                    1ش  [3ش]  6ش  12ش ┐
│ السيولة المتوقعة في 15 آذار (واقعي)            │
│ 3,914,900 د.ع                                  │
│ بين 1,157,400 (متحفظ) و 4,642,400 (متفائل)     │
│  ◌━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━●  اليوم   │ realistic, teal
│   ╲┄┄┄┄┄┄┄┄┄┄┄┄┄ conservative ┄┄┄┄┄┄╱          │ thin
│ ▨▨▨▨▨▨▨▨▨▨▨ حد الأمان 1,000,000 ▨▨▨▨▨▨▨▨▨▨▨▨   │ hatched floor
│ △ في السيناريو المتحفظ تقترب من حد الأمان       │
│   أوائل آذار إذا تأخرت الأجور أكثر من 20 يوماً   │
│ ماذا لو؟ [تأخر الأجور] [دخل أقل] [مصروف طارئ]   │
│          [شراء كبير] [سداد دين] [سعر الصرف]      │
│ ▸ على ماذا بُني هذا التوقع                       │
└────────────────────────────────────────────────┘
```

- **Confirmed vs uncertain.** Confirmed flows are solid markers. Uncertain income is a hollow marker with a timing whisker across its likely window ($1,750 wages, 25 Dec – 14 Jan, "usually 7–20 days late", learned from your history). Uncertainty about *when* is drawn, not just uncertainty about *how much*.
- **Warnings.** Anything below your safety floor is hatched orange. Warnings are always phrased as conditions.
- **What-if.** Each chip bends a dashed copy of the line and shows the difference as a number. The base line never moves.
- **Sources.** Each assumption is tagged أدخلته أنت (you entered), من سجلك (from your history) or افتراض (assumption). The exchange rate reads "1,410 (your rate)". Confidence is a word plus its reason, never a fake percentage.

## 5. Visual system

| Token | Hex | Allowed only for |
|---|---|---|
| Void | #05070C | background |
| Graphite 1/2/3 | #0D1119 / #131925 / #1B2231 | sheet / rows, inputs / ring tracks, dividers |
| Text 1/2/3 | #EEECE6 / #A4AAB6 / #747C8A | text 3 only on Void (4.79:1); it fails on #0D1119 (4.49) |
| Star gold | #D9B670 | star, hub, one primary button per screen. Never a series or category |
| Gold bright | #F4DFA8 | star core, pressed hub. Never text |
| Liquid teal | #38D7C9 | ring 1, liquidity line, confirmed inflows |
| Electric | #5E9BFF | ring 3, investments, links |
| Pending | #A4AAB6, dashed | ring 2 and uncertain items: no hue means not yet real |
| Umbra / debt outline | #010204 / #646C80 | eclipse, debt bodies (outline 3.84:1) |
| Positive / negative | #41D49B / #FF6E7A | deltas; red only for overdue or below-zero, not every expense |
| Warning | **#FF9E5E** (was #F2B451) | changed because the old amber was 1.06:1 against gold |

Teal and electric differ by only 1.54:1, so shape carries the class as well: solid for liquid, hollow for pending, banded for long-term.

**Type.** Readex Pro for all words (body 15sp/1.6, labels 13sp Medium, titles 20sp SemiBold). Saira for all figures, with `tnum`: the readout is 44sp; long IQD numbers narrow on the `wdth` axis from 100 to 80 before shrinking, never below 32sp. Western digits are the default. Eastern digits are an option, set in Readex Pro because Saira lacks them. Arabic puts the currency after the number ("640 $"); English puts it before ("IQD 3,200,000").

**Icons and light.** Phosphor at 24dp, 1.5 stroke, filled when active; a 16dp type glyph inside bodies of 32dp or more; a custom telescope for Forecast. The star is the only light, and each body's highlight is offset toward it. Elevation comes from luminance steps: no shadows, no glass, no blur behind text. The starfield is two baked layers that shift only on lens change.

**Motion: still until money moves.**
- **Lens change:** a spring (damping 0.85) of about 420ms.
- **Focus:** a 350ms shared element.
- **Money moving:** a 600ms particle arc between bodies plus a 400ms digit roll. A conversion reads "$1,750 → 2,467,500 د.ع" in flight.
- **Eclipse change:** 800ms.
- **Dial expand:** 280ms.
- **Star corona:** a 6s breath at 3% luminance, which stops after 10s idle.
- **Reduced motion:** everything becomes a 120ms crossfade, with no particles and a static corona.

## 6. Feasibility in Compose

**Cheap.** One `Canvas` with `drawWithCache`; `Animatable` radii read only in the draw phase (no recomposition); `HorizontalPager` readout; a custom polar `Layout` for the dial; semantics as invisible `Box` nodes at body centres; a cached `TextMeasurer`; the eclipse solved by bisection only when data changes.

**Moderate.** A label-collision pass (O(n²), n ≤ 18) that runs only on data or lens change. Particles: at most 24, driven by `withFrameNanos`.

**Risky.** An AGSL `RuntimeShader` corona on API 33+: clip it to the star's 120dp box, update its time uniform every 33ms, and pause it when idle. API 26–32 gets a baked gradient instead. `RenderEffect` blur is banned on large layers.

**Budget.** At 120Hz a frame is 8.3ms; the target is a Home draw of ≤4ms on mid-tier phones (Galaxy A and Redmi are common in Iraq). Macrobenchmark `FrameTimingMetric` P90 < 8ms and P99 < 16ms; ship Baseline Profiles. Zero continuous animation after 10s, and no sensors. Static mode switches on automatically for `isLowRamDevice` or `isPowerSaveMode`.

## 7. Honest weaknesses

1. **Area hides magnitude.** Land at 95M dwarfs 275k in cash, and many bodies hit the minimum size. *Mitigation:* size is declared rank only, figures are always printed, scale is per lens, and an Orbit / List toggle persists.
2. **Crowding past about 15 accounts.** *Mitigation:* "+N" aggregates, at most 6 bodies per ring, and lens zoom.
3. **The metaphor must be learned, and hollow could read as empty.** *Mitigation:* permanent ring labels, a مستحق لك (owed to you) tag, and a 3-step first run on the user's real data.
4. **People read area ratios badly, so the eclipse is imprecise.** *Mitigation:* the equation line carries the truth.
5. **Estimates inflate net worth.** *Mitigation:* "≈" with a date, and the readout adds "يشمل تقديرات: 104,300,000 د.ع" (includes estimates). Prices are never invented: ISX shows your last entered close with its date.
6. **Bodies sit mid-screen, outside easy reach.** *Mitigation:* each one has a manifest row near the bottom.
7. **The 146dp dial covers the centre.** *Mitigation:* radial scrim, padding, collapse on scroll.
8. **Canvas is invisible to accessibility services.** *Mitigation:* the semantics overlay and list action. Colour is never the only cue.
9. **A right-to-left time axis** may confuse users used to LTR charts. *Mitigation:* test with Iraqi users and keep an LTR setting.
10. **Gold clashes with warning; teal clashes with blue.** *Mitigation:* the new warning hue always comes with △ and words, plus the shape coding.
