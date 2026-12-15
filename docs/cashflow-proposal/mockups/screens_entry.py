"""Quick Add, accounts, work hours, multi-currency wage receipt (design proposal mockups)."""
from kit import *  # noqa
import data as D


def keypad(lang, dec=False):
    keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9", "000" if not dec else ".", "0", "<"]
    cells = ""
    for k in keys:
        inner = icon("Backspace", 24, "var(--ink2)", rtl=False) if k == "<" else f'<span class="fig" style="font:400 25px Saira">{k}</span>'
        bg = "transparent" if k in ("<", "000", ".") else "rgba(255,255,255,.045)"
        cells += f'<div style="height:52px;border-radius:16px;background:{bg};display:grid;place-items:center">{inner}</div>'
    return f'<div dir="ltr" style="display:grid;grid-template-columns:repeat(3,1fr);gap:8px;padding:0 16px">{cells}</div>'


def seg(items, on):
    return '<div class="row" style="gap:18px;padding:0 20px">' + "".join(
        f'<span class="radio {"on" if i == on else ""}"><i></i>{t}</span>' for i, t in enumerate(items)) + "</div>"


def quick_add(lang, mode="spend", ccy="IQD"):
    rtl = lang == "ar"
    types = [T(lang, "مصروف", "Spend"), T(lang, "دخل", "Income"), T(lang, "تحويل", "Transfer"), T(lang, "ساعات عمل", "Work hours")]
    amt = "25,000" if ccy == "IQD" else "75.50"
    usd = ccy == "USD"
    sym = (T(lang, "د.ع", "IQD") if ccy == "IQD" else T(lang, "$", "USD"))
    accs = [("cash", "السيولة النقدية", "Cash liquidity", not usd), ("usd", "نقد بالدولار", "US dollar cash", usd), ("bank", "حساب الراتب", "Salary account", False), ("wallet", "المحفظة", "E-wallet", False)]
    acc_html = "".join(f'<span class="chip {"on" if on else ""}">{icon({"cash": "Money", "usd": "Money", "bank": "Bank", "wallet": "Wallet"}[k], 16, "currentColor")}{T(lang, ar, en)}</span>' for k, ar, en, on in accs)
    cats = [("Cart", "طعام", "Food", True), ("GasPump", "نقل", "Transport", False), ("ForkKnife", "مطاعم", "Restaurants", False), ("HouseLine", "سكن", "Housing", False),
            ("Heartbeat", "صحة", "Health", False), ("HandHeart", "الأسرة", "Family", False), ("Lightbulb", "خدمات", "Utilities", False), ("Dots", "فئات أخرى", "Others", False)]
    cat_html = "".join(
        f'<div style="display:flex;flex-direction:column;align-items:center;gap:5px;padding:8px 0;border-radius:16px;{"background:rgba(56,215,201,.10);box-shadow:inset 0 0 0 1px rgba(56,215,201,.5)" if on else ""}">'
        f'{icon(ic, 24, "var(--ink)" if on else "var(--ink2)", rtl=rtl)}<span style="font:400 11.5px Readex;color:{"var(--ink)" if on else "var(--ink2)"}">{T(lang, ar, en)}</span></div>'
        for ic, ar, en, on in cats)
    left = (D.ACCOUNTS[2]["bal"] - 7_550) if usd else (D.ACCOUNTS[0]["bal"] - 25_000)
    return f'''{status()}
<div class="row" style="padding:6px 12px 0;gap:4px"><div class="iconbtn">{icon("Close", 22)}</div><span class="sp"></span>
<span style="font:400 12px Readex;color:var(--ink3)">{T(lang, "اسحب للأسفل للإغلاق", "Swipe down to close")}</span><span class="sp"></span><div style="width:40px"></div></div>
<div style="padding:6px 0 4px">{seg(types, 0)}</div>
<div style="padding:16px 20px 0" class="row"><span style="font:400 14px Readex;color:var(--ink2)">{T(lang, "كم صرفت؟", "How much did you spend?")}</span></div>
<div class="row" style="padding:2px 20px 0;gap:10px;align-items:baseline"><bdi dir="ltr" class="fig" style="font:300 56px Saira;color:var(--ink)">{amt}<span style="display:inline-block;width:2px;height:44px;background:var(--gold);margin-inline-start:4px;vertical-align:-6px"></span></bdi>
<span style="font:400 18px Readex;color:var(--ink3)">{sym}</span></div>
<div class="row" style="padding:6px 20px 0;gap:16px"><span class="radio {"on" if ccy == "IQD" else ""}"><i></i>{T(lang, "د.ع", "IQD")}</span><span class="radio {"on" if ccy == "USD" else ""}"><i></i>{T(lang, "دولار $", "USD")}</span>
<span class="sp"></span><span style="font:400 12px Readex;color:var(--ink3)">{T(lang, "يبقى في الحساب", "Left in account")} {money(left, "USD" if usd else "IQD", lang)}</span></div>
<div style="padding:14px 0 0"><div class="chips">{acc_html}</div></div>
<div style="display:grid;grid-template-columns:repeat(4,1fr);gap:6px;padding:12px 14px 0">{cat_html}</div>
<div class="row" style="padding:10px 20px 0;gap:8px"><span class="chip">{icon("Calendar", 16)}{T(lang, "اليوم", "Today")}</span><span class="chip">{icon("Note", 16)}{T(lang, "ملاحظة", "Note")}</span><span class="chip">{icon("Receipt", 16)}{T(lang, "إيصال", "Receipt")}</span></div>
<div style="position:absolute;left:0;right:0;bottom:22px">{keypad(lang, dec=usd)}<div style="padding:12px 16px 0"><div class="btn-gold">{T(lang, "سجّل 25,000 د.ع على الطعام", "Save USD 75.50 on Food" if usd else "Save IQD 25,000 on Food")}</div></div></div>'''


