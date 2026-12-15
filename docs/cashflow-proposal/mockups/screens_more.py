"""Planning, Forecast, scenarios, Investments, ISX, Activity, Library, Settings, Navigation (design proposal mockups)."""
from datetime import timedelta

from kit import *  # noqa
import data as D


def bar(frac, color, marker=None, h=6):
    m = f'<div style="position:absolute;top:-3px;bottom:-3px;inset-inline-start:{marker * 100:.0f}%;width:2px;background:var(--gold);border-radius:1px"></div>' if marker is not None else ""
    return (f'<div style="position:relative;height:{h}px;border-radius:{h}px;background:rgba(255,255,255,.07)">'
            f'<div style="position:absolute;inset-block:0;inset-inline-start:0;width:{min(frac, 1) * 100:.0f}%;border-radius:{h}px;background:{color}"></div>{m}</div>')


def planning(lang):
    rtl = lang == "ar"
    day = 15 / 31
    budgets = [("Cart", "طعام وبقالة", "Food", 430_000, 600_000), ("GasPump", "نقل ووقود", "Transport", 140_000, 180_000), ("ForkKnife", "مطاعم", "Restaurants", 55_000, 150_000)]
    brows = ""
    for ic, ar, en, sp, lim in budgets:
        f = sp / lim
        col = "var(--coral)" if f > day + .1 else "var(--ink2)"
        brows += (f'<div style="padding:10px 20px"><div class="row" style="gap:12px">{icon(ic, 20, "var(--ink2)", rtl=rtl)}<div style="flex:1"><div class="t" style="font:400 15px Readex">{T(lang, ar, en)}</div>'
                  f'<div class="s" style="font:400 12px Readex;color:var(--ink3)">{T(lang, "بقي", "left")} {money(lim - sp, "IQD", lang)} {T(lang, "من", "of")} {num(lim)}</div></div>'
                  f'{"<span class=" + chr(34) + "tag coral" + chr(34) + ">" + T(lang, "أسرع من الشهر", "ahead of the month") + "</span>" if f > day + .1 else ""}</div><div style="margin-top:8px">{bar(f, col, day)}</div></div>')
    goal = lambda ar, en, sv, tg, when_ar, when_en, per: (
        f'<div class="line" style="min-height:64px"><svg width="44" height="44" viewBox="0 0 44 44"><circle cx="22" cy="22" r="18" fill="none" stroke="rgba(255,255,255,.08)" stroke-width="4"/>'
        f'<circle cx="22" cy="22" r="18" fill="none" stroke="var(--ink)" stroke-width="4" stroke-linecap="round" stroke-dasharray="{113 * sv / tg:.0f} 200" transform="rotate(-90 22 22)"/></svg>'
        f'<div style="flex:1"><div class="t">{T(lang, ar, en)}</div><div class="s">{money(sv, "IQD", lang)} {T(lang, "من", "of")} {num(tg)}، {T(lang, when_ar, when_en)}</div></div>'
        f'<div class="amt" style="font-size:13px">{money(per, "IQD", lang)}<small>{T(lang, "شهرياً", "a month")}</small></div></div>')
    return f'''{status()}{topbar(lang, title=None)}
<div class="title">{T(lang, "التخطيط", "Planning")}</div>
<div class="sub">{T(lang, "كانون الأول: أنفقت حتى الآن", "December: spent so far")} {money(1_285_000, "IQD", lang)}، {T(lang, "الشهر الماضي بالمجموع", "last month in total")} {num(1_685_000)}</div>
<div class="chips" style="padding-top:14px"><span class="chip on">{T(lang, "الحدود", "Limits")}</span><span class="chip">{T(lang, "الأهداف", "Goals")}</span><span class="chip">{T(lang, "مشتريات مخططة", "Planned purchases")}</span><span class="chip">{T(lang, "الديون", "Debts")}</span><span class="chip">{T(lang, "التزامات", "Commitments")}</span></div>
<div class="h2">{T(lang, "حدود الإنفاق", "Spending limits")}<span class="act">{T(lang, "الخط الذهبي هو اليوم", "gold line is today")}</span></div>{brows}
<div class="h2">{T(lang, "مشتريات مخططة", "Planned purchases")}</div>
<div class="line" style="min-height:60px">{icon("Phone", 20, "var(--ink2)")}<div style="flex:1"><div class="t">{T(lang, "هاتف جديد", "New phone")}</div><div class="s">{T(lang, "15 كانون الثاني، من حساب الراتب", "15 Jan, from Salary account")}</div></div>
<div class="amt">{money(-D.PHONE[1], "IQD", lang, signed=True)}<small class="coral">{T(lang, "خطر في السيناريو المتحفظ", "risky if wages are late")}</small></div></div>
<div class="h2">{T(lang, "الأهداف وتوزيع الادخار", "Goals and savings")}</div>
{goal("صندوق الحج", "Hajj fund", 3_100_000, 5_000_000, "تشرين الأول 2027", "Oct 2027", 190_000)}
{goal("قسط السيارة: سداد مبكر", "Car loan: pay off early", 1_200_000, 7_200_000, "آب 2027", "Aug 2027", 750_000)}
{nav(lang, "plan")}'''


def fc_chart(lang, scenario=None, h=160):
    return river(lang, h=h, past_days=14, fut_days=90, floor_line=True, scenario=scenario, now_label=True, bead=True, breach=True)


