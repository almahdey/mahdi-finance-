# CASH FLOW mockups: first-time user review

Persona: an Iraqi hourly worker with no accounting background who reads Arabic first. Files are in `docs/cashflow-proposal/mockups/png/`. I checked the arithmetic where the numbers allowed it.

| id | sev | file | What I see | Why it confuses | Fix |
|---|---|---|---|---|---|
| U1 | blocker | 02-quick-add | The keypad has 1–9, 000, 0 and ⌫, with no decimal key, but the screen shows "75.50 USD". | I can't enter dollar cents. | Add "." when USD is selected. |
| U2 | major | 04-work | The card says unpaid "$1,750 = 70 h". The list shows 27.5 h this month (10+8+9.5), still unpaid, which is $687.50 more. | Owed $1,750 or $2,437.50? | Card: Nov $1,750 + Dec so far $687.50 = total. |
| U3 | major | 01-home vs 04-work | Home shows "لك ولم يُستلم 2,677,500". Work gives 2,292,500 + 185,000 = 2,477,500, leaving 200,000 unexplained. | My key total doesn't add up. | Expand it on Home into wages / reimbursements / owed by people. |
| U4 | major | 09 vs 10-isx | Investments shows ISX gain "+90,000". My Stocks gives 60,000 − 100,000 + 90,000 = +50,000. Total cost 47,570,000 depends on the wrong figure (should be 47,610,000). | Two screens disagree. | Use one source. |
| U5 | major | 01-home | The big figure is 8,785,200, but 4,175,000 is due within 30 days, visible only after scrolling. | In 5 s I'd think I can spend 8.7M. | Add "بعد التزامات 30 يوماً: 4,610,200 د.ع". |
| U6 | major | 01-home | The river has no values, 3 unlabelled dots for 4 events, and hatched "mist". The AR caption "العرض هو سيولتك" means *width*, and "المضيء مسجَّل، والضباب متوقَّع" is poetic. | It looks nice but answers nothing. | Label the lowest point and its date, and the events. Caption: "الخط = رصيدك، المنقّط = متوقَّع". |
| U7 | major | 01-home EN | Text collides: "1,250,000 IQD6,800,000 IQD", and "Yours, not received" overlaps "Long-term". | Numbers merge. | Wrap or shorten, and test with EN text lengths. |
| U8 | major | 14-navigation | "التوقعات" sits directly above the Planning compass and "النشاط" above the Investments icon. A sunrise reads as weather and a pulse as health. | I'd tap the wrong item. | Put each label and its icon in one tap target, and test the icons. |
| U9 | major | 14-navigation | Work, Backup and Settings are only in a swipe-up sheet with no handle. Quick types need a long-press, and those bubbles cover the undimmed alert. | I'd never find unpaid wages or backup. | Add a visible "الأدوات" handle, or make "…" open it. Dim behind the bubbles. |
| U10 | major | 03-accounts | A giant magnifier fills the history area, with "السجل" faded behind it. | No account history. | Render the list. |
| U11 | major | 05-wage-fx EN | "Rate 1,300, from the two amounts", but 1,300,000 / 1,750 = 743. Nothing asks if this was a part payment. Also "Covers of the entitlement", "claim", "accrued". | How does the app know it's partial? | Ask "كل الأجر أم جزء؟", show the rate as editable, and use plain words. |
| U12 | minor | 05-wage-fx AR | "فرق سعر الصرف −17,500 (سجّلته بسعر 1,310)". The settlement lines are clear. | "Did I lose money? I recorded nothing." | "أجرك كان يساوي 2,292,500؛ وصلك 17,500 أقل بسبب السعر". |
| U13 | major | 07, 08 | The "اليوم/Today" label is centred, but the Now bead is at ~14% (EN) or on the right (AR). | I misread how much is past. | Put the label under the bead. |
| U14 | major | 07-forecast | The "Lowest point" row and its dates fade under the nav arc. | The "when do I run short" answer is hidden. | Add padding or collapse the nav on scroll. |
| U15 | major | 07, 01 | Only the conservative assumption is stated. On 15 Mar it is 3,017,500 below realistic, though a 20-day delay would already be paid. "4 of 11 flows" are unnamed, and "floor/حدّك" was never set. | I can't judge trust. | Add one assumption line per column, list the uncertain items, and add "الحد الذي اخترته (تغيير)". |
| U16 | major | 08-scenario | 30 days late + 400,000 gives "first day under floor 19 Jan", while the milder 20-day case gives 15 Jan. The line sits flat on the baseline though the result is −664,800. | A worse case shows a later date, and the chart hides that I go negative. | State the base, draw below zero, and say "ينقصك 664,800". |
| U17 | major | 09, 10, 01 | Jargon: "غير محقق", "محققة", "طويل الأجل", "الصافي". The 20% shop ("—") is silently left out of 55,343,000. | My shop vanishes. | "ربح لو بعت اليوم", "صافي ثروتك". Show the shop at cost as an estimate. |
| U18 | major | 10-isx | Prices "0.300/6.000/10.000" have no currency. "سعرك" is ambiguous. | "10.000" reads as ten thousand. | "10 د.ع للسهم" and "آخر سعر أدخلته". |
| U19 | minor | 01, 02 | "السيولة المتاحة" (total) vs "السيولة النقدية/Cash liquidity" (one account). "Liquidity" is jargon. | Total vs cash mix-up. | "نقد بالدينار / Cash (IQD)". In EN: "Money available now". |
| U20 | minor | 01, 03 | Pool fill is not proportional: the e-wallet (185k) looks as full as cash (1.25M). Salary is full on Home but ¾ on 03. "سيظهر حوضاً جديداً" is jargon and ungrammatical. | Size suggests meaning. | Make the fill proportional or drop it. "سيظهر الحساب في الرئيسية". |
| U21 | minor | 01 scrolled | The verse shows a missing-glyph box after "مَخْرَجًا" and is near-invisible. The same $1,750 appears in both recent and upcoming. | A broken verse, and it looks like two payments. | Fix the font (U+06DD) and contrast. Mark it "مستحق، لم يدخل رصيدك". |
| U22 | minor | 02-quick-add | Currency and account are chosen independently. The e-wallet chip is off-screen, with no hint in AR. | Wrong-currency entries. | Let the account set the currency. Add a scroll hint. |
| U23 | minor | 06-planning | "أسرع من الشهر" is cryptic, "السيناريو المتحفظ" is jargon, and the "الت…" tab is cut off. | | "تصرف أسرع من المعتاد؛ سينفد الحد ~22 ك1". |
| U24 | minor | 12, 13 | A "قيد التحقق المزدوج" tag is shown to users, and Favourite is a sparkle icon. The screenshot block is still present though the owner asked to remove it. Toggles look identical grey. "ست كلمات" has no warning. | Unverified religious text, unclear toggle state, risk of losing the backup. | Hide unverified items, use a heart icon, remove the block, colour the "on" state, and warn about the six words. |