def account_detail(lang):
    rtl = lang == "ar"
    a = D.ACCOUNTS[1]
    rows = ""
    tx = [("اليوم", "Today", "سوبرماركت", "Supermarket", -42_000), ("أمس", "Yesterday", "تحويل إلى السيولة النقدية", "Transfer to cash liquidity", -500_000),
          ("5 كانون الأول", "5 Dec", "أجور تشرين الأول، 1,750.00 $ بسعر 1,310", "October wages, USD 1,750.00 at 1,310", 2_292_500), ("1 كانون الأول", "1 Dec", "الإيجار", "Rent", -450_000)]
    for dar, den, tar, ten, amt in tx:
        rows += f'<div class="line" style="min-height:56px"><div style="flex:1"><div class="t">{T(lang, tar, ten)}</div><div class="s">{T(lang, dar, den)}</div></div><div class="amt" style="color:{"var(--teal)" if amt > 0 else "var(--ink)"}">{money(amt, "IQD", lang, signed=True)}</div></div>'
    act = lambda ic, t: f'<div style="flex:1;display:flex;flex-direction:column;align-items:center;gap:6px"><div style="width:52px;height:52px;border-radius:26px;background:rgba(255,255,255,.05);display:grid;place-items:center">{icon(ic, 22, "var(--ink)", rtl=rtl)}</div><span style="font:400 12px Readex;color:var(--ink2)">{t}</span></div>'
    return f'''{status()}{topbar(lang, title=T(lang, "حساب الراتب", "Salary account"), back=True, actions=("edit",))}
<div style="display:flex;flex-direction:column;align-items:center;padding:8px 0 4px">
<div style="width:132px;height:132px;border-radius:66px;position:relative;overflow:hidden;box-shadow:inset 0 0 0 2px rgba(56,215,201,.8),0 0 40px rgba(56,215,201,.15)">
<div style="position:absolute;left:0;right:0;bottom:0;height:96px;background:linear-gradient(180deg,rgba(56,215,201,.55),rgba(56,215,201,.10))"></div>
<div style="position:absolute;left:0;right:0;bottom:95px;height:2px;background:#7FEBE1"></div>
<div style="position:absolute;inset:0;display:grid;place-items:center">{icon("Bank", 34, "var(--ink)")}</div></div>
<div style="margin-top:12px">{money(a["bal"], "IQD", lang, size=34).replace('class="fig "', 'class="fig" style="font-weight:300;font-size:34px"')}</div>
<div style="font:400 12.5px Readex;color:var(--ink3)">{T(lang, "مصرف، دينار عراقي، يُحسب ضمن السيولة", "Bank, Iraqi dinar, counted as liquidity")}</div></div>
<div class="row" style="padding:14px 12px 4px">{act("ArrowIn", T(lang, "أضف مالاً", "Add money"))}{act("ArrowOut", T(lang, "اصرف", "Spend"))}{act("Transfer", T(lang, "حوّل", "Transfer"))}{act("Repeat", T(lang, "متكرر", "Recurring"))}</div>
<div class="h2">{T(lang, "السجل", "History")}<span class="act">{icon("Search", 18)}</span></div>{rows}
{nav(lang, "home", collapsed=True)}'''


