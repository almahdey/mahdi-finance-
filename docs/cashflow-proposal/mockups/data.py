"""Sample book used by every CASH FLOW mockup (illustrative data, not real prices or people).

All amounts are minor units: IQD has 0 decimals, USD has 2. Book currency IQD.
The user's own exchange rate: 1 USD = 1,310 IQD (entered 14 Dec 2026).
"""
from datetime import date, timedelta

TODAY = date(2026, 12, 15)
RATE = 1310  # IQD per USD, the user's rate

# Spendable accounts, in the user's own order.
ACCOUNTS = [
    dict(id="cash", ar="السيولة النقدية", en="Cash liquidity", kind="cash", ccy="IQD", bal=1_250_000),
    dict(id="bank", ar="حساب الراتب", en="Salary account", kind="bank", ccy="IQD", bal=6_800_000),
    dict(id="usd", ar="نقد بالدولار", en="US dollar cash", kind="cash", ccy="USD", bal=42_000),  # $420.00
    dict(id="wallet", ar="المحفظة الإلكترونية", en="E-wallet", kind="wallet", ccy="IQD", bal=185_000),
]


def to_iqd(minor, ccy):
    return minor if ccy == "IQD" else minor * RATE // 100


LIQUID = sum(to_iqd(a["bal"], a["ccy"]) for a in ACCOUNTS)  # 8,785,200
LIQUID_IQD_PART = sum(a["bal"] for a in ACCOUNTS if a["ccy"] == "IQD")  # 8,235,000
LIQUID_USD_PART = sum(a["bal"] for a in ACCOUNTS if a["ccy"] == "USD")  # 42,000 cents

# Yours, not received yet (outside liquidity).
WAGE_USD = 175_000  # $1,750.00 = 70 h x $25 (November, unpaid)
WAGE_DEC_USD = 68_750  # $687.50 = 27.5 h x $25 (December so far, unpaid)
WAGE_OPEN_USD = WAGE_USD + WAGE_DEC_USD
REIMB = [  # work expenses the employer should reimburse (IQD)
    dict(ar="أجرة النقل إلى الموقع", en="Transport to site", amt=60_000, paid=0, st="claimed"),
    dict(ar="فحص طبي دوري", en="Periodic medical check", amt=75_000, paid=0, st="claimed"),
    dict(ar="حذاء وقفازات سلامة", en="Safety boots and gloves", amt=50_000, paid=0, st="draft"),
    dict(ar="سكن العمل — أيلول", en="Work accommodation, Sep", amt=300_000, paid=300_000, st="paid"),
]
REIMB_OPEN = sum(r["amt"] - r["paid"] for r in REIMB)  # 185,000
LENT = 200_000  # Karim owes you
OWED_TO_YOU = to_iqd(WAGE_OPEN_USD, "USD") + REIMB_OPEN + LENT  # 3,578,125

# Long-term holdings (your own valuations / prices; IQD book value).
HOLDINGS = [
    dict(ar="أسهم سوق العراق", en="Iraq Stock Exchange shares", cls="isx", val=3_400_000, note_ar="أسعار أدخلتها، 10 كانون الأول", note_en="prices you entered, 10 Dec"),
    dict(ar="ذهب 50 غرام", en="Gold, 50 g", cls="gold", val=6_550_000, note_ar="131,000 د.ع للغرام، 12 كانون الأول", note_en="IQD 131,000 per gram, 12 Dec"),
    dict(ar="قطعة أرض", en="Land plot", cls="land", val=45_000_000, note_ar="تقديرك، حزيران", note_en="your valuation, June"),
    dict(ar="بيتكوين 0.0035", en="Bitcoin 0.0035", cls="crypto", val=393_000, note_ar="سعرك 300.00 $، 9 كانون الأول", note_en="your price USD 300.00, 9 Dec"),
]
LONG_TERM = sum(h["val"] for h in HOLDINGS)  # 55,343,000
DEBTS = [
    dict(ar="قرض السيارة", en="Car loan", val=7_200_000),
    dict(ar="لأخي", en="Owed to my brother", val=393_000, usd=30_000),
]
OWE = sum(d["val"] for d in DEBTS)  # 7,593,000
NET = LIQUID + OWED_TO_YOU + LONG_TERM - OWE  # 60,113,325

