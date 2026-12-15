"""HTML building blocks for the CASH FLOW mockups (design proposal; not application code)."""
import json
import os
from datetime import timedelta

import data as D

HERE = os.path.dirname(os.path.abspath(__file__))
ICONS = json.load(open(os.path.join(HERE, "icons.json")))


def icon(name, size=22, color="currentColor", rtl=False, style=""):
    i = ICONS[name]
    flip = ' transform="translate(256 0) scale(-1 1)"' if (rtl and i["mirror"]) else ""
    paths = "".join(
        f'<path d="{p}" fill="{color}"' + (f' opacity="{a.rstrip(chr(102))}"' if a else "") + '/>'
        for p, a in zip(i["paths"], i["alpha"])
    )
    return f'<span class="ico" style="width:{size}px;height:{size}px;{style}"><svg viewBox="0 0 256 256"><g{flip}>{paths}</g></svg></span>'


def snum(minor, ccy="IQD", signed=True):
    """Signed number safe inside right-to-left text."""
    return f'<bdi dir="ltr">{num(minor, ccy, signed)}</bdi>'


def num(minor, ccy="IQD", signed=False, dec=None):
    e = 2 if ccy == "USD" else 0
    if dec is not None:
        e = dec
    neg = minor < 0
    a = abs(minor)
    ip, fp = divmod(a, 10 ** e) if e else (a, 0)
    s = f"{ip:,}" + (f".{fp:0{e}d}" if e else "")
    if neg:
        s = "−" + s
    elif signed and minor > 0:
        s = "+" + s
    return s


def money(minor, ccy, lang, signed=False, size=None, cls="", ccls="cur"):
    """Amount with its currency: Arabic 8,785,200 د.ع / 420.00 $; English IQD 8,785,200 / USD 420.00."""
    n = f'<bdi class="fig {cls}" dir="ltr"{f" style=font-size:{size}px" if size else ""}>{num(minor, ccy, signed)}</bdi>'
    sym = {"IQD": "د.ع", "USD": "$"}[ccy] if lang == "ar" else ccy
    c = f'<span class="{ccls}">{sym}</span>'
    return f"{n}&nbsp;{c}" if lang == "ar" else f"{c}&nbsp;{n}"


def T(lang, ar, en):
    return ar if lang == "ar" else en


def status(time="9:41"):
    return f'<div class="status"><span>{time}</span><span class="icons"><span style="width:12px"></span><span style="width:16px"></span><span style="width:20px;border-radius:3px"></span></span></div>'


def logo_mark(size=28):
    """CASH FLOW mark: a pool whose surface line is lit on the past side and stippled on the future side,
    crossed by the gold Now line with its bead."""
    return f'''<svg width="{size}" height="{size}" viewBox="0 0 64 64" aria-hidden="true">
<defs><linearGradient id="lg{size}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#F4DFA8"/><stop offset=".55" stop-color="#D9B670"/><stop offset="1" stop-color="#A9843F"/></linearGradient>
<clipPath id="cp{size}"><circle cx="32" cy="32" r="26"/></clipPath></defs>
<circle cx="32" cy="32" r="27" fill="none" stroke="url(#lg{size})" stroke-width="2.4"/>
<g clip-path="url(#cp{size})">
<path d="M32 36 C 38 30, 44 30, 50 34 S 58 40, 62 36 L62 64 L32 64Z" fill="#38D7C9" opacity=".9"/>
<path d="M2 34 C 8 30, 14 30, 20 34 S 28 40, 32 36" fill="none" stroke="#5E9BFF" stroke-width="2.4" stroke-dasharray="1.2 3.2" stroke-linecap="round"/>
</g>
<line x1="32" y1="9" x2="32" y2="55" stroke="url(#lg{size})" stroke-width="2.2" stroke-linecap="round"/>
<circle cx="32" cy="36" r="4.6" fill="#05070C" stroke="#F4DFA8" stroke-width="2"/>
</svg>'''