def forecast(lang, horizon=1):
    rtl = lang == "ar"
    ser = {s: D.series(s, 90) for s in ("cons", "real", "opt")}
    def low(s):
        i = min(range(len(ser[s])), key=lambda k: ser[s][k])
        return ser[s][i], D.TODAY + timedelta(days=i)
    hz = [T(lang, "شهر", "1 mo"), T(lang, "3 أشهر", "3 mo"), T(lang, "6 أشهر", "6 mo"), T(lang, "سنة", "12 mo")]
    hzh = "".join(f'<span class="chip {"on" if i == horizon else ""}" style="height:30px;padding:0 12px">{t}</span>' for i, t in enumerate(hz))
    def cell(v, strong=False):
        return f'<td style="padding:7px 4px;text-align:center;font:{"500" if strong else "400"} 13px Saira" dir="ltr">{num(v)}</td>'
    rows = [
        (T(lang, "في 15 آذار", "On 15 Mar"), [ser[s][-1] for s in ("cons", "real", "opt")]),
        (T(lang, "أدنى نقطة", "Lowest point"), [low(s)[0] for s in ("cons", "real", "opt")]),
    ]
    tb = "".join(f'<tr><td style="padding:7px 0;font:400 12.5px Readex;color:var(--ink2)">{lab}</td>{"".join(cell(v, i == 1) for i, v in enumerate(vals))}</tr>' for lab, vals in rows)
    lowd = "".join(f'<td style="padding:2px 4px 8px;text-align:center;font:400 11px Readex;color:var(--ink3)">{D.dlabel(low(s)[1], lang)}</td>' for s in ("cons", "real", "opt"))
    tb += f'<tr><td></td>{lowd}</tr>'
    head = "".join(f'<th style="font:500 12px Readex;color:{c};padding-bottom:6px">{t}</th>' for t, c in ((T(lang, "متحفظ", "Conservative"), "var(--ink2)"), (T(lang, "واقعي", "Realistic"), "var(--ink)"), (T(lang, "متفائل", "Optimistic"), "var(--ink2)")))
    warn = T(lang, f'في السيناريو المتحفظ (الأجر متأخر 20 يوماً) تنخفض سيولتك عن حدّ الأمان {money(D.FLOOR, "IQD", lang)} في 15 كانون الثاني، يوم شراء الهاتف.',
             f'In the conservative case (wages 20 days late) your money falls below your {money(D.FLOOR, "IQD", lang)} safety floor on 15 Jan, the day of the phone purchase.')
    fix = T(lang, "الحل المقترح: أجّل الهاتف إلى 26 كانون الثاني، بعد وصول الأجر.", "Suggested fix: move the phone to 26 Jan, after the wages arrive.")
    src = [("أدخلته أنت", "you entered", "الإيجار، القسط، الرسوم، الهاتف", "rent, loan, fees, phone", "gold"), ("من سجلك", "from your history", "الإنفاق اليومي نحو 38,000 د.ع", "everyday spending ≈ IQD 38,000", "teal"), ("افتراض", "assumption", "موعد الأجر وسعر 1,310", "wage date and rate 1,310", "elec")]
    srch = "".join(f'<div class="row" style="gap:8px;padding:4px 0;font:400 12.5px Readex"><span class="tag {c}">{T(lang, a, b)}</span><span class="muted">{T(lang, x, y)}</span></div>' for a, b, x, y, c in src)
    return f'''{status()}{topbar(lang, title=None)}
<div class="row" style="padding:0 20px;gap:8px"><span style="font:600 26px Readex">{T(lang, "التوقعات", "Forecast")}</span><span class="sp"></span>{hzh}</div>
<div style="padding:8px 20px 0;font:400 13px Readex;color:var(--ink2)">{T(lang, "السيولة المتوقعة في 15 آذار (واقعي)", "Expected liquidity on 15 Mar (realistic)")}</div>
<div class="row" style="padding:0 20px;gap:8px;align-items:baseline"><span style="font:400 15px Readex;color:var(--ink2)">{T(lang, "نحو", "about")}</span><bdi dir="ltr" style="font:300 36px Saira">{D.series("real", 90)[-1] / 1e6:.1f}</bdi><span style="font:400 15px Readex;color:var(--ink3)">{T(lang, "مليون د.ع", "million IQD")}</span></div>
<div style="padding:2px 20px 0"><span class="tag">{T(lang, "ثقة متوسطة: 4 من 11 بنداً غير مؤكد", "medium confidence: 4 of 11 items uncertain")}</span></div>
<div style="margin-top:6px">{fc_chart(lang)}</div>
<div class="row" style="padding:6px 20px 0;gap:14px;font:400 11px Readex;color:var(--ink3)"><span><b style="color:var(--teal)">━</b> {T(lang, "مسجَّل", "recorded")}</span><span><b style="color:var(--elec)">┅</b> {T(lang, "واقعي", "realistic")}</span><span><b style="color:var(--elec)">░</b> {T(lang, "بين المتحفظ والمتفائل", "conservative–optimistic")}</span><span><b style="color:var(--coral)">╌</b> {T(lang, "حدّ الأمان الذي اخترته", "your safety floor")}</span></div>
<div class="row" style="margin:12px 16px 0;gap:10px;padding:10px 12px;border-radius:16px;background:rgba(255,110,122,.07);box-shadow:inset 0 0 0 1px rgba(255,110,122,.22);align-items:flex-start">
<span style="color:var(--coral);font:600 15px Readex">△</span><div style="font:400 12.5px/1.55 Readex">{warn}<div style="color:var(--teal);margin-top:4px">{fix}</div></div></div>
<div class="panel" style="padding:10px 14px"><table style="width:100%;border-collapse:collapse"><tr><th></th>{head}</tr>{tb}</table></div>
<div style="padding:4px 20px 0"><div style="font:500 13px Readex;margin-bottom:4px">{T(lang, "على ماذا بُني", "What it is based on")}</div>{srch}</div>
{nav(lang, "fc")}'''


