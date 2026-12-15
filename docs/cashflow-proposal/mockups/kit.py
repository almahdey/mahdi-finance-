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


def logo_mark(size=28, mono=False):
    """CASH FLOW mark: a basin in section. Lit water on the recorded side, a dotted surface on the
    expected side, an explicit gold Now line with the bead on the surface. No ring, no pie."""
    g = "#EEECE6" if mono else f"url(#lg{size})"
    water = "#EEECE6" if mono else "#38D7C9"
    exp = "#EEECE6" if mono else "#5E9BFF"
    return f'''<svg width="{size}" height="{size}" viewBox="0 0 64 64" aria-hidden="true">
<defs><linearGradient id="lg{size}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F4DFA8"/><stop offset="1" stop-color="#C79E52"/></linearGradient>
<clipPath id="bs{size}"><path d="M6 22 V40 Q6 54 20 54 H44 Q58 54 58 40 V22 Z"/></clipPath></defs>
<path d="M6 22 V40 Q6 54 20 54 H44 Q58 54 58 40 V22" fill="none" stroke="#A4AAB6" stroke-opacity="{1 if mono else .55}" stroke-width="2.6" stroke-linecap="round"/>
<g clip-path="url(#bs{size})"><path d="M32 33 C 39 30, 46 30, 58 33 V60 H32 Z" fill="{water}" opacity="{.9 if not mono else .9}"/></g>
<path d="M8 33 C 15 30, 23 30, 30 33" fill="none" stroke="{exp}" stroke-width="2.6" stroke-dasharray="0.1 5" stroke-linecap="round"/>
<line x1="32" y1="8" x2="32" y2="58" stroke="{g}" stroke-width="2.6" stroke-linecap="round"/>
<circle cx="32" cy="33" r="5" fill="#05070C" stroke="{g}" stroke-width="2.4"/>
</svg>'''


def wordmark(size=14, color="var(--ink)"):
    """CASH FLOW set in Saira, tracked .12em, with the gold Now hairline between the two words."""
    return (f'<span dir="ltr" style="display:inline-flex;align-items:center;gap:{size * .55:.0f}px;font:500 {size}px Saira;letter-spacing:.12em;color:{color}">'
            f'CASH<span style="width:{max(1.5, size / 11):.1f}px;height:{size * 1.15:.0f}px;background:linear-gradient(#F4DFA8,#C79E52);border-radius:1px"></span>FLOW</span>')


def topbar(lang, title=None, back=False, actions=("dots", "bell")):
    rtl = lang == "ar"
    start = ""
    if back:
        start = f'<div class="iconbtn">{icon("ChevronBack", 22, rtl=rtl)}</div>'
    if title is None:
        start += f'<div class="brand" style="letter-spacing:0">{logo_mark(26)}{wordmark(14)}</div>'
    else:
        start += f'<div style="font:500 17px Readex">{title}</div>'
    end = ""
    for a in actions:
        if a == "bell":
            end += f'<div class="iconbtn">{icon("Bell", 21)}<span class="badge"></span></div>'
        elif a == "dots":
            end += f'<div class="chip" style="height:32px;padding:0 10px;gap:4px">{icon("Dots", 18)}{T(lang, "الأدوات", "Tools")}</div>'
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
            # Label sits radially outside its own icon, so it can never read as the neighbour's label.
            lr = R + 40
            lx = hub_x + (lr * math.sin(th) * (-1 if rtl else 1))
            ly = hub_y - lr * math.cos(th) - 8
            out.append(f'<div style="position:absolute;left:{lx - 42:.1f}px;top:{ly:.1f}px;width:84px;text-align:center;font:{"600" if on else "400"} 11.5px Readex;color:{col}">{T(lang, ar, en)}</div>')
    out.append(hub(hub_x, hub_y))
    return "".join(out)