def topbar(lang, title=None, back=False, actions=("dots", "bell")):
    rtl = lang == "ar"
    start = ""
    if back:
        start = f'<div class="iconbtn">{icon("ChevronBack", 22, rtl=rtl)}</div>'
    if title is None:
        start += f'<div class="brand">{logo_mark(26)}<span>CASH FLOW</span></div>'
    else:
        start += f'<div style="font:500 17px Readex">{title}</div>'
    end = ""
    for a in actions:
        if a == "bell":
            end += f'<div class="iconbtn">{icon("Bell", 21)}<span class="badge"></span></div>'
        elif a == "dots":
            end += f'<div class="iconbtn">{icon("Dots", 22)}</div>'
        elif a == "search":
            end += f'<div class="iconbtn">{icon("Search", 21)}</div>'
        elif a == "plus":
            end += f'<div class="iconbtn">{icon("Plus", 21)}</div>'
        elif a == "edit":
            end += f'<div class="iconbtn">{icon("Edit", 20)}</div>'
    return f'<div class="topbar">{start}<span class="sp"></span>{end}</div>'


# ---------------------------------------------------------------- navigation
NAV = [  # start -> end
    ("inv", "ChartUp", "الاستثمار", "Investing"),
    ("act", "Activity", "النشاط", "Activity"),
    ("home", "Home", "الرئيسية", "Home"),
    ("fc", "Sun", "التوقعات", "Forecast"),
    ("plan", "Planning", "التخطيط", "Planning"),
]
ANG = [-78, -39, 0, 39, 78]


def nav(lang, active="home", collapsed=False, hub_x=206, hub_y=826, R=96, scrim=True, labels=True):
    import math
    rtl = lang == "ar"
    out = []
    if scrim:
        out.append('<div class="scrim"></div>')
    if collapsed:
        out.append(hub(hub_x, hub_y))
        return "".join(out)
    # track
    out.append(f'''<svg style="position:absolute;left:0;top:0;width:412px;height:892px;pointer-events:none">
<path d="M {hub_x - R} {hub_y} A {R} {R} 0 0 1 {hub_x + R} {hub_y}" fill="none" stroke="rgba(255,255,255,.10)" stroke-width="1"/></svg>''')
    for (key, ic, ar, en), a in zip(NAV, ANG):
        # start side is negative angle; in RTL start is on the right (x grows)
        sgn = 1 if rtl else -1
        th = math.radians(a)
        x = hub_x + (R * math.sin(th) * (-1 if rtl else 1))
        y = hub_y - R * math.cos(th)
        on = key == active
        col = "var(--ink)" if on else "var(--ink2)"
        name = ic + "Fill" if on and (ic + "Fill") in ICONS else ic
        out.append(f'<div style="position:absolute;left:{x - 24:.1f}px;top:{y - 24:.1f}px;width:48px;height:48px;border-radius:24px;display:grid;place-items:center;'
                   f'background:{"rgba(244,223,168,.07)" if on else "transparent"}">{icon(name, 23, col, rtl=rtl)}</div>')
        if on:
            # gold bead on the track
            bx = hub_x + ((R) * math.sin(th) * (-1 if rtl else 1))
            out.append(f'<div style="position:absolute;left:{bx - 3:.1f}px;top:{y + 21:.1f}px;width:6px;height:6px;border-radius:3px;background:var(--gold);box-shadow:0 0 10px var(--gold)"></div>')
        if labels:
            ly = y + 28
            out.append(f'<div style="position:absolute;left:{x - 40:.1f}px;top:{ly:.1f}px;width:80px;text-align:center;font:{"600" if on else "400"} 11.5px Readex;color:{col}">{T(lang, ar, en)}</div>')
    out.append(hub(hub_x, hub_y))
    return "".join(out)


def hub(x, y, size=60, close=False):
    g = "radial-gradient(circle at 35% 30%, #FBEBC0, #D9B670 52%, #A9843F)"
    glyph = icon("Close" if close else "Plus", 26, "#1C1405")
    return (f'<div style="position:absolute;left:{x - size / 2}px;top:{y - size / 2}px;width:{size}px;height:{size}px;border-radius:{size / 2}px;'
            f'background:{g};display:grid;place-items:center;box-shadow:0 0 0 6px rgba(217,182,112,.10),0 10px 30px rgba(217,182,112,.28)">{glyph}</div>')