def scenario(lang):
    rtl = lang == "ar"
    # Delayed wages 30 days + unexpected 400,000 expense, applied to realistic
    base = D.series("real", 90)
    alt = list(base)
    for i in range(len(alt)):
        d = D.TODAY + timedelta(days=i)
        if d >= D.date(2027, 1, 20):
            alt[i] -= 400_000
        if D.date(2027, 1, 5) <= d < D.date(2027, 1, 25):
            alt[i] -= D.WAGE_IQD + D.REIMB_OPEN
        if D.date(2027, 2, 5) <= d < D.date(2027, 2, 25):
            alt[i] -= D.WAGE_IQD
        if D.date(2027, 3, 5) <= d < D.date(2027, 3, 25):
            alt[i] -= D.WAGE_IQD
    lo_b = min(base)
    lo_a = min(alt)
    ia = alt.index(lo_a)
    chips = [("تأخر الأجر", "Wages late", True, "20 يوماً", "20 days"), ("دخل أقل", "Lower income", False, "", ""), ("مصروف طارئ", "Unexpected expense", True, "400,000", "400,000"),
             ("شراء كبير", "Big purchase", False, "", ""), ("استثمار جديد", "New investment", False, "", ""), ("سداد دين", "Pay a debt", False, "", ""), ("سعر الصرف", "Exchange rate", False, "", "")]
    ch = "".join(f'<span class="chip {"on" if on else ""}" style="margin:0 0 8px">{T(lang, a, b)}{(" " + T(lang, x, y)) if on else ""}</span>' for a, b, on, x, y in chips)
    slider = lambda lab, val, f: (f'<div style="padding:8px 20px"><div class="row" style="font:400 13px Readex"><span>{lab}</span><span class="sp"></span><span class="fig" style="font:500 13px Saira">{val}</span></div>'
                                   f'<div style="position:relative;height:4px;border-radius:2px;background:rgba(255,255,255,.08);margin-top:10px"><div style="position:absolute;inset-block:0;inset-inline-start:0;width:{f * 100:.0f}%;background:var(--elec);border-radius:2px"></div>'
                                   f'<div style="position:absolute;top:-8px;inset-inline-start:calc({f * 100:.0f}% - 10px);width:20px;height:20px;border-radius:10px;background:var(--ink)"></div></div></div>')
    return f'''{status()}{topbar(lang, title=T(lang, "ماذا لو؟", "What if?"), back=True, actions=())}
<div style="padding:0 20px;font:400 13px Readex;color:var(--ink2)">{T(lang, "جرّب قراراً على الخطة الواقعية دون أن يتغيّر شيء في سجلك.", "Try a decision on the realistic plan without changing anything you recorded.")}</div>
<div style="margin-top:6px">{river(lang, h=200, past_days=14, fut_days=90, floor_line=True, scenario=alt, show_bands=False, pins=False, breach=True)}</div>
<div class="row" style="padding:2px 20px 0;gap:14px;font:400 11px Readex;color:var(--ink3)"><span><b style="color:var(--elec)">┅</b> {T(lang, "الخطة الحالية", "current plan")}</span><span><b style="color:var(--ink)">╌</b> {T(lang, "مع ما اخترته", "with your choices")}</span></div>
<div style="display:flex;flex-wrap:wrap;gap:8px;padding:12px 20px 0">{ch}</div>
{slider(T(lang, "تأخر الأجر", "Wages late by"), T(lang, "20 يوماً", "20 days"), .33)}
{slider(T(lang, "مصروف طارئ في 20 كانون الثاني", "Unexpected expense on 20 Jan"), T(lang, "400,000 د.ع", "IQD 400,000"), .27)}
<div class="panel" style="padding:12px 16px">
<div class="row" style="font:400 13px Readex"><span class="muted">{T(lang, "أدنى نقطة", "Lowest point")}</span><span class="sp"></span>{money(lo_b, "IQD", lang)}<span style="margin:0 8px;color:var(--ink3)">{"←" if rtl else "→"}</span><span class="coral">{money(lo_a, "IQD", lang)}</span></div>
<div class="row" style="font:400 13px Readex;margin-top:8px"><span class="muted">{T(lang, "أول يوم تحت حدّك", "First day below your floor")}</span><span class="sp"></span><span class="coral">{D.dlabel(D.TODAY + timedelta(days=next(i for i, v in enumerate(alt) if v < D.FLOOR)), lang)}</span></div>
<div style="font:400 12px Readex;color:var(--ink3);margin-top:8px">{T(lang, "سيناريو تجريبي، ليس توقعاً. احفظه لتقارنه لاحقاً.", "A test scenario, not a forecast. Save it to compare later.")}</div></div>
<div style="position:absolute;left:16px;right:16px;bottom:24px" class="row"><div class="btn-q" style="flex:1">{T(lang, "احفظ السيناريو", "Save scenario")}</div><div style="width:10px"></div><div class="btn-q" style="flex:1">{T(lang, "أعد الضبط", "Reset")}</div></div>'''


