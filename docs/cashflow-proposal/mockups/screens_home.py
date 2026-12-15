"""Home screens (design proposal mockups)."""
from kit import *  # noqa
import data as D


def reading(lang, compact=False):
    rtl = lang == "ar"
    usd = D.LIQUID_USD_PART
    comp = T(lang,
             f'{money(D.LIQUID_IQD_PART, "IQD", lang)} و{money(usd, "USD", lang)} بسعرك {num(D.RATE)} د.ع للدولار، 14 كانون الأول',
             f'{money(D.LIQUID_IQD_PART, "IQD", lang)} and {money(usd, "USD", lang)} at your rate {num(D.RATE)} IQD per USD, 14 Dec')
    excl = T(lang, f'لا يشمل {money(D.OWED_TO_YOU, "IQD", lang, ccls="")} لك ولم تستلمه: أجور، تعويضات، دين', f'Excludes {money(D.OWED_TO_YOU, "IQD", lang, ccls="")} yours, not received: wages, refunds, a loan')
    due = 4_175_000
    after = T(lang, f'بعد مستحقات 30 يوماً ({num(due)}) يبقى {money(D.LIQUID - due, "IQD", lang)}', f'After the next 30 days of bills ({num(due)}): {money(D.LIQUID - due, "IQD", lang)}')
    return f'''<div style="padding:4px 20px 0">
  <div class="row" style="gap:10px"><span style="font:400 14px Readex;color:var(--ink2)">{T(lang, "السيولة المتاحة", "Available to spend")}</span><span class="sp"></span>
    <span class="radio on" style="font-size:12.5px"><i style="width:15px;height:15px"></i>{T(lang, "د.ع", "IQD")}</span><span class="radio" style="font-size:12.5px;margin-inline-start:10px"><i style="width:15px;height:15px"></i>$</span></div>
  <div style="margin-top:2px">{money(D.LIQUID, "IQD", lang, size=46, cls="", ccls="cur").replace('class="fig "', 'class="fig" style="font-weight:300;font-size:46px;line-height:1.15"')}</div>
  <div style="font:400 12.5px/1.6 Readex;color:var(--ink3)">{comp}</div>
  <div style="font:400 13px/1.6 Readex;color:var(--ink2)">{after}</div>
  <div class="row" style="gap:6px;margin-top:4px;font:400 12.5px Readex;color:var(--elec)">
    <span style="width:12px;height:12px;border-radius:6px;border:1.5px dashed var(--elec);display:inline-block"></span>{excl}<span>{"‹" if rtl else "›"}</span></div>
</div>'''


def tiers(lang):
    cols = [
        (T(lang, "متاح الآن", "Available now"), D.LIQUID, "var(--teal)", "solid"),
        (T(lang, "لك ولم يُستلم", "Owed to you"), D.OWED_TO_YOU, "var(--elec)", "dashed"),
        (T(lang, "طويل الأجل", "Long-term"), D.LONG_TERM, "var(--stone)", "band"),
        (T(lang, "عليك", "You owe"), -D.OWE, "var(--slate)", "hatch"),
    ]
    cells = ""
    for lab, v, c, kind in cols:
        mark = {"solid": f"background:{c}", "dashed": f"border:1.5px dashed {c}", "band": f"background:{c};opacity:.6", "hatch": f"background:repeating-linear-gradient(45deg,{c} 0 2px,transparent 2px 4px)"}[kind]
        cells += (f'<div style="flex:1;min-width:0"><div class="row" style="gap:5px;font:400 11px Readex;color:var(--ink2);white-space:nowrap">'
                  f'<span style="width:9px;height:9px;border-radius:5px;display:inline-block;{mark}"></span>{lab}</div>'
                  f'<div class="fig" style="font:500 13.5px Saira;margin-top:3px" dir="ltr">{num(v)}</div></div>')
    net = T(lang, f'الصافي {money(D.NET, "IQD", lang)}', f'Net worth {money(D.NET, "IQD", lang)}')
    return f'''<div class="panel" style="padding:12px 14px 10px">
  <div class="row" style="gap:10px">{cells}</div>
  <div class="row" style="margin-top:9px;padding-top:9px;border-top:1px solid var(--hair);font:500 13.5px Readex;gap:8px">
    <span>{net}</span><span class="tag">{T(lang, "يشمل تقديرات", "includes estimates")}</span><span class="sp"></span><span style="color:var(--ink3);font-size:12px">{T(lang, "بالدينار", "in IQD")}</span></div>
</div>'''


def alert(lang):
    rtl = lang == "ar"
    txt = T(lang, f'إن تأخر الأجر 20 يوماً قد تنخفض سيولتك عن حدّك {money(D.FLOOR, "IQD", lang)} في 15 كانون الثاني',
            f'If wages are 20 days late, liquidity may fall below your {money(D.FLOOR, "IQD", lang)} floor on 15 Jan')
    return f'''<div class="row" style="margin:10px 16px 0;gap:10px;padding:10px 12px;border-radius:16px;background:rgba(255,110,122,.07);box-shadow:inset 0 0 0 1px rgba(255,110,122,.22)">
  <span style="color:var(--coral);font:600 15px Readex">△</span><span style="font:400 12.5px/1.5 Readex;color:var(--ink)">{txt}</span>
  <span style="color:var(--ink2)">{"‹" if rtl else "›"}</span></div>'''