# ---------------------------------------------------------------- the river
def river(lang, w=412, h=168, past_days=30, fut_days=30, show_bands=True, pins=True, floor_line=False,
          scenario=None, labels=True, bead=True, scale_max=None, now_label=True):
    """Liquidity river on a zero baseline. Past (recorded) is lit teal water; the future is electric mist
    with the conservative/optimistic band; a gold Now line divides them. Time follows reading direction:
    in Arabic the past is on the right."""
    rtl = lang == "ar"
    past = D.past_series(past_days)
    real = D.series("real", fut_days)
    cons = D.series("cons", fut_days)
    opt = D.series("opt", fut_days)
    alt = scenario
    top_pad, bot_pad = 18, 26
    vmax = scale_max or max(max(past), max(opt), max(real)) * 1.08
    n = past_days + fut_days
    x0, x1 = 10, w - 10

    def X(i):  # i in [0, n]: 0 = oldest past day, past_days = now
        f = i / n
        return (x1 - f * (x1 - x0)) if rtl else (x0 + f * (x1 - x0))

    def Y(v):
        return h - bot_pad - (max(v, 0) / vmax) * (h - top_pad - bot_pad)

    base = h - bot_pad
    nowx = X(past_days)
    # past area
    pts = [(X(i), Y(v)) for i, v in enumerate(past)]
    pa = f"M {pts[0][0]:.1f} {base} " + " ".join(f"L {x:.1f} {y:.1f}" for x, y in pts) + f" L {nowx:.1f} {base} Z"
    pl = "M " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in pts)
    fut = lambda ser: [(X(past_days + i), Y(v)) for i, v in enumerate(ser)]
    rp, cp, op = fut(real), fut(cons), fut(opt)
    band = "M " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in op) + " L " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in reversed(cp)) + " Z"
    ra = f"M {nowx:.1f} {base} " + " ".join(f"L {x:.1f} {y:.1f}" for x, y in rp) + f" L {rp[-1][0]:.1f} {base} Z"
    rl = "M " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in rp)
    s = [f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}" style="display:block">',
         '<defs><linearGradient id="water" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#38D7C9" stop-opacity=".55"/><stop offset="1" stop-color="#38D7C9" stop-opacity=".04"/></linearGradient>',
         '<linearGradient id="mist" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5E9BFF" stop-opacity=".22"/><stop offset="1" stop-color="#5E9BFF" stop-opacity=".02"/></linearGradient>',
         '<pattern id="stip" width="5" height="5" patternUnits="userSpaceOnUse"><circle cx="1.2" cy="1.2" r=".7" fill="#5E9BFF" opacity=".55"/></pattern>',
         '<pattern id="hatch" width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)"><line x1="0" y1="0" x2="0" y2="6" stroke="#FF6E7A" stroke-width="1.4" opacity=".55"/></pattern>',
         '<linearGradient id="nowg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F4DFA8" stop-opacity="0"/><stop offset=".25" stop-color="#F4DFA8"/><stop offset="1" stop-color="#D9B670"/></linearGradient></defs>',
         f'<line x1="{x0}" y1="{base}" x2="{x1}" y2="{base}" stroke="rgba(255,255,255,.10)"/>']
    if floor_line:
        fy = Y(D.FLOOR)
        s.append(f'<line x1="{x0}" y1="{fy:.1f}" x2="{x1}" y2="{fy:.1f}" stroke="#FF6E7A" stroke-opacity=".7" stroke-dasharray="4 4"/>')
        s.append(f'<rect x="{min(nowx, x0 if rtl else x1)}" y="{fy:.1f}" width="{abs(nowx - (x0 if rtl else x1)):.1f}" height="{base - fy:.1f}" fill="url(#hatch)" opacity=".35"/>')
    if show_bands:
        s.append(f'<path d="{band}" fill="url(#stip)" opacity=".9"/><path d="{band}" fill="url(#mist)"/>')
    s.append(f'<path d="{ra}" fill="url(#mist)" opacity=".7"/>')
    s.append(f'<path d="{rl}" fill="none" stroke="#5E9BFF" stroke-width="1.6" stroke-dasharray="1.5 4" stroke-linecap="round"/>')
    if alt is not None:
        ap = fut(alt)
        s.append('<path d="M ' + " L ".join(f"{x:.1f} {y:.1f}" for x, y in ap) + '" fill="none" stroke="#EEECE6" stroke-width="1.6" stroke-dasharray="6 4" opacity=".85"/>')
    s.append(f'<path d="{pa}" fill="url(#water)"/><path d="{pl}" fill="none" stroke="#38D7C9" stroke-width="2" stroke-linejoin="round"/>')
    # Now line
    s.append(f'<line x1="{nowx:.1f}" y1="4" x2="{nowx:.1f}" y2="{base}" stroke="url(#nowg)" stroke-width="1.6"/>')
    if pins:
        for d_, amt, kind, ar, en, certain in D.known_flows("real"):
            i = (d_ - D.TODAY).days
            if 0 < i <= fut_days and abs(amt) >= 600_000:
                px = X(past_days + i)
                col = "#5E9BFF" if kind == "in" else "#A4AAB6"
                s.append(f'<line x1="{px:.1f}" y1="{base}" x2="{px:.1f}" y2="{base + 6}" stroke="{col}"/>')
                s.append(f'<circle cx="{px:.1f}" cy="{base + 9}" r="2.6" fill="{col if certain else "none"}" stroke="{col}" stroke-width="1.2"/>')
    if bead:
        by = Y(past[-1])
        s.append(f'<circle cx="{nowx:.1f}" cy="{by:.1f}" r="11" fill="#05070C" stroke="#F4DFA8" stroke-width="2"/><circle cx="{nowx:.1f}" cy="{by:.1f}" r="4" fill="#F4DFA8"/>')
        s.append(f'<circle cx="{nowx:.1f}" cy="{by:.1f}" r="22" fill="none" stroke="#D9B670" stroke-opacity=".18"/>')
    s.append("</svg>")
    lab = ""
    if labels:
        a = D.dlabel(D.TODAY - timedelta(days=past_days), lang)
        b = D.dlabel(D.TODAY + timedelta(days=fut_days), lang)
        today = T(lang, "اليوم", "Today")
        arrow = "←" if rtl else "→"
        mid = f'<span style="color:var(--gold)">{today}</span>' if now_label else ""
        lab = (f'<div style="display:flex;justify-content:space-between;padding:0 12px;font:400 11px Readex;color:var(--ink3);margin-top:-10px">'
               f'<span>{a}</span>{mid}<span>{b}&nbsp;{arrow}</span></div>')
    return "".join(s) + lab