def investments(lang):
    rtl = lang == "ar"
    classes = [
        ("ChartUp", "أسهم سوق العراق", "Iraq Stock Exchange", 3_400_000, 3_350_000, "أسعار أدخلتها، 10 كانون الأول", "prices you entered, 10 Dec", "isx"),
        ("Land", "أراضٍ", "Land", 45_000_000, 38_000_000, "تقديرك، حزيران (عمره 6 أشهر)", "your valuation, June (6 months old)", "stale"),
        ("Diamond", "ذهب ومعادن", "Gold and metals", 6_550_000, 5_900_000, "131,000 للغرام، 12 كانون الأول", "131,000 per gram, 12 Dec", ""),
        ("Bitcoin", "عملات رقمية", "Crypto", 393_000, 360_000, "سعرك 300.00 $، 9 كانون الأول", "your price USD 300.00, 9 Dec", ""),
        ("Storefront", "مشروع خاص: محل 20٪", "Private business, 20%", 0, 4_000_000, "بلا تقييم بعد", "not valued yet", "none"),
    ]
    rows = ""
    for ic, ar, en, val, cost, nar, nen, k in classes:
        pl = val - cost
        right = (f'<div class="amt">{money(val, "IQD", lang)}<small style="color:{"var(--teal)" if pl > 0 else "var(--ink2)"}">{T(lang, "غير محقق", "unrealised")} {snum(pl)}</small></div>'
                 if k != "none" else f'<div class="amt" style="color:var(--ink3)">—<small>{T(lang, "الكلفة", "cost")} {num(cost)}</small></div>')
        rows += (f'<div class="line" style="min-height:64px">{icon(ic, 22, "var(--stone)", rtl=rtl)}<div style="flex:1;min-width:0"><div class="t">{T(lang, ar, en)}{" " + "<span class=" + chr(34) + "tag" + chr(34) + ">ISX</span>" if k == "isx" else ""}{" " + "<span class=" + chr(34) + "tag elec" + chr(34) + ">" + T(lang, "تقدير قديم", "old valuation") + "</span>" if k == "stale" else ""}</div>'
                 f'<div class="s">{T(lang, nar, nen)}</div></div>{right}</div><div class="div"></div>')
    total = sum(c[3] for c in classes)
    cost = sum(c[4] for c in classes if c[7] != "none")
    return f'''{status()}{topbar(lang, title=None, actions=("plus", "dots"))}
<div class="title">{T(lang, "الاستثمار", "Investing")}</div>
<div style="padding:4px 20px 0;font:400 13px Readex;color:var(--ink2)">{T(lang, "قيمة ما تملك بآخر أسعار وتقييمات أدخلتها", "What you own at the last prices and valuations you entered")}</div>
<div style="padding:2px 20px 0">{money(total, "IQD", lang, size=36).replace('class="fig "', 'class="fig" style="font-weight:300;font-size:36px"')}</div>
<div class="row" style="padding:2px 20px 0;gap:8px;font:400 12.5px Readex;color:var(--ink3)"><span>{T(lang, "الكلفة", "cost")} {num(cost)}</span><span style="color:var(--ink2)">▲ {T(lang, "ربح على الورق", "paper gain")} {snum(total - cost)}</span><span class="tag">{T(lang, "يشمل تقديرات", "includes estimates")}</span></div>
<div style="padding:2px 20px 0;font:400 12px Readex;color:var(--ink3)">{T(lang, "لا يشمل المحل (20٪) لأنه بلا تقييم بعد", "Excludes the shop (20%): not valued yet")}</div>
<div style="display:flex;height:10px;gap:2px;margin:14px 20px 4px;border-radius:5px;overflow:hidden">
<div style="flex:{45_000};background:#8A93A6"></div><div style="flex:{6_550};background:#A4AAB6"></div><div style="flex:{3_400};background:#C9CED8"></div><div style="flex:{393};background:#EEECE6"></div></div>
<div class="chips" style="padding-top:10px"><span class="chip on">{T(lang, "حسب النوع", "By type")}</span><span class="chip">{T(lang, "سوق العراق", "ISX")}</span><span class="chip">{T(lang, "أرباح موزعة", "Dividends")}</span><span class="chip">{T(lang, "محققة", "Realised")}</span></div>
<div style="height:8px"></div>{rows}
<div style="padding:10px 20px;font:400 12px/1.6 Readex;color:var(--ink3)">{T(lang, "لا يجلب التطبيق أسعاراً من الإنترنت ولا يخترعها. كل قيمة تحمل تاريخها ومصدرها.", "The app neither downloads nor invents prices. Every value carries its date and source.")}</div>
{nav(lang, "inv")}'''


def price(p, lang):
    """Share price with its currency; decimals trimmed so 10.000 never reads as ten thousand."""
    t = f"{p:.3f}".rstrip("0").rstrip(".")
    if "." in t and len(t.split(".")[1]) == 1:
        t += "0"
    n = f'<bdi dir="ltr">{t}</bdi>'
    return T(lang, f"{n} د.ع للسهم", f"IQD {n} a share")


