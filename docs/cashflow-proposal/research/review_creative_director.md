# CASH FLOW mockups: creative-director review

**Verdict: partly distinctive.** The idea is ownable; it is carried on 3 of 16 boards. Without the river, this is a competent dark gold-and-teal fintech app.

## 1. Signature vs generic
- **Carry it:** 01-home (river, bead, pools, arc nav), 07-forecast, 08-scenario. 06-planning has a token: gold "today" ticks on the limit bars.
- **Generic:**
  - 02 is the stock expense sheet: type radios, chip rows, a 4×2 category grid, keypad and CTA.
  - 03 has the bank-app row of four round actions and a stock sheet form.
  - 04 and 10: underline tabs, pill filters, icon/title/amount rows.
  - 05: a ledger table.
  - 09: a list and an unlabelled stacked bar.
  - 11 could be any bank's feed.
  - 12 is quote cards and 13 an M3 list.
  - 14 is a Tools tile grid, and its long-press fan is Material's speed dial.
- **Home is weaker than claimed:**
  - There is no gold Now *line* anywhere, only a bead on a teal/navy seam.
  - At real ratios the pool fills are slivers: 1,250,000, 420 $ and 185,000 look identical. The full Salary pool reads as "selected".
  - The tier strip is a stock row of four KPIs.

## 2. Consistency, and where to push
The signature is on Home and Forecast only. Push it into:
- **Activity:** a vertical river.
- **Investments:**
  - Show cost as lit and gains as mist.
  - Mark stale values. Land is 81% of the total, yet "تقديرك، حزيران" (six months old) looks like fresh data.
- **Planning:** projections in mist; goals as pools, not donuts.
- **05:** mist becoming lit, shown as a drawing rather than a table.
- **03:** the account history.

The hub and bead already share Home's x-centre; nothing joins them. Keep Library outside the metaphor.

## 3. Brand
- **Mark:** a pivot bead, a dotted stroke to the rim and a teal wedge read as gauge needle, pie or timer, not "pool in section" (which needs a flat bottom). At the smallest launcher size the dots vanish, leaving a pie close to the Tools "Reports" icon. The bevelled ring says "gold coin", against "gold is never the metal". Time is fixed past-right, contradicting every English chart.
- **Wordmark:** Saira caps tracked at about 40%. It is typeset, not designed: a HUD cliché with no link to the mark.
- **Splash:** at minSdk 36 the system splash shows the icon only, so the drawn splash becomes a second one.

## 4. Visual system
- **Teal used as generic "selected":** radios on 01/02/03/05/13; selected chips on every screen from 02 to 12. Teal also marks paper gains (09 "+7,773,000 غير محقق"; 10 "+60,000/+90,000") while the loss −100,000 is muted grey, a flattering bias. Arabic 05 "الباقي لك $ 0.00" is teal where the English is blue. The 07 "fix" text is teal too.
- **Gold used as data or selection:** tab underlines (04, 10), the ISX badge (09), and the Library tags and favourites (12).
- **Off-role colours:** an ivory scenario line (08); two of three limit bars fully coral (06).
- **Figures without currency:** the tier strip and net (01), the Forecast table, and "1,685,000" (06).
- **Rhythm:** Home stacks about 11 layers while 02, 04, 05, 08 and 10 leave a third empty. The arc nav takes about 145dp (an M3 bar is 80dp) and hides 07's lowest-point dates and 06's bottom rows.
- **Defects:** 03 shows a giant magnifier where the history should be; 02's USD keypad has no decimal key (75.50 cannot be typed); the 01 verse renders a missing-glyph box.
- **Data disagreements:** ISX gain +90,000 (09) vs +50,000 (10); the Home river ends 14 Jan but its alert is for 15 Jan; the Salary pool is full on 01, about 78% on 03; 2,677,500 "not received" cannot be rebuilt from 04; 09 silently drops the unvalued private project (cost 4,000,000).

## 5. Charts
- **What works on Forecast:** a zero baseline (the bead's height matches 8.8M on the floor's scale), confidence as a count, and a rounded headline.
- **08 is dishonest:** the readout's lowest point is −664,800 د.ع, but the line flattens on the riverbed. The negative is clipped, against the critique's ruling.
- **07:** the band sits mostly above the realistic line and its downside dissolves into the navy fill, so the warned risk is the hardest thing to see. The 15 Jan breach is not marked, the floor has no value, the markers (grey dot vs blue ring) are unexplained, and the table gives a three-month projection to 100 IQD (4,102,700): false precision.
- **Home river:** no y-reference; unexplained stipple blocks; a permanent caption that in Arabic says "العرض" (width) where the English says "Height".