def new_account(lang):
    rtl = lang == "ar"
    kinds = [("Money", "نقد", "Cash", True), ("Bank", "مصرف", "Bank", False), ("Wallet", "محفظة إلكترونية", "E-wallet", False), ("Card", "بطاقة ائتمان", "Credit card", False)]
    k = "".join(f'<span class="chip {"on" if on else ""}">{icon(ic, 16)}{T(lang, ar, en)}</span>' for ic, ar, en, on in kinds)
    sheet = f'''<div class="sheet" style="height:560px;padding:18px 0 0">
<div class="row" style="padding:0 20px"><span style="font:500 18px Readex">{T(lang, "حساب جديد", "New account")}</span><span class="sp"></span>{icon("Close", 22, "var(--ink2)")}</div>
<div style="padding:16px 20px 0;font:400 12.5px Readex;color:var(--ink2)">{T(lang, "الاسم", "Name")}</div>
<div style="margin:6px 20px 0;height:50px;border-radius:14px;background:rgba(255,255,255,.05);display:flex;align-items:center;padding:0 14px;font:400 16px Readex">{T(lang, "صندوق البيت", "Home cash box")}<span style="width:2px;height:22px;background:var(--gold);margin-inline-start:2px"></span></div>
<div style="padding:16px 20px 6px;font:400 12.5px Readex;color:var(--ink2)">{T(lang, "النوع", "Type")}</div><div class="chips" style="flex-wrap:wrap">{k}</div>
<div style="padding:16px 20px 8px;font:400 12.5px Readex;color:var(--ink2)">{T(lang, "العملة", "Currency")}</div>
<div class="row" style="gap:22px;padding:0 20px"><span class="radio on"><i></i>{T(lang, "دينار د.ع", "IQD")}</span><span class="radio"><i></i>{T(lang, "دولار $", "USD")}</span><span class="radio"><i></i>{T(lang, "أخرى…", "Other…")}</span></div>
<div style="padding:16px 20px 0;font:400 12.5px Readex;color:var(--ink2)">{T(lang, "كم فيه الآن؟", "How much is in it now?")}</div>
<div style="margin:6px 20px 0;height:50px;border-radius:14px;background:rgba(255,255,255,.05);display:flex;align-items:center;padding:0 14px;gap:8px"><bdi dir="ltr" class="fig" style="font:400 20px Saira">350,000</bdi><span class="cur">{T(lang, "د.ع", "IQD")}</span></div>
<div style="padding:10px 20px 0;font:400 12px Readex;color:var(--ink3)">{T(lang, "سيظهر حوضاً جديداً في الرئيسية فور الحفظ. خيارات متقدمة (رقم الحساب، لا يُحسب ضمن السيولة) لاحقاً من صفحة الحساب.", "It appears as a new pool on Home as soon as you save. Advanced options (account number, exclude from liquidity) later, from the account page.")}</div>
<div style="position:absolute;left:16px;right:16px;bottom:24px"><div class="btn-gold">{T(lang, "أضف الحساب", "Add account")}</div></div></div>'''
    return home_dim(lang) + sheet


def home_dim(lang):
    from screens_home import home
    return f'<div style="position:absolute;inset:0;filter:blur(1px)">{home(lang)}</div><div class="dim"></div>'