def isx(lang, tab=0):
    rtl = lang == "ar"
    tabs = [T(lang, "السوق", "Market"), T(lang, "أسهمي", "My stocks")]
    tb = "".join(f'<div style="flex:1;text-align:center;padding:10px 0;font:{"500" if i == tab else "400"} 14px Readex;color:{"var(--ink)" if i == tab else "var(--ink2)"};border-bottom:2px solid {"var(--ink)" if i == tab else "transparent"}">{t}</div>' for i, t in enumerate(tabs))
    head = f'''{status()}{topbar(lang, title=T(lang, "سوق العراق للأوراق المالية", "Iraq Stock Exchange"), back=True, actions=("search",))}
<div class="row" style="border-bottom:1px solid var(--hair)">{tb}</div>'''
    if tab == 0:
        comps = [("BBOB", "مصرف بغداد", "Bank of Baghdad", "مصارف", "Banks", "0.300", "10 كانون الأول", "10 Dec", True),
                 ("IBSD", "بغداد للمشروبات الغازية", "Baghdad Soft Drinks", "صناعة", "Industry", "6.000", "10 كانون الأول", "10 Dec", True),
                 ("TASC", "آسياسيل للاتصالات", "Asiacell Communications", "اتصالات", "Telecom", "10.000", "8 كانون الأول", "8 Dec", True),
                 ("BCOI", "المصرف التجاري العراقي", "Commercial Bank of Iraq", "مصارف", "Banks", None, "", "", False),
                 ("HMAN", "فنادق المنصور", "Mansour Hotels", "فنادق وسياحة", "Hotels", None, "", "", False)]
        rows = ""
        for t, ar, en, sar, sen, pxs, dar, den, have in comps:
            right = (f'<div class="amt">{price(float(pxs), lang)}<small>{T(lang, "سعرك", "your price")}{T(lang, "، ", ", ")}{T(lang, dar, den)}</small></div>' if pxs else
                     f'<div class="amt" style="color:var(--ink3);font:400 12.5px Readex">{T(lang, "لا سعر بعد", "no price yet")}</div>')
            rows += f'<div class="line" style="min-height:60px"><span class="tag" style="min-width:46px;text-align:center;font-family:Saira">{t}</span><div style="flex:1"><div class="t">{T(lang, ar, en)}</div><div class="s">{T(lang, sar, sen)}</div></div>{right}</div><div class="div"></div>'
        body = f'''<div class="panel" style="padding:12px 14px;margin-top:12px"><div class="row" style="gap:10px;align-items:flex-start">{icon("Info", 20, "var(--elec)")}
<div style="font:400 12.5px/1.6 Readex;color:var(--ink2)">{T(lang, "قائمة الشركات مضمَّنة في التطبيق (محدَّثة في كانون الأول 2026، المصدر: السوق). لا أسعار حيّة: الأسعار ما تدخله أنت أو ما تستورده من نشرة السوق اليومية.", "The company list ships with the app (updated Dec 2026, source: ISX). No live prices: prices are the ones you enter, or import from the ISX daily bulletin.")}</div></div>
<div class="row" style="gap:8px;margin-top:10px"><div class="btn-q" style="flex:1;font-size:13px">{icon("Receipt", 16)}{T(lang, "استورد نشرة يومية", "Import a daily bulletin")}</div><div class="btn-q" style="flex:1;font-size:13px">{icon("Globe", 16)}{T(lang, "افتح موقع السوق", "Open the ISX site")}</div></div></div>
<div class="chips" style="padding-top:12px"><span class="chip on">{T(lang, "الكل (104)", "All (104)")}</span><span class="chip">{T(lang, "مصارف", "Banks")}</span><span class="chip">{T(lang, "صناعة", "Industry")}</span><span class="chip">{T(lang, "اتصالات", "Telecom")}</span><span class="chip">{T(lang, "فنادق", "Hotels")}</span></div>{rows}'''
    else:
        rows = ""
        tv = tc = 0
        for h in D.ISX:
            val = round(h["qty"] * h["px"]); cost = round(h["qty"] * h["avg"]); tv += val; tc += cost
            pl = val - cost
            rows += (f'<div class="line" style="min-height:66px"><span class="tag" style="min-width:46px;text-align:center;font-family:Saira">{h["t"]}</span><div style="flex:1;min-width:0"><div class="t">{T(lang, h["ar"], h["en"])}</div>'
                     f'<div class="s"><bdi dir="ltr">{num(h["qty"])}</bdi> {T(lang, "سهم، متوسط الكلفة", "shares, avg cost")} {price(h["avg"], lang)}</div></div>'
                     f'<div class="amt">{money(val, "IQD", lang)}<small style="color:var(--ink2)">{"▲" if pl >= 0 else "▼"} <bdi dir="ltr">{num(pl, signed=True)}</bdi>{T(lang, "، سعرك ", ", your price ")}{price(h["px"], lang)}</small></div></div><div class="div"></div>')
        body = f'''<div style="padding:14px 20px 0;font:400 13px Readex;color:var(--ink2)">{T(lang, "قيمة أسهمك بآخر أسعارك", "Your shares at your latest prices")}</div>
<div style="padding:0 20px">{money(tv, "IQD", lang, size=32).replace('class="fig "', 'class="fig" style="font-weight:300;font-size:32px"')}</div>
<div class="row" style="padding:2px 20px 0;gap:10px;font:400 12.5px Readex;color:var(--ink3)"><span>{T(lang, "الكلفة", "cost")} {num(tc)}</span><span style="color:var(--ink2)">▲ {T(lang, "ربح على الورق", "paper gain")} {snum(tv - tc)}</span><span>{T(lang, "أرباح موزعة هذا العام", "dividends this year")} {num(120_000)}</span></div>
<div class="row" style="padding:12px 20px 4px;gap:8px"><div class="btn-q" style="flex:1">{icon("Plus", 16)}{T(lang, "شراء", "Buy")}</div><div class="btn-q" style="flex:1">{T(lang, "بيع", "Sell")}</div><div class="btn-q" style="flex:1">{T(lang, "توزيع أرباح", "Dividend")}</div><div class="btn-q" style="flex:1">{T(lang, "أسهم مجانية", "Bonus issue")}</div></div>
{rows}<div style="padding:8px 20px;font:400 12px/1.6 Readex;color:var(--ink3)">{T(lang, "سعر السهم قد يقل عن دينار، لذلك يُحفظ حتى ثلاث مراتب عشرية؛ القيم تُقرَّب إلى دينار كامل، والعمولات تدخل في الكلفة.", "A share can cost less than one dinar, so prices keep up to three decimals; values round to whole dinars, and fees go into cost.")}</div>'''
    return head + body + nav(lang, "inv", collapsed=True)


def upcoming(lang):
    """Expected items sit above a gold Now divider in mist; recorded history continues below it."""
    rtl = lang == "ar"
    items = [("Repeat", "قسط السيارة", "Car loan instalment", "بعد 10 أيام، 25 كانون الأول، متكرر", "in 10 days, 25 Dec, recurring", -650_000, "IQD", False),
             ("Briefcase", "أجور تشرين الثاني", "November wages", "متوقَّع نحو 5 كانون الثاني، غير مؤكد", "expected about 5 Jan, not certain", 175_000, "USD", True)]
    rows = "".join(f'<div class="line" style="min-height:54px;opacity:.9">{icon(ic, 20, "var(--elec)", rtl=rtl)}<div style="flex:1;min-width:0"><div class="t" style="color:var(--ink2)">{T(lang, ar, en)}</div><div class="s">{T(lang, sar, sen)}</div></div>'
                   f'<div class="amt" style="color:var(--elec)">{money(amt, ccy, lang, signed=True)}</div></div>' for ic, ar, en, sar, sen, amt, ccy, unc in items)
    return (f'<div style="padding:12px 20px 2px;font:500 12.5px Readex;color:var(--elec)">{T(lang, "القادم", "Coming up")}</div>'
            f'<div style="margin:0 12px;border-radius:14px;background:repeating-linear-gradient(90deg,rgba(94,155,255,.05) 0 2px,transparent 2px 6px)">{rows}</div>'
            f'<div class="row" style="padding:8px 20px 0;gap:8px"><span style="width:8px;height:8px;border-radius:4px;background:var(--gold2);box-shadow:0 0 8px var(--gold)"></span>'
            f'<span style="font:500 12px Readex;color:var(--gold)">{T(lang, "الآن", "Now")}</span><span style="flex:1;height:1.5px;background:linear-gradient(90deg,var(--gold),rgba(217,182,112,.2))"></span>'
            f'<span style="font:500 12px Saira;color:var(--ink2)" dir="ltr">{num(D.LIQUID)}</span></div>')