def home(lang):
    lv = [a for a in D.ACCOUNTS]
    mx = max(D.to_iqd(a["bal"], a["ccy"]) for a in lv)
    pools = "".join(pool(lang, a, D.to_iqd(a["bal"], a["ccy"]) / mx) for a in lv) + pool(lang, None, 0, add=True)
    legend = T(lang, "الارتفاع هو سيولتك. المضيء مسجَّل، والضباب متوقَّع.", "Height is your liquidity. Lit is recorded, mist is expected.")
    # The gold Now line continues from the bead down to the Quick Add hub, behind every panel.
    nowline = '<div style="position:absolute;left:205.2px;top:300px;height:500px;width:1.6px;background:linear-gradient(180deg,rgba(244,223,168,.6),rgba(217,182,112,.3));z-index:-1"></div>'
    return f'''{status()}{topbar(lang)}{reading(lang)}{nowline}
<div style="margin-top:2px;position:relative">{river(lang, h=124, past_days=31, fut_days=31, values=True)}</div>
<div class="row" style="justify-content:space-between;padding:8px 10px 0">{pools}</div>
{tiers(lang)}{alert(lang)}{nav(lang, "home")}'''


def home_more(lang):
    """Home scrolled: compact reading, coming up, recent activity, today's statement."""
    rtl = lang == "ar"
    head = f'''<div class="row" style="padding:6px 20px 10px;gap:10px;border-bottom:1px solid var(--hair)">
  {logo_mark(22)}<span style="font:400 13px Readex;color:var(--ink2)">{T(lang, "السيولة المتاحة", "Available to spend")}</span>
  <span class="sp"></span>{money(D.LIQUID, "IQD", lang, size=18)}</div>'''
    up = [
        ("25 كانون الأول", "25 Dec", "قسط السيارة", "Car loan instalment", -650_000, "IQD", "حساب الراتب", "Salary account", None),
        ("1 كانون الثاني", "1 Jan", "الإيجار واشتراك المولدة", "Rent and generator", -525_000, "IQD", "السيولة النقدية", "Cash liquidity", None),
        ("5 كانون الثاني", "5 Jan", "أجور تشرين الثاني", "November wages", 175_000, "USD", "متوقع، غير مؤكد", "expected, not certain", "elec"),
        ("10 كانون الثاني", "10 Jan", "رسوم المدرسة", "School fees", -3_000_000, "IQD", "حساب الراتب", "Salary account", None),
    ]
    rows = ""
    for dar, den, tar, ten, amt, ccy, sar, sen, tag in up:
        mark = f'<span style="width:10px;height:10px;border-radius:5px;border:1.5px dashed var(--elec)"></span>' if tag else '<span style="width:10px;height:10px;border-radius:5px;background:var(--stone);opacity:.7"></span>'
        rows += f'''<div class="line" style="min-height:56px">{mark}<div style="flex:1"><div class="t">{T(lang, tar, ten)}</div><div class="s">{T(lang, dar, den)}، {T(lang, sar, sen)}</div></div>
<div class="amt" style="color:{"var(--elec)" if tag else "var(--ink)"}">{money(amt, ccy, lang, signed=True)}</div></div>'''
    acts = [
        ("Cart", "سوبرماركت", "Supermarket", "طعام، السيولة النقدية", "Food, Cash liquidity", -42_000, "IQD"),
        ("Timer", "10 ساعات عمل، 14 كانون الأول", "10 work hours, 14 Dec", "لك ولم تستلمه، 25 $ للساعة", "yours, not received; USD 25 per hour", 25_000, "USD"),
        ("Transfer", "من حساب الراتب إلى السيولة", "Salary account to cash", "تحويل بين حساباتك", "between your accounts", 500_000, "IQD"),
    ]
    arows = ""
    for ic, tar, ten, sar, sen, amt, ccy in acts:
        col = "var(--elec)" if ic == "Timer" else ("var(--ink2)" if ic == "Transfer" else "var(--ink)")
        arows += f'''<div class="line" style="min-height:58px">{icon(ic, 22, "var(--ink2)", rtl=rtl)}<div style="flex:1"><div class="t">{T(lang, tar, ten)}</div><div class="s">{T(lang, sar, sen)}</div></div>
<div class="amt" style="color:{col}">{money(amt, ccy, lang, signed=ic not in ("Transfer",))}</div></div>'''
    quote = T(lang, f'''<div style="font:400 17px/1.9 Readex">﴿وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ﴾</div>
<div class="row" style="gap:8px;margin-top:6px"><span class="tag gold">آية قرآنية</span><span style="font:400 12px Readex;color:var(--ink3)">سورة الطلاق: 2–3</span><span class="sp"></span>{icon("Sparkle", 18, "var(--ink2)")}</div>''',
              f'''<div style="font:400 15px/1.7 Readex">"…whoever is careful of (his duty to) Allah, He will make for him an outlet, and give him sustenance from whence he thinks not…"</div>
<div class="row" style="gap:8px;margin-top:6px"><span class="tag gold">Qur'an</span><span style="font:400 12px Readex;color:var(--ink3)">65:2–3, tr. placeholder</span><span class="sp"></span>{icon("Sparkle", 18, "var(--ink2)")}</div>''')
    return f'''{status()}{head}
<div class="h2">{T(lang, "القادم خلال 30 يوماً", "Next 30 days")}<span class="act">{T(lang, "التوقعات", "Forecast")}</span></div>{rows}
<div class="h2">{T(lang, "آخر الحركات", "Recent activity")}<span class="act">{T(lang, "الكل", "All")}</span></div>{arows}
<div class="h2">{T(lang, "عبارة اليوم", "Today's statement")}</div><div class="panel" style="padding:14px 16px">{quote}</div>
{nav(lang, "home", collapsed=True)}'''


def build():
    return {
        "01-home": page([(home("ar"), "ar", "الرئيسية"), (home("en"), "en", "Home (English)"), (home_more("ar"), "ar", "الرئيسية بعد التمرير")],
                        "Home: liquidity river, Now bead, account pools, wealth tiers, conditional alert; scrolled: coming up, activity, statement."),
    }