def work(lang, tab=0):
    rtl = lang == "ar"
    tabs = [T(lang, "الساعات والأجور", "Hours and wages"), T(lang, "مصاريف تُسترد", "Reimbursable expenses")]
    tb = "".join(f'<div style="flex:1;text-align:center;padding:10px 0;font:{"500" if i == tab else "400"} 14px Readex;color:{"var(--ink)" if i == tab else "var(--ink2)"};border-bottom:2px solid {"var(--ink)" if i == tab else "transparent"}">{t}</div>' for i, t in enumerate(tabs))
    head = f'''{status()}{topbar(lang, title=T(lang, "العمل", "Work"), back=True, actions=("plus",))}
<div class="row" style="padding:0 20px;gap:8px"><span class="chip on">{icon("Briefcase", 16)}{T(lang, "شركة الواحة للمقاولات", "Al-Waha Contracting")}</span><span class="chip">{T(lang, "كل الجهات", "All employers")}</span></div>
<div class="row" style="margin-top:10px;border-bottom:1px solid var(--hair)">{tb}</div>'''
    if tab == 0:
        sess = [("الأحد 14 كانون الأول", "Sun 14 Dec", 10, 25_000), ("الخميس 11 كانون الأول", "Thu 11 Dec", 8, 20_000), ("الأربعاء 10 كانون الأول", "Wed 10 Dec", 9.5, 23_750)]
        rows = "".join(f'<div class="line" style="min-height:54px">{icon("Timer", 20, "var(--ink2)")}<div style="flex:1"><div class="t">{T(lang, f"{h:g} ساعة", f"{h:g} hours")}</div><div class="s">{T(lang, dar, den)}، {T(lang, "25.00 $ للساعة", "USD 25.00 per hour")}</div></div><div class="amt elec">{money(int(v), "USD", lang, signed=True)}</div></div>' for dar, den, h, v in sess)
        body = f'''<div class="panel" style="padding:14px 16px;margin-top:14px">
<div style="font:400 12.5px Readex;color:var(--ink2)">{T(lang, "أجور لك ولم تستلمها", "Wages earned, not received")}</div>
<div class="row" style="gap:10px;margin-top:2px">{money(D.WAGE_OPEN_USD, "USD", lang, size=30).replace('class="fig "', 'class="fig elec" style="font-weight:300;font-size:30px"')}<span class="tag elec">{T(lang, "خارج السيولة", "not spendable yet")}</span></div>
<div style="font:400 12px/1.7 Readex;color:var(--ink3);margin-top:4px">{T(lang, "تشرين الثاني: 70 ساعة × 25.00 $ = 1,750.00 $، متوقَّع نحو 5 كانون الثاني", "November: 70 h × USD 25.00 = USD 1,750.00, expected about 5 Jan")}<br>{T(lang, "كانون الأول حتى الآن: 27.5 ساعة = 687.50 $", "December so far: 27.5 h = USD 687.50")}<br>{T(lang, "المجموع نحو 3,193,125 د.ع بسعرك 1,310", "Total about IQD 3,193,125 at your rate 1,310")}</div>
<div class="row" style="gap:10px;margin-top:12px"><div class="btn-q" style="flex:1;background:rgba(56,215,201,.12);color:var(--teal)">{icon("ArrowIn", 18, "var(--teal)")}{T(lang, "استلمت أجراً", "I received wages")}</div><div class="btn-q" style="flex:1">{icon("Timer", 18)}{T(lang, "سجّل ساعات", "Log hours")}</div></div></div>
<div class="h2">{T(lang, "هذا الشهر: 27.5 ساعة", "This month: 27.5 hours")}<span class="act">{T(lang, "التقويم", "Calendar")}</span></div>{rows}
<div style="padding:8px 20px;font:400 12px/1.6 Readex;color:var(--ink3)">{T(lang, "الأجر يُسجَّل لك حين تعمل، ولا يُعدّ سيولة حتى تستلمه. عند الاستلام يُغلق المستحق ولا يُحسب الدخل مرتين.", "Wages are yours when you work but are not liquidity until received. Receiving them closes the claim; income is never counted twice.")}</div>'''
    else:
        st = {"claimed": (T(lang, "مطالَب بها", "Claimed"), "elec"), "draft": (T(lang, "لم تُقدَّم", "Not submitted"), ""), "paid": (T(lang, "استُردّت", "Reimbursed"), "teal")}
        rows = ""
        for r in D.REIMB:
            lab, c = st[r["st"]]
            out = r["amt"] - r["paid"]
            rows += (f'<div class="line" style="min-height:62px">{icon("Receipt", 20, "var(--ink2)")}<div style="flex:1"><div class="t">{T(lang, r["ar"], r["en"])}</div>'
                     f'<div class="s row" style="gap:6px;margin-top:3px"><span class="tag {c}">{lab}</span>{T(lang, "إيصال مرفق", "receipt attached") if r["st"] != "draft" else ""}</div></div>'
                     f'<div class="amt">{money(r["amt"], "IQD", lang)}<small>{T(lang, "المتبقي", "open")} {num(out)}</small></div></div>')
        body = f'''<div class="panel" style="padding:14px 16px;margin-top:14px">
<div style="font:400 12.5px Readex;color:var(--ink2)">{T(lang, "ينتظر الاسترداد من صاحب العمل", "Waiting to be reimbursed")}</div>
<div class="row" style="gap:10px;margin-top:2px">{money(D.REIMB_OPEN, "IQD", lang, size=30).replace('class="fig "', 'class="fig elec" style="font-weight:300;font-size:30px"')}<span class="tag elec">{T(lang, "ليس أجراً ولا سيولة", "not wages, not liquidity")}</span></div>
<div style="font:400 12px Readex;color:var(--ink3);margin-top:2px">{T(lang, "3 مصاريف مفتوحة، الأقدم منذ 21 يوماً", "3 open expenses, oldest 21 days")}</div>
<div class="row" style="gap:10px;margin-top:12px"><div class="btn-q" style="flex:1">{icon("Plus", 18)}{T(lang, "مصروف عمل", "Work expense")}</div><div class="btn-q" style="flex:1;background:rgba(56,215,201,.12);color:var(--teal)">{icon("ArrowIn", 18, "var(--teal)")}{T(lang, "استلمت تعويضاً", "Got reimbursed")}</div></div></div>
<div class="chips" style="padding-top:12px"><span class="chip on">{T(lang, "مفتوحة", "Open")}</span><span class="chip">{T(lang, "مستردّة", "Reimbursed")}</span><span class="chip">{T(lang, "نقل", "Transport")}</span><span class="chip">{T(lang, "سلامة", "Safety")}</span><span class="chip">{T(lang, "طبي", "Medical")}</span></div>
{rows}'''
    return head + body + nav(lang, "plan", collapsed=True)