def activity(lang):
    rtl = lang == "ar"
    groups = [
        (T(lang, "اليوم", "Today"), [("Cart", "سوبرماركت", "Supermarket", "طعام، السيولة النقدية", "Food, Cash liquidity", -42_000, "IQD", ""),
                                    ("GasPump", "وقود", "Fuel", "نقل، المحفظة الإلكترونية", "Transport, E-wallet", -25_000, "IQD", "")]),
        (T(lang, "أمس", "Yesterday"), [("Transfer", "من حساب الراتب إلى السيولة النقدية", "Salary account to cash", "تحويل بين حساباتك", "between your accounts", 500_000, "IQD", "move"),
                                      ("Timer", "10 ساعات عمل", "10 work hours", "لك ولم تستلمه", "yours, not received", 25_000, "USD", "owed"),
                                      ("Receipt", "فحص طبي دوري", "Periodic medical check", "مصروف عمل يُسترد", "reimbursable work expense", -75_000, "IQD", "")]),
        (T(lang, "5 كانون الأول", "5 Dec"), [("Briefcase", "أجور تشرين الأول", "October wages", "1,750.00 $ استُلمت بسعر 1,310، إلى حساب الراتب", "USD 1,750.00 received at 1,310, into Salary account", 2_292_500, "IQD", "in")]),
    ]
    out = ""
    for g, items in groups:
        out += f'<div style="padding:14px 20px 4px;font:500 12.5px Readex;color:var(--ink3)">{g}</div>'
        for ic, ar, en, sar, sen, amt, ccy, k in items:
            col = {"": "var(--ink)", "move": "var(--ink2)", "owed": "var(--elec)", "in": "var(--teal)"}[k]
            out += f'<div class="line" style="min-height:58px">{icon(ic, 21, "var(--ink2)", rtl=rtl)}<div style="flex:1;min-width:0"><div class="t">{T(lang, ar, en)}</div><div class="s">{T(lang, sar, sen)}</div></div><div class="amt" style="color:{col}">{money(amt, ccy, lang, signed=k != "move")}</div></div>'
    flt = [T(lang, "الكل", "All"), T(lang, "إنفاق", "Spending"), T(lang, "دخل", "Income"), T(lang, "تحويلات", "Transfers"), T(lang, "عمل", "Work")]
    return f'''{status()}{topbar(lang, title=None, actions=("search",))}
<div class="title">{T(lang, "النشاط", "Activity")}</div>
<div style="margin:8px 16px 0;height:44px;border-radius:22px;background:rgba(255,255,255,.05);display:flex;align-items:center;gap:10px;padding:0 14px;color:var(--ink3);font:400 14px Readex">{icon("Search", 18)}{T(lang, "ابحث عن مبلغ، ملاحظة، أو فئة", "Search an amount, note or category")}</div>
<div class="chips" style="padding-top:10px">{"".join(f'<span class="chip {"on" if i == 0 else ""}">{t}</span>' for i, t in enumerate(flt))}</div>
<div class="row" style="padding:10px 20px 0;gap:8px"><span class="chip" style="height:30px">{icon("Calendar", 15)}{T(lang, "كانون الأول", "December")}</span><span class="chip" style="height:30px">{icon("Wallet", 15)}{T(lang, "كل الحسابات", "All accounts")}</span>
<span class="chip" style="height:30px">{T(lang, "د.ع و $", "IQD and USD")}</span></div>
<div style="padding:12px 20px 0;font:400 12.5px Readex;color:var(--ink3)">{T(lang, "كانون الأول: أنفقت", "December: spent")} {money(1_285_000, "IQD", lang)}{T(lang, "، ", ", ")}{T(lang, "استلمت", "received")} {money(2_292_500, "IQD", lang)}</div>
{upcoming(lang)}{out}{nav(lang, "act")}'''


def library(lang):
    rtl = lang == "ar"
    cats = [T(lang, "المال والاستثمار", "Money and investing"), T(lang, "الإدارة والانضباط", "Discipline"), T(lang, "الصدقة والعطاء", "Charity and giving"), T(lang, "القناعة والتوكل والرزق", "Contentment, trust, provision")]
    items = [
        ('«القَنَاعَةُ مَالٌ لاَ يَنْفَدُ»', '"Contentment is wealth that does not run out."', "رواية", "Narration", "نهج البلاغة، الحكمة 57 (ترقيم صبحي الصالح)", "Nahj al-Balagha, Saying 57 (Subhi al-Salih numbering)", "قيد التحقق المزدوج", "pending second check", "gold"),
        ('﴿وَالَّذِينَ إِذَا أَنفَقُوا لَمْ يُسْرِفُوا وَلَمْ يَقْتُرُوا وَكَانَ بَيْنَ ذَٰلِكَ قَوَامًا﴾', '"those who, when they spend, are neither extravagant nor parsimonious…"', "آية قرآنية", "Qur'an", "سورة الفرقان: 67", "Qur'an 25:67", "", "", "gold"),
        ("اكتب المصروف يوم يحدث؛ الذاكرة تنسى الصغير، والصغير يتراكم.", "Write an expense down the day it happens; memory forgets the small ones, and small ones add up.", "عبارة تحريرية", "Editorial", "من فريق التطبيق", "by the app team", "", "", ""),
    ]
    cards = ""
    for txt_ar, txt_en, lab_ar, lab_en, src_ar, src_en, st_ar, st_en, c in items:
        cards += (f'<div class="panel" style="padding:14px 16px"><div style="font:400 {17 if lang == "ar" else 15}px/1.85 Readex">{T(lang, txt_ar, txt_en)}</div>'
                  f'<div class="row" style="gap:8px;margin-top:8px;flex-wrap:wrap"><span class="tag {c}">{T(lang, lab_ar, lab_en)}</span><span style="font:400 12px Readex;color:var(--ink3)">{T(lang, src_ar, src_en)}</span>'
                  f'{"<span class=" + chr(34) + "tag elec" + chr(34) + ">" + T(lang, st_ar, st_en) + "</span>" if st_ar else ""}<span class="sp"></span>{icon("Sparkle", 18, "var(--ink2)")}</div></div>')
    return f'''{status()}{topbar(lang, title=T(lang, "مكتبة العبارات", "Statement library"), back=True, actions=("search",))}
<div style="padding:4px 20px 0;font:400 13px Readex;color:var(--ink2)">{T(lang, "عبارة اليوم", "Today's statement")}</div>
<div class="panel" style="padding:18px 18px 14px;background:linear-gradient(160deg,rgba(217,182,112,.10),rgba(13,17,25,.7))">
<div style="font:400 {19 if lang == "ar" else 16}px/1.9 Readex">{T(lang, '﴿وَمَا مِن دَابَّةٍ فِي الْأَرْضِ إِلَّا عَلَى اللَّهِ رِزْقُهَا﴾', '"And there is no animal in the earth but on Allah is the sustenance of it…"')}</div>
<div class="row" style="gap:8px;margin-top:10px"><span class="tag gold">{T(lang, "آية قرآنية", "Qur'an")}</span><span style="font:400 12px Readex;color:var(--ink3)">{T(lang, "سورة هود: 6", "Qur'an 11:6, translation to be licensed")}</span><span class="sp"></span>{icon("Sparkle", 20, "var(--gold)")}</div></div>
<div class="chips" style="padding-top:8px;flex-wrap:wrap;row-gap:8px">{"".join(f'<span class="chip {"on" if i == 3 else ""}">{t}</span>' for i, t in enumerate(cats))}<span class="chip">{icon("Sparkle", 14)}{T(lang, "المفضلة", "Favourites")}</span></div>
<div style="height:6px"></div>{cards}
<div style="padding:6px 20px;font:400 11.5px/1.6 Readex;color:var(--ink3)">{T(lang, "كل نص يحمل تصنيفه: آية، رواية بنصّها، معنى رواية، أو عبارة تحريرية. لا يُنسب قول إلى أهل البيت (ع) دون مصدر موثّق.", "Every text carries its label: verse, narration (quoted), narration (paraphrase) or editorial. Nothing is attributed to the Ahl al-Bayt without a verified source.")}</div>'''