# ISX holdings (illustrative prices; IQD per share has 3 decimals, values round to whole dinars).
ISX = [
    dict(t="BBOB", ar="مصرف بغداد", en="Bank of Baghdad", qty=3_000_000, avg=0.280, px=0.300, d="10 كانون الأول", den="10 Dec"),
    dict(t="IBSD", ar="بغداد للمشروبات الغازية", en="Baghdad Soft Drinks", qty=250_000, avg=6.400, px=6.000, d="10 كانون الأول", den="10 Dec"),
    dict(t="TASC", ar="آسياسيل للاتصالات", en="Asiacell Communications", qty=100_000, avg=9.100, px=10.000, d="8 كانون الأول", den="8 Dec"),
]

# ---------------- forecast model (deterministic, illustrative) ----------------
AR_MONTHS = ["كانون الثاني", "شباط", "آذار", "نيسان", "أيار", "حزيران", "تموز", "آب", "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول"]
EN_MONTHS = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"]


def dlabel(d, lang):
    return f"{d.day} {AR_MONTHS[d.month - 1]}" if lang == "ar" else f"{d.day} {EN_MONTHS[d.month - 1]}"


WAGE_IQD = to_iqd(WAGE_USD, "USD")  # 2,292,500


FLOOR = 1_500_000  # the user's safety floor
PHONE = (date(2027, 1, 15), 1_800_000)  # planned purchase from Planning


def wage_dates(scn):
    """Expected receipt of: the unpaid $1,750 (Nov work), Dec wages, Jan wages."""
    return {
        "opt": [date(2026, 12, 28), date(2027, 1, 28), date(2027, 2, 28)],
        "real": [date(2027, 1, 5), date(2027, 2, 5), date(2027, 3, 5)],
        "cons": [date(2027, 1, 25), date(2027, 2, 25), date(2027, 3, 25)],
    }[scn]


def known_flows(scn):
    """Dated flows after today. scn in {real, cons, opt}. Returns list of (date, amount, kind, ar, en, certain)."""
    f = []
    for m in (date(2027, 1, 1), date(2027, 2, 1), date(2027, 3, 1)):
        f.append((m, -450_000, "out", "الإيجار", "Rent", True))
        f.append((m, -75_000, "out", "اشتراك المولدة", "Generator subscription", True))
    for d in (date(2026, 12, 25), date(2027, 1, 25), date(2027, 2, 25)):
        f.append((d, -650_000, "out", "قسط السيارة", "Car loan instalment", True))
    f.append((date(2027, 1, 10), -3_000_000, "out", "رسوم المدرسة", "School fees", True))
    f.append((PHONE[0], -PHONE[1], "out", "شراء هاتف (مخطط)", "Phone purchase (planned)", True))
    for pay in wage_dates(scn):
        f.append((pay, WAGE_IQD, "in", "أجور الشهر", "Monthly wages", False))
    if scn != "cons":
        f.append((wage_dates(scn)[0], REIMB_OPEN, "in", "تعويض مصاريف العمل", "Work-expense refund", False))
    return f


DAILY = {"real": 38_000, "cons": 44_000, "opt": 33_000}  # everyday spending from your history


def series(scn, days=90):
    """Liquidity per day from today (index 0 = today) for `days` days."""
    flows = known_flows(scn)
    v = LIQUID
    out = [v]
    for i in range(1, days + 1):
        d = TODAY + timedelta(days=i)
        v -= DAILY[scn]
        for fd, amt, *_ in flows:
            if fd == d:
                v += amt
        out.append(v)
    return out


def past_series(days=30):
    """Recorded liquidity for the last `days` days, ending today (index -1 = today)."""
    # Walk backwards from today's balance, undoing recorded flows.
    rec = {date(2026, 12, 5): ("in", WAGE_IQD), date(2026, 12, 1): ("out", 525_000), date(2026, 11, 25): ("out", 650_000)}
    vals = [LIQUID]
    v = LIQUID
    for i in range(1, days + 1):
        d = TODAY - timedelta(days=i - 1)
        spend = 38_000 + (17_000 if d.weekday() in (3, 4) else 0) - (9_000 if d.day % 3 == 0 else 0)
        v += spend
        if d in rec:
            kind, amt = rec[d]
            v += -amt if kind == "in" else amt
        vals.append(v)
    return list(reversed(vals))


if __name__ == "__main__":
    print("LIQUID", LIQUID, "OWED", OWED_TO_YOU, "LONG", LONG_TERM, "OWE", OWE, "NET", NET)
    for s in ("cons", "real", "opt"):
        ser = series(s)
        lo = min(range(len(ser)), key=lambda i: ser[i])
        print(s, "end", ser[-1], "low", ser[lo], TODAY + timedelta(days=lo))
    p = past_series()
    print("past start", p[0], "end", p[-1])