def wage_receipt(lang, partial=False):
    """Mandatory scenario: USD 1,750 earned, received in IQD."""
    rtl = lang == "ar"
    rate = 1300
    recv_iqd = 2_275_000 if not partial else 1_300_000
    settled = recv_iqd * 100 // rate  # USD cents
    remain = D.WAGE_USD - settled
    fx = recv_iqd - settled * D.RATE // 100  # vs carrying value at 1,310
    line = lambda l, r, c="": f'<div class="row" style="padding:7px 0;font:400 13.5px Readex"><span class="muted">{l}</span><span class="sp"></span><span class="{c}">{r}</span></div>'
    calc = (line(T(lang, "المستحق لك", "Owed to you"), money(D.WAGE_USD, "USD", lang), "elec")
            + line(T(lang, "استلمت", "Received"), money(recv_iqd, "IQD", lang))
            + line(T(lang, "سعر الاستلام", "Rate on receipt"), (T(lang, f'{num(rate)} د.ع للدولار، أدخلته أنت', f'IQD {num(rate)} per USD, you entered it') if partial else T(lang, f'{num(rate)} د.ع للدولار، من المبلغين', f'IQD {num(rate)} per USD, from the two amounts')))
            + line(T(lang, "يغطي من المستحق", "Covers of the entitlement"), money(settled, "USD", lang), "teal")
            + f'<div style="height:1px;background:var(--hair);margin:6px 0"></div>'
            + line(T(lang, "الباقي لك", "Still owed to you"), money(remain, "USD", lang), "elec" if remain else "teal")
            + line(T(lang, "فرق سعر الصرف", "Exchange-rate difference"), money(fx, "IQD", lang, signed=True), "faint")
            + f'<div style="font:400 11.5px/1.6 Readex;color:var(--ink3);padding-bottom:6px">{T(lang, "سجّلنا أجرك حين عملت بسعرك 1,310، ووصلك بسعر 1,300. الفرق صغير ويُسجَّل وحده، ولا يغيّر ما استلمته.", "Your wages were recorded at your rate 1,310 when you worked and arrived at 1,300. The small difference is recorded on its own and does not change what you received.")}</div>')
    ccy_row = f'<div class="row" style="gap:22px;padding:0 20px"><span class="radio"><i></i>{T(lang, "بالدولار", "In USD")}</span><span class="radio on"><i></i>{T(lang, "بالدينار", "In IQD")}</span></div>'
    return f'''{status()}{topbar(lang, title=T(lang, "استلام أجر", "Receive wages"), back=True, actions=())}
<div class="panel" style="padding:12px 16px;margin-top:4px"><div class="row" style="gap:10px">{icon("Briefcase", 20, "var(--ink2)")}<div style="flex:1"><div style="font:500 14px Readex">{T(lang, "شركة الواحة للمقاولات", "Al-Waha Contracting")}</div>
<div style="font:400 12px Readex;color:var(--ink3)">{T(lang, "70 ساعة في تشرين الثاني × 25.00 $", "70 h in November × USD 25.00")}</div></div><div style="text-align:end">{money(D.WAGE_USD, "USD", lang)}<div style="font:400 11px Readex;color:var(--elec)">{T(lang, "لك ولم تستلمه", "yours, not received yet")}</div></div></div></div>
<div style="padding:16px 20px 8px;font:400 13px Readex;color:var(--ink2)">{T(lang, "بأي عملة استلمت؟", "Which currency did you receive?")}</div>{ccy_row}
<div style="padding:14px 20px 0;font:400 13px Readex;color:var(--ink2)">{T(lang, "المبلغ الذي وصلك فعلاً", "The amount you actually received")}</div>
<div class="row" style="padding:0 20px;gap:10px;align-items:baseline"><bdi dir="ltr" class="fig" style="font:300 44px Saira">{num(recv_iqd)}</bdi><span style="font:400 16px Readex;color:var(--ink3)">{T(lang, "د.ع", "IQD")}</span></div>
<div class="row" style="padding:4px 20px 0;gap:8px"><span class="chip on">{icon("Bank", 16)}{T(lang, "إلى حساب الراتب", "Into Salary account")}</span><span class="chip">{icon("Calendar", 16)}{T(lang, "اليوم", "Today")}</span></div>
<div class="panel" style="padding:8px 16px;margin-top:14px">{calc}</div>
<div style="padding:6px 22px;font:400 12px/1.6 Readex;color:var(--ink3)">{T(lang, "لا يُحسب الأجر مرتين: الاستلام يُغلق المستحق بالدولار، والدينار يدخل سيولتك بقيمته الفعلية.", "Wages are never counted twice: the receipt closes the USD claim, and the dinars enter your liquidity at their real amount.")}</div>
<div style="position:absolute;left:16px;right:16px;bottom:24px"><div class="btn-gold">{T(lang, "سجّل الاستلام", "Record the receipt")}</div></div>'''