def settings(lang):
    rtl = lang == "ar"
    sw = lambda on: f'<span style="width:44px;height:26px;border-radius:13px;background:{"var(--teal)" if on else "rgba(255,255,255,.10)"};position:relative;display:inline-block;box-shadow:inset 0 0 0 1px {"transparent" if on else "var(--ink3)"}"><span style="position:absolute;top:3px;{"inset-inline-end" if on else "inset-inline-start"}:3px;width:20px;height:20px;border-radius:10px;background:{"#05070C" if on else "var(--ink2)"}"></span></span>'
    row = lambda ic, t, s, right: f'<div class="line">{icon(ic, 21, "var(--ink2)", rtl=rtl)}<div style="flex:1"><div class="t">{t}</div>{f"<div class=s>{s}</div>" if s else ""}</div>{right}</div>'
    stat = lambda ic, t, st: f'<div class="row" style="gap:12px;padding:8px 0">{icon(ic, 18, "var(--ink2)")}<span style="flex:1;font:400 14px Readex">{t}</span><span style="font:400 12.5px Readex;color:var(--ink3)">{st}</span></div>'
    return f'''{status()}{topbar(lang, title=T(lang, "الإعدادات", "Settings"), back=True, actions=())}
<div class="h2" style="padding-top:6px">{T(lang, "العرض", "Display")}</div>
{row("Globe", T(lang, "اللغة", "Language"), "", '<span class="radio on"><i></i>العربية</span><span style="width:14px"></span><span class="radio"><i></i>English</span>' if rtl else '<span class="radio"><i></i>العربية</span><span style="width:14px"></span><span class="radio on"><i></i>English</span>')}
{row("Currency", T(lang, "عملة العرض للمجاميع", "Display currency for totals"), T(lang, "السجلات تبقى بعملتها الأصلية", "records keep their own currency"), '<span class="radio on"><i></i>' + T(lang, "د.ع", "IQD") + '</span><span style="width:14px"></span><span class="radio"><i></i>$</span>')}
{row("Wording", T(lang, "مصطلحات محاسبية دقيقة", "Precise accounting terms"), T(lang, "تظهر القيود والرموز", "shows entries and codes"), sw(False))}
<div class="h2">{T(lang, "الأمان والخصوصية", "Security and privacy")}</div>
<div class="panel" style="padding:6px 16px">{stat("Lock", T(lang, "البيانات مشفّرة على هذا الهاتف", "Data encrypted on this phone"), T(lang, "دائماً", "Always"))}{stat("Globe", T(lang, "لا وصول إلى الإنترنت", "No internet access"), T(lang, "دائماً", "Always"))}{stat("Archive", T(lang, "آخر نسخة احتياطية", "Last backup"), T(lang, "قبل 3 أيام", "3 days ago"))}</div>
{row("Key", T(lang, "قفل التطبيق", "App lock"), T(lang, "اختياري: رمز من 6 أرقام عند الفتح", "optional: a 6-digit PIN at launch"), sw(False))}
{row("EyeOff", T(lang, "منع لقطات الشاشة", "Block screenshots"), T(lang, "متوقف: يمكنك التقاط الشاشة ومشاركتها", "off: you can take and share screenshots"), sw(False))}
{row("Eye", T(lang, "إخفاء المبالغ عند الفتح", "Hide amounts at launch"), "", sw(False))}
<div class="h2">{T(lang, "أخرى", "More")}</div>
{row("Archive", T(lang, "النسخ الاحتياطي والاستعادة", "Backup and restore"), T(lang, "ملف مشفّر بست كلمات", "an encrypted file, six words"), icon("ChevronForward", 18, "var(--ink3)", rtl=rtl))}
{row("Info", T(lang, "حول CASH FLOW", "About CASH FLOW"), T(lang, "الإصدار 2.0، الرخص", "version 2.0, licences"), icon("ChevronForward", 18, "var(--ink3)", rtl=rtl))}'''


