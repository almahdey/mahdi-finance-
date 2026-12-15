"""CASH FLOW brand board and splash (design proposal)."""
from kit import *  # noqa


def splash(lang):
    """Android 12+ system splash (SplashScreen API): the mark as the animated icon inside the 160 dp
    icon circle, the wordmark as the branding image. No second, custom splash screen."""
    return f'''{status()}
<div style="position:absolute;left:86px;top:326px;width:240px;height:240px;display:grid;place-items:center">
<div style="width:160px;height:160px;border-radius:80px;background:radial-gradient(circle at 50% 35%,#1B2231,#0D1119);display:grid;place-items:center;box-shadow:0 0 60px rgba(217,182,112,.12)">{logo_mark(112)}</div></div>
<div style="position:absolute;bottom:64px;left:0;right:0;display:flex;flex-direction:column;align-items:center;gap:8px">{wordmark(20)}
<div style="font:400 12px Readex;color:var(--ink3)">{T(lang, "مشفّر على هذا الهاتف، بلا إنترنت", "Encrypted on this phone, no internet")}</div></div>'''


def board():
    sw = [("#05070C", "Void", "الخلفية"), ("#131925", "Graphite", "السطوح"), ("#EEECE6", "Ivory", "النص"),
          ("#D9B670", "Gold", "الآن ويدك فقط: زر الإضافة وخط الآن"), ("#38D7C9", "Teal", "سيولة تستطيع صرفها فقط"), ("#5E9BFF", "Electric", "ليس حقيقياً بعد"),
          ("#A4AAB6", "Stone", "استثمارات"), ("#646C80", "Slate hatch", "ما عليك"), ("#FF6E7A", "Coral", "تنبيه فقط")]
    swh = "".join(f'<div style="width:150px"><div style="height:64px;border-radius:14px;background:{c};box-shadow:inset 0 0 0 1px rgba(255,255,255,.08)"></div>'
                  f'<div style="font:500 13px Readex;margin-top:6px;color:#EEECE6">{n} <span style="color:#8A92A0;font:400 11px Saira">{c}</span></div><div style="font:400 12px Readex;color:#A4AAB6" dir="rtl">{r}</div></div>' for c, n, r in sw)
    icon_tile = lambda s, r: f'<div style="width:{s}px;height:{s}px;border-radius:{r}px;background:radial-gradient(120% 90% at 50% 0%, #1B2231, #05070C 70%);display:grid;place-items:center;box-shadow:0 0 0 1px rgba(255,255,255,.08)">{logo_mark(int(s * .62))}</div>'
    return f'''<!doctype html><html><head><meta charset="utf-8"><link rel="stylesheet" href="../kit.css"></head><body>
<div style="width:1500px;padding:48px;background:#05070C;color:#EEECE6">
<div style="display:flex;gap:60px;align-items:center">
  <div style="display:flex;flex-direction:column;align-items:center;gap:20px;width:420px">{logo_mark(220)}
    <div>{wordmark(40)}</div>
    <div style="font:400 18px Readex;color:#A4AAB6" dir="rtl">مركز قيادة أموالك</div></div>
  <div style="flex:1">
    <div style="font:500 22px Readex;margin-bottom:10px">The mark</div>
    <div style="font:400 15px/1.7 Readex;color:#A4AAB6;max-width:760px">A basin seen in section, the shape of a pool or a river bed. On one side of the gold <b style="color:#F4DFA8">Now line</b> the water is lit teal: money already recorded. On the other side the surface is a dotted blue line: money expected, not yet real. The bead where the line meets the water is today's balance. The mark draws the product's single rule (real versus expected). It works at 24 px and in one colour, and carries no initials and no personal reference. The same gold hairline separates the two words of the wordmark.</div>
    <div style="display:flex;gap:28px;align-items:flex-end;margin-top:28px">{icon_tile(192, 44)}{icon_tile(108, 26)}{icon_tile(64, 16)}<div style="width:48px;height:48px;border-radius:24px;overflow:hidden">{icon_tile(48, 24)}</div><div style="width:48px;height:48px;border-radius:24px;background:#2a2f38;display:grid;place-items:center">{logo_mark(34, mono=True)}</div>
      <div style="font:400 13px/1.6 Readex;color:#8A92A0;max-width:300px">Adaptive launcher icon: the mark on a graphite field (192, 108, 64, 48 px), and the monochrome layer used by themed icons (last). Launcher label "CASH FLOW" in every language.</div></div>
  </div></div>
<div style="height:1px;background:rgba(255,255,255,.08);margin:40px 0"></div>
<div style="font:500 22px Readex;margin-bottom:16px">Colour roles (one meaning each)</div>
<div style="display:flex;flex-wrap:wrap;gap:22px">{swh}</div>
<div style="height:1px;background:rgba(255,255,255,.08);margin:40px 0"></div>
<div style="display:flex;gap:60px">
 <div style="flex:1"><div style="font:500 22px Readex;margin-bottom:12px">Type</div>
  <div style="font:300 64px Saira;font-feature-settings:'tnum'" dir="ltr">8,785,200 <span style="font:400 22px Readex;color:#8A92A0">IQD</span></div>
  <div style="font:400 14px Readex;color:#8A92A0">Saira, tabular figures: every amount, chart scale and keypad.</div>
  <div style="font:600 30px Readex;margin-top:22px" dir="rtl">السيولة المتاحة الآن</div>
  <div style="font:400 17px/1.8 Readex;color:#A4AAB6" dir="rtl">لا يشمل 3,578,125 د.ع لك ولم تستلمه بعد.</div>
  <div style="font:400 14px Readex;color:#8A92A0">Readex Pro: Arabic and Latin words from one family (SIL OFL).</div></div>
 <div style="flex:1"><div style="font:500 22px Readex;margin-bottom:12px">Rules</div>
  <ul style="font:400 15px/1.9 Readex;color:#A4AAB6;padding-inline-start:18px">
   <li>Gold is never data. It marks the present and the user's own action.</li>
   <li>Anything not yet real is blue and dotted or dashed, never solid.</li>
   <li>Numbers are never set on curves or on liquid; always on a plate, with their currency.</li>
   <li>Time follows reading direction: in Arabic the past is on the right.</li>
   <li>Still until money moves: no idle animation, no particles on screens you read.</li>
   <li>Signed figures are isolated left-to-right; Western digits by default, ٠–٩ by choice.</li></ul></div>
</div></div></body></html>'''


def build():
    return {
        "00-brand": board(),
        "00-splash": page([(splash("ar"), "ar", "شاشة البدء (نظام أندرويد)"), (splash("en"), "en", "Splash (English)")], "System splash (SplashScreen API): the mark as the animated icon, the wordmark as the branding image, one line of trust."),
    }