def build():
    return {
        "02-quick-add": page([(quick_add("ar"), "ar", "الإضافة السريعة: مصروف"), (quick_add("en", ccy="USD"), "en", "Quick Add (English, USD selected)")],
                             "Quick Add: type, amount with live separators, radio currency, account chips, recent categories, date default; keypad; one Save."),
        "03-accounts": page([(account_detail("ar"), "ar", "صفحة الحساب"), (new_account("ar"), "ar", "حساب جديد (4 حقول)"), (new_account("en"), "en", "New account (English)")],
                            "Accounts: actions first (add, spend, transfer), plain history; a new account needs name, type, currency, current amount."),
        "04-work": page([(work("ar", 0), "ar", "العمل: الساعات والأجور"), (work("ar", 1), "ar", "العمل: مصاريف تُسترد"), (work("en", 0), "en", "Work: hours and wages (English)")],
                        "Work hours and a separate area for employer-reimbursable expenses (never wages, never liquidity)."),
        "05-wage-fx": page([(wage_receipt("ar"), "ar", "استلام أجر بالدينار مقابل مستحق بالدولار"), (wage_receipt("en", partial=True), "en", "Partial receipt in IQD (English)")],
                           "Mandatory scenario: 70 h × USD 25 = USD 1,750 earned; received in IQD; compared through the rate; remaining and FX difference shown."),
    }