## 6. Motion and depth
- **Implied:** hub glow, bead halo, card highlights, scrims. That is two elevation levels on a flat void, with no deep-space atmosphere.
- **Lit and mist are not drawn as light:** lit is a flat gradient, mist a dot pattern.
- **Missing for a command center:** a status line (last entry, backup age, encrypted; now buried in Settings), a scrub cursor with a value plate, and a storyboard of an entry pouring into Now.
- **Wasted top bar:** every destination spends it on the logo and wordmark.

## 7. RTL and parity
- **Arabic:** 06 "1,800,000– د.ع" has a trailing minus (breaks the bidi rule); the Quran is in Readex Pro with ( ) not ﴿ ﴾; "تشرين / الأول 2027" breaks across lines; "سيظهر حوضاً" should be "حوضٌ"; the backspace is not mirrored; Settings lacks the promised ٠–٩ and classic-bar options.
- **English:** only 5 of 15 screens exist; 01 collides ("1,250,000 IQD6,800,000"; "Yours, not received" over "Long-term"); 11 has an Arabic comma ("1,285,000، received"); "Covers of the entitlement" is not English.
- **14:** the "large font" fallback is drawn at normal size.
- **12:** the sparkle favourite is today's "AI" icon on religious texts, and "قيد التحقق المزدوج" exposes unverified narrations.

## Ten changes, ranked
1. **Honest charts.** Domain [min(0, min)·1.1, max·1.1] with 10% hysteresis; slate-hatched `ShaderBrush` below zero that lines cross into; the band as two `Path`s around the realistic line, stippled over the water; a coral △ at the first breach; the floor value on a plate; the Home window reaching the alert date; the table rounded to 10,000.
2. **Colour roles in the theme.** `colorScheme.primary` = ivory for every selected state; teal only through a `LiquidityColors` CompositionLocal; gains and losses in ivory with ▲/▼; tags in stone; a lint rule banning Teal and Gold outside approved files.
3. **A real Now line, bead to hub.** `onGloballyPositioned` centres feed one root `drawBehind` (a 1dp gold line), also on 07, 08 and history. Add a scrub cursor (`detectDragGesturesAfterLongPress`) with a plate and `SegmentTick` haptics. A saved amount rides the line into the bead (`SharedTransitionLayout`; a fade under reduced motion).
4. **Activity as a vertical river.** `LazyColumn` with a `stickyHeader` "الآن · 8,785,200 د.ع" on a gold hairline; the next 30 days' expected rows above (dotted blue rule), recorded below; end-of-day balances in the day headers; a dotted "يُسترد" stub on reimbursables.
5. **Investments: lit, mist, stale.** Cost solid stone, gain dotted; an age chip with an Ice stipple after 90 days; labelled share bars; "لا يشمل مشروعاً بلا تقييم"; one source for ISX P/L.
6. **Planning projections.** Spent in ivory; projected month-end dotted past the gold tick; coral only on the overshoot; goal pools with the target date as mist.
7. **Calm Home, working pools.** A status rail instead of the brand bar; the caption on first run only (a `DataStore` flag); fixed 80dp pool slots with `TextAutoSize`; a share-of-liquidity rim arc (min 10°) instead of fill; a gold bead for selection; a 2×2 English tier grid; currency on every figure.
8. **Broken flows.** 03: history as a mini river. 02: "." instead of "000" for currencies with cents, plus a preview "8,785,200 → 8,760,200 د.ع". 05: the receipt as a gate, a dotted $ bar becoming a lit IQD bar across the gold line.
9. **RTL and i18n hardening.** One `MoneyFormatter` (`ar-IQ-u-nu-latn`, LRI/PDI around signed digits); a Naskh Quran font with ﴿ ﴾ at full contrast; NBSP in month names; `Icons.AutoMirrored` backspace; the copy fixes from section 7; digit and nav-bar settings; Roborazzi shots of every screen in ar and en at fontScale 1.0, 1.3 and 2.0.
10. **Brand and depth.** Redraw the mark as a basin section (flat bottom, an explicit gold vertical line, the bead on the surface, no bevel), tested at 24dp and in monochrome. Ship it as an `AnimatedVectorDrawable` system splash and drop the custom one. Track the wordmark at about 0.12em with a gold hairline between CASH and FLOW. Add a lit-edge glow (a `BlurEffect` layer) and static `RuntimeShader` mist; use a bookmark for favourites.