def pool(lang, a, level, focus=False, add=False):
    rtl = lang == "ar"
    if add:
        return (f'<div style="width:78px;display:flex;flex-direction:column;align-items:center;gap:6px">'
                f'<div style="width:60px;height:60px;border-radius:30px;display:grid;place-items:center;box-shadow:inset 0 0 0 1.5px rgba(255,255,255,.16)">{icon("Plus", 22, "var(--ink2)")}</div>'
                f'<div style="font:400 11.5px Readex;color:var(--ink2);text-align:center">{T(lang, "حساب جديد", "New account")}</div></div>')
    fillh = max(6, int(56 * level))
    ic = {"cash": "Money", "bank": "Bank", "wallet": "Wallet"}[a["kind"]]
    ring = "rgba(56,215,201,.85)" if focus else "rgba(255,255,255,.14)"
    return (f'<div style="width:78px;display:flex;flex-direction:column;align-items:center;gap:5px">'
            f'<div style="width:60px;height:60px;border-radius:30px;position:relative;overflow:hidden;box-shadow:inset 0 0 0 1.5px {ring};background:rgba(255,255,255,.02)">'
            f'<div style="position:absolute;left:0;right:0;bottom:0;height:{fillh}px;background:linear-gradient(180deg,rgba(56,215,201,.55),rgba(56,215,201,.12))"></div>'
            f'<div style="position:absolute;left:0;right:0;bottom:{fillh - 1}px;height:1.5px;background:#7FEBE1;opacity:.9"></div>'
            f'<div style="position:absolute;inset:0;display:grid;place-items:center">{icon(ic, 20, "var(--ink)", rtl=rtl)}</div></div>'
            f'<div style="font:500 12.5px Saira;white-space:nowrap" dir="ltr">{num(a["bal"], a["ccy"])}<span class="cur" style="font-size:10.5px"> {("د.ع" if a["ccy"] == "IQD" else "$") if lang == "ar" else a["ccy"]}</span></div>'
            f'<div style="font:400 11px Readex;color:var(--ink2);text-align:center;line-height:1.25">{a["ar"] if lang == "ar" else a["en"]}</div></div>')


def page(phones, caption, lang="ar"):
    cells = "".join(f'<div><div class="phone" dir="{"rtl" if l == "ar" else "ltr"}" lang="{l}">{html}</div><div class="cap">{c}</div></div>' for html, l, c in phones)
    return f'''<!doctype html><html><head><meta charset="utf-8"><link rel="stylesheet" href="../kit.css"></head>
<body><div class="page">{cells}</div><div class="cap" style="padding:0 24px 18px;text-align:left"><b>CASH FLOW design proposal</b> · mockup with illustrative data, not an implemented screen. {caption}</div></body></html>'''