## Verdict per screen
- **00 brand/splash**: Clean, with a good trust line.
- **01 home**: The big figure and "not counted" are quick to find. Upcoming items need a scroll, the river is decorative, the totals don't reconcile, and the EN text collides.
- **02 quick add**: Groceries from cash takes about 5 taps, under 5 s. USD cents are impossible.
- **03 accounts**: Plain actions, but history is broken.
- **04 work**: Good split between wages and reimbursements. The unpaid total is inconsistent.
- **05 wage FX**: The Arabic full receipt is understandable. The partial receipt and "difference" are not.
- **06 planning**: The bars work. The labels are cryptic.
- **07 forecast**: Honest hedging. Assumptions are missing and the key row is hidden.
- **08 scenario**: Reassuring framing, but it contradicts Home and Forecast.
- **09 investments**: Adds up internally. Jargon, and it disagrees with 10.
- **10 ISX**: Correct maths. Risky price format.
- **11 activity**: The clearest screen. Totals match Planning.
- **12 library**: Readable, with sources.
- **13 settings**: Plain wording. Toggle state is unclear.
- **14 navigation**: Ambiguous labels and hidden tools. The large-font bar (state 4) is the most usable.

## 8 most important changes
1. Add a decimal key (U1).
2. Make the owed and unrealised totals reconcile and expand into their parts (U2–U4).
3. Show money left after the next 30 days of bills, and have the river label its low point (U5, U6).
4. Bind each nav label to its icon, and give Tools a visible entry (U8, U9).
5. Put Today under the bead, state each scenario's assumptions and base, and draw negatives (U13–U16).
6. Do a plain-language pass and rename the cash account (U11, U17, U19).
7. Fix rendering defects: EN collisions, the account history, the verse glyph (U7, U10, U21).
8. Show ISX prices with their currency, and fix the FX-difference wording (U12, U18).