def hub(x, y, size=60, close=False):
    g = "radial-gradient(circle at 35% 30%, #FBEBC0, #D9B670 52%, #A9843F)"
    glyph = icon("Close" if close else "Plus", 26, "#1C1405")
    return (f'<div style="position:absolute;left:{x - size / 2}px;top:{y - size / 2}px;width:{size}px;height:{size}px;border-radius:{size / 2}px;'
            f'background:{g};display:grid;place-items:center;box-shadow:0 0 0 6px rgba(217,182,112,.10),0 10px 30px rgba(217,182,112,.28)">{glyph}</div>')


# ---------------------------------------------------------------- the river
def river(lang, w=412, h=168, past_days=30, fut_days=30, show_bands=True, pins=True, floor_line=False,
          scenario=None, labels=True, bead=True, scale_max=None, now_label=True, values=False, base_series="real", breach=False):
    """Liquidity river on a zero baseline. Past (recorded) is lit teal water; the future is electric mist
    with the conservative/optimistic band; a gold Now line divides them. Time follows reading direction:
    in Arabic the past is on the right. Values below zero go below the zero line, hatched coral."""
    rtl = lang == "ar"
    past = D.past_series(past_days)
    real = D.series(base_series, fut_days)
    cons = D.series("cons", fut_days)
    opt = D.series("opt", fut_days)
    alt = scenario
    top_pad, bot_pad = 18, 26
    allv = past + real + cons + opt + (alt or [])
    vmax = scale_max or max(allv) * 1.08
    vmin = min(0, min(allv) * 1.15)
    n = past_days + fut_days
    x0, x1 = 10, w - 10

    def X(i):  # i in [0, n]: 0 = oldest past day, past_days = now
        f = i / n
        return (x1 - f * (x1 - x0)) if rtl else (x0 + f * (x1 - x0))

    def Y(v):
        return (h - bot_pad) - ((v - vmin) / (vmax - vmin)) * (h - top_pad - bot_pad)

    base = Y(0)
    floor_y = h - bot_pad
    nowx = X(past_days)
    pts = [(X(i), Y(v)) for i, v in enumerate(past)]
    pa = f"M {pts[0][0]:.1f} {base:.1f} " + " ".join(f"L {x:.1f} {y:.1f}" for x, y in pts) + f" L {nowx:.1f} {base:.1f} Z"
    pl = "M " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in pts)
    fut = lambda ser: [(X(past_days + i), Y(v)) for i, v in enumerate(ser)]
    rp, cp, op = fut(real), fut(cons), fut(opt)
    band = "M " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in op) + " L " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in reversed(cp)) + " Z"
    ra = f"M {nowx:.1f} {base:.1f} " + " ".join(f"L {x:.1f} {y:.1f}" for x, y in rp) + f" L {rp[-1][0]:.1f} {base:.1f} Z"
    rl = "M " + " L ".join(f"{x:.1f} {y:.1f}" for x, y in rp)
    s = [f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}" style="display:block">',
         '<defs><linearGradient id="water" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#38D7C9" stop-opacity=".55"/><stop offset="1" stop-color="#38D7C9" stop-opacity=".04"/></linearGradient>',
         '<linearGradient id="mist" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#5E9BFF" stop-opacity=".20"/><stop offset="1" stop-color="#5E9BFF" stop-opacity=".02"/></linearGradient>',
         '<pattern id="stip" width="6" height="6" patternUnits="userSpaceOnUse"><circle cx="1.5" cy="1.5" r=".7" fill="#5E9BFF" opacity=".45"/></pattern>',
         '<pattern id="hatch" width="6" height="6" patternUnits="userSpaceOnUse" patternTransform="rotate(45)"><line x1="0" y1="0" x2="0" y2="6" stroke="#FF6E7A" stroke-width="1.4" opacity=".6"/></pattern>',
         '<linearGradient id="nowg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#F4DFA8" stop-opacity="0"/><stop offset=".25" stop-color="#F4DFA8"/><stop offset="1" stop-color="#D9B670"/></linearGradient></defs>',
         f'<line x1="{x0}" y1="{base:.1f}" x2="{x1}" y2="{base:.1f}" stroke="rgba(255,255,255,.14)"/>']
    if vmin < 0:
        s.append(f'<rect x="{x0}" y="{base:.1f}" width="{x1 - x0}" height="{floor_y - base:.1f}" fill="url(#hatch)" opacity=".5"/>')
    if floor_line:
        fy = Y(D.FLOOR)
        s.append(f'<line x1="{x0}" y1="{fy:.1f}" x2="{x1}" y2="{fy:.1f}" stroke="#FF6E7A" stroke-opacity=".75" stroke-dasharray="4 4"/>')
    if show_bands:
        s.append(f'<path d="{band}" fill="url(#stip)"/><path d="{band}" fill="url(#mist)"/>')
        for pp in (cp, op):  # both edges of the band stay visible above the fill
            s.append('<path d="M ' + " L ".join(f"{x:.1f} {y:.1f}" for x, y in pp) + '" fill="none" stroke="#5E9BFF" stroke-opacity=".55" stroke-width="1" stroke-dasharray="1 3"/>')
    s.append(f'<path d="{ra}" fill="url(#mist)" opacity=".7"/>')
    s.append(f'<path d="{rl}" fill="none" stroke="#5E9BFF" stroke-width="1.6" stroke-dasharray="1.5 4" stroke-linecap="round"/>')
    if alt is not None:
        ap = fut(alt)
        s.append('<path d="M ' + " L ".join(f"{x:.1f} {y:.1f}" for x, y in ap) + '" fill="none" stroke="#EEECE6" stroke-width="1.8" stroke-dasharray="6 4"/>')
    s.append(f'<path d="{pa}" fill="url(#water)"/><path d="{pl}" fill="none" stroke="#38D7C9" stroke-width="2" stroke-linejoin="round"/>')
    s.append(f'<line x1="{nowx:.1f}" y1="4" x2="{nowx:.1f}" y2="{floor_y}" stroke="url(#nowg)" stroke-width="1.6"/>')
    if pins:
        for d_, amt, kind, ar, en, certain in D.known_flows("real"):
            i = (d_ - D.TODAY).days
            if 0 < i <= fut_days and abs(amt) >= 600_000:
                px = X(past_days + i)
                col = "#5E9BFF" if kind == "in" else "#A4AAB6"
                s.append(f'<line x1="{px:.1f}" y1="{floor_y}" x2="{px:.1f}" y2="{floor_y + 6}" stroke="{col}"/>')
                s.append(f'<circle cx="{px:.1f}" cy="{floor_y + 9}" r="2.6" fill="{col if certain else "none"}" stroke="{col}" stroke-width="1.2"/>')
    if breach:
        target = alt if alt is not None else cons
        idx = next((i for i, v in enumerate(target) if v < D.FLOOR), None)
        if idx is not None:
            bx, byy = X(past_days + idx), Y(D.FLOOR)
            s.append(f'<path d="M {bx:.1f} {byy - 12:.1f} L {bx - 7:.1f} {byy - 1:.1f} L {bx + 7:.1f} {byy - 1:.1f} Z" fill="#FF6E7A"/>')
            s.append(f'<line x1="{bx:.1f}" y1="{byy:.1f}" x2="{bx:.1f}" y2="{floor_y}" stroke="#FF6E7A" stroke-opacity=".6" stroke-dasharray="2 3"/>')
    if floor_line:
        fy = Y(D.FLOOR)
        txt = num(D.FLOOR)
        tw = len(txt) * 6.2 + 10
        fx = (x0 + 4) if rtl else (x1 - tw - 4)
        s.append(f'<rect x="{fx:.1f}" y="{fy - 17:.1f}" width="{tw:.1f}" height="15" rx="4" fill="#05070C" opacity=".85"/><text x="{fx + tw / 2:.1f}" y="{fy - 6:.1f}" text-anchor="middle" font-family="Saira" font-size="10.5" fill="#FF6E7A">{txt}</text>')
    if bead:
        by = Y(past[-1])
        s.append(f'<circle cx="{nowx:.1f}" cy="{by:.1f}" r="11" fill="#05070C" stroke="#F4DFA8" stroke-width="2"/><circle cx="{nowx:.1f}" cy="{by:.1f}" r="4" fill="#F4DFA8"/>')
        s.append(f'<circle cx="{nowx:.1f}" cy="{by:.1f}" r="22" fill="none" stroke="#D9B670" stroke-opacity=".18"/>')
    if values:
        # exact readings on dark plates: where the river starts and where the realistic path ends
        for xx, yy, v, anchor in ((pts[0][0], pts[0][1], past[0], "start"), (rp[-1][0], rp[-1][1], real[-1], "end")):
            txt = num(v)
            tw = len(txt) * 6.4 + 10
            left = xx - tw if (anchor == "start") == rtl else xx
            left = max(2, min(w - tw - 2, left))
            s.append(f'<rect x="{left:.1f}" y="{yy - 22:.1f}" width="{tw:.1f}" height="16" rx="4" fill="#05070C" opacity=".85"/>'
                     f'<text x="{left + tw / 2:.1f}" y="{yy - 10:.1f}" text-anchor="middle" font-family="Saira" font-size="11" fill="#A4AAB6">{txt}</text>')
    s.append("</svg>")
    lab = ""
    if labels:
        a = D.dlabel(D.TODAY - timedelta(days=past_days), lang)
        b = D.dlabel(D.TODAY + timedelta(days=fut_days), lang)
        today = T(lang, "اليوم", "Today")
        arrow = "←" if rtl else "→"
        lab = (f'<div style="position:relative;height:16px;margin-top:-8px;font:400 11px Readex;color:var(--ink3)">'
               + (f'<span style="position:absolute;{"right" if rtl else "left"}:12px">{a}</span>' if past_days / n > .2 else "")
               + f'<span style="position:absolute;{"left" if rtl else "right"}:12px">{b}&nbsp;{arrow}</span>'
               + (f'<span style="position:absolute;left:{nowx - 30:.1f}px;width:60px;text-align:center;color:var(--gold)">{today}</span>' if now_label else "")
               + '</div>')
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
    return (f'<div style="width:80px;display:flex;flex-direction:column;align-items:center;gap:5px">'
            f'<div style="width:60px;height:60px;border-radius:30px;position:relative;overflow:hidden;box-shadow:inset 0 0 0 1.5px {ring};background:rgba(255,255,255,.02)">'
            f'<div style="position:absolute;left:0;right:0;bottom:0;height:{fillh}px;background:linear-gradient(180deg,rgba(56,215,201,.55),rgba(56,215,201,.12))"></div>'
            f'<div style="position:absolute;left:0;right:0;bottom:{fillh - 1}px;height:1.5px;background:#7FEBE1;opacity:.9"></div>'
            f'<div style="position:absolute;inset:0;display:grid;place-items:center">{icon(ic, 20, "var(--ink)", rtl=rtl)}</div></div>'
            f'<div style="font:500 {12 if len(num(a["bal"], a["ccy"])) > 7 else 12.5}px Saira;white-space:nowrap;letter-spacing:-.01em" dir="ltr">'
            f'{"" if lang == "ar" else "<span class=" + chr(34) + "cur" + chr(34) + " style=" + chr(34) + "font-size:9px" + chr(34) + ">" + a["ccy"] + " </span>"}{num(a["bal"], a["ccy"])}'
            f'{"<span class=" + chr(34) + "cur" + chr(34) + " style=" + chr(34) + "font-size:9.5px" + chr(34) + "> " + ("د.ع" if a["ccy"] == "IQD" else "$") + "</span>" if lang == "ar" else ""}</div>'
            f'<div style="font:400 11px Readex;color:var(--ink2);text-align:center;line-height:1.25">{a["ar"] if lang == "ar" else a["en"]}</div></div>')


def page(phones, caption, lang="ar"):
    cells = "".join(f'<div><div class="phone" dir="{"rtl" if l == "ar" else "ltr"}" lang="{l}">{html}</div><div class="cap">{c}</div></div>' for html, l, c in phones)
    return f'''<!doctype html><html><head><meta charset="utf-8"><link rel="stylesheet" href="../kit.css"></head>
<body><div class="page">{cells}</div><div class="cap" style="padding:0 24px 18px;text-align:left"><b>CASH FLOW design proposal</b> · mockup with illustrative data, not an implemented screen. {caption}</div></body></html>'''