def nav_states(lang):
    """Four states of the bottom-centre navigation on one page."""
    from screens_home import home
    base = home(lang)
    # 1 resting (home), 2 long-press hub, 3 tools sheet, 4 fallback bar at large font
    lp = base.replace(nav(lang, "home"), "") + '<div class="dim"></div>' + nav(lang, "home", scrim=False)
    import math
    opts = [("ArrowIn", T(lang, "أضف مالاً", "Add money"), -60), ("Transfer", T(lang, "تحويل", "Transfer"), -20), ("ArrowOut", T(lang, "مصروف", "Spend"), 20), ("Timer", T(lang, "ساعات", "Hours"), 60)]
    for ic, t, a in opts:
        x = 206 + 130 * math.sin(math.radians(a)) * (-1 if lang == "ar" else 1); y = 826 - 130 * math.cos(math.radians(a)) - 40
        lp += f'<div style="position:absolute;left:{x - 34:.0f}px;top:{y - 30:.0f}px;width:68px;display:flex;flex-direction:column;align-items:center;gap:4px"><div style="width:50px;height:50px;border-radius:25px;background:#1B2231;box-shadow:inset 0 0 0 1px rgba(217,182,112,.5);display:grid;place-items:center">{icon(ic, 22, "var(--gold2)")}</div><span style="font:500 11.5px Readex">{t}</span></div>'
    tools = [("Timer", "العمل والأجور", "Work and wages"), ("Receipt", "مصاريف تُسترد", "Reimbursements"), ("Pie", "التقارير", "Reports"), ("Sparkle", "مكتبة العبارات", "Statements"), ("Archive", "النسخ الاحتياطي", "Backup"), ("Settings", "الإعدادات", "Settings"), ("Wallet", "كل الحسابات", "All accounts"), ("Currency", "العملات والأسعار", "Currencies")]
    tg = "".join(f'<div style="display:flex;flex-direction:column;align-items:center;gap:6px;padding:12px 0"><div style="width:48px;height:48px;border-radius:16px;background:rgba(255,255,255,.05);display:grid;place-items:center">{icon(ic, 22)}</div><span style="font:400 12px Readex;color:var(--ink2);text-align:center">{T(lang, a, b)}</span></div>' for ic, a, b in tools)
    sheet = base + f'<div class="dim"></div><div class="sheet" style="height:330px;padding:16px 12px"><div style="font:500 16px Readex;padding:0 8px 6px">{T(lang, "الأدوات", "Tools")}</div><div style="display:grid;grid-template-columns:repeat(4,1fr)">{tg}</div></div>'
    bar_items = [("ChartUp", "الاستثمار", "Investing"), ("Activity", "النشاط", "Activity"), ("Home", "الرئيسية", "Home"), ("Sun", "التوقعات", "Forecast"), ("Planning", "التخطيط", "Planning")]
    bi = "".join(f'<div style="flex:1;display:flex;flex-direction:column;align-items:center;gap:3px;color:{"var(--ink)" if i == 2 else "var(--ink2)"}">{icon(ic, 26)}<span style="font:{"600" if i == 2 else "400"} 14px Readex">{T(lang, a, b)}</span></div>' for i, (ic, a, b) in enumerate(bar_items))
    fab_x = 60 if lang == "ar" else 352
    fallback = base.replace(nav(lang, "home"), "") + f'<div style="position:absolute;left:0;right:0;bottom:0;height:96px;background:#0B0F17;border-top:1px solid var(--hair);display:flex;align-items:center;padding:0 6px 18px">{bi}</div>{hub(fab_x, 740, 60)}'
    return [(base, lang, T(lang, "1. الوضع العادي", "1. Resting")), (lp, lang, T(lang, "2. ضغطة مطوّلة على الزر الذهبي", "2. Long-press the hub")),
            (sheet, lang, T(lang, "3. السحب للأعلى: الأدوات", "3. Swipe up: Tools")), (fallback, lang, T(lang, "4. البديل التلقائي مع الخط الكبير", "4. Automatic fallback at large font"))]


def build():
    return {
        "06-planning": page([(planning("ar"), "ar", "التخطيط"), (planning("en"), "en", "Planning (English)")], "Planning: limits with today marker, planned purchases linked to Forecast, goals and savings."),
        "07-forecast": page([(forecast("ar"), "ar", "التوقعات"), (forecast("en"), "en", "Forecast (English)")],
                            "Forecast: recorded vs expected, conservative–optimistic band, floor, warning with a fix, scenario table, sources and confidence."),
        "08-scenario": page([(scenario("ar"), "ar", "ماذا لو؟ محاكاة"), (scenario("en"), "en", "What if? (English)")], "Scenario simulation: stackable what-if chips; the base plan never changes; results as numbers."),
        "09-investments": page([(investments("ar"), "ar", "الاستثمار"), (investments("en"), "en", "Investing (English)")], "Investments: every asset class with cost, value, unrealised gain, and the date/source of each value."),
        "10-isx": page([(isx("ar", 0), "ar", "سوق العراق: السوق"), (isx("ar", 1), "ar", "سوق العراق: أسهمي"), (isx("en", 1), "en", "ISX: My stocks (English)")], "Iraq Stock Exchange: bundled company list, your prices, import of the official bulletin; My stocks with cost, value, dividends, bonus issues."),
        "11-activity": page([(activity("ar"), "ar", "النشاط"), (activity("en"), "en", "Activity (English)")], "Activity: search, type/account/currency/date filters, date groups, plain rows."),
        "12-library": page([(library("ar"), "ar", "مكتبة العبارات"), (library("en"), "en", "Statement library (English)")], "Statement library: daily statement, four categories, favourites, labels and sources on every text."),
        "13-settings": page([(settings("ar"), "ar", "الإعدادات والأمان"), (settings("en"), "en", "Settings (English)")], "Settings: language, display currency, plain terms; security read-out; app lock off by default; screenshots allowed by default."),
        "14-navigation": page(nav_states("ar"), "Navigation: bottom-centre arc of five destinations around the gold Quick Add hub; long-press quick types; Tools sheet; automatic standard bar at large font sizes."),
    }
