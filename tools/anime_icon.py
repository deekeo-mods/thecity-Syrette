"""0.6.2: 애니풍 아이템 아이콘(D 요청). 굵은 테두리 + 단순한 명암, 직접 그린 SVG → rsvg-convert로 128×128(0.9.1, 처음엔 64).
층 3개: base(몸통·티어 띠, 칠 안 함) / liquid(흰 명암, 게임이 약 색 칠함 = tintindex 1) / shine(약 창 하이라이트, 맨 위).
빈 주사기는 liquid 층 없이 빈 유리 창."""
import os, subprocess, tempfile

SIZE = 128  # 0.9.1(D 12-05): 64 → 128 (화면에는 보통 32~64칸으로 보임, 큰 GUI 배율·4K에서 더 선명)
INK = "#1d2230"
# 티어 띠 색: (어두움, 밝음, 그림자)
BAND = {2: ("#00c040", "#40ff80", "#008a2e"), 3: ("#0066ff", "#40a0ff", "#0040c0"),
        4: ("#ff7a00", "#ffb040", "#c05000"), 5: ("#9a20ff", "#d080ff", "#6a00c8"),
        None: ("#596172", "#7d8698", "#3e4452")}

_DEFS = """<linearGradient id="body" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#e9eef5"/><stop offset="0.35" stop-color="#ffffff"/><stop offset="1" stop-color="#cdd6e3"/></linearGradient>
<linearGradient id="grip" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#596172"/><stop offset="0.4" stop-color="#7d8698"/><stop offset="1" stop-color="#3e4452"/></linearGradient>
<linearGradient id="needle" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#8a8f99"/><stop offset="0.5" stop-color="#f4f6fa"/><stop offset="1" stop-color="#6c717c"/></linearGradient>
<linearGradient id="liq" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#f4f4f4"/><stop offset="0.4" stop-color="#ffffff"/><stop offset="1" stop-color="#d6d6d6"/></linearGradient>"""


def _band_def(tier):
    a, b, c = BAND[tier]
    return f'<linearGradient id="band" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="{a}"/><stop offset="0.4" stop-color="{b}"/><stop offset="1" stop-color="{c}"/></linearGradient>'


def _svg(inner, defs=""):
    # 512 칸에 그린 그림. 아이콘 칸에 꽉 차게 살짝 키움(가운데 기준 1.38배, 칸에 꽉 차게)
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512"><defs>{_DEFS}{defs}</defs>'
            f'<g transform="translate(256 256) scale(1.38) translate(-256 -256)"><g transform="rotate(40 256 256)">{inner}</g></g></svg>')


# 0.9.3(D 12-23): 새 주사기 모델 모양(짙은 몸통 · 긴 약 창 · 얇은 티어 띠 · 종류 색 버튼/뚜껑)
CAP = False   # True = 뚜껑 닫힌 그림
G = ({"btn": (40, 84, 60), "rear": (72, 102, 92), "band": (110, 132), "body": (84, 262, 80), "win": (142, 236, 44), "front": (246, 276, 92),
      "cap": (270, 448, 84), "end": (436, 474, 90)} if CAP else
     {"btn": (46, 94, 66), "rear": (84, 118, 106), "band": (128, 154), "body": (100, 338, 94), "win": (168, 302, 54), "front": (314, 350, 106),
      "hub": (348, 392, 62)})


def _box(k, fill, rx=10, extra=""):
    y0, y1, w = G[k]
    return f'<rect x="{256 - w / 2}" y="{y0}" width="{w}" height="{y1 - y0}" rx="{rx}" fill="{fill}" {extra}/>'


def base_svg(tier, liquid=True):
    s = f'stroke="{INK}" stroke-width="7" stroke-linejoin="round" stroke-linecap="round"'
    b0, b1 = G["band"]
    bw = G["body"][2] + 4
    w0, w1, ww = G["win"]
    col = "url(#grip)" if not liquid else "#ffffff"   # 버튼·뚜껑: 종류 색은 liquid 층이 덮음(빈 주사기는 회색)
    tip = (_box("cap", col, 8) + _box("end", "url(#dark)", 14)) if CAP else (
        f'<path d="M249 386 L263 386 L258 478 L254 478 Z" fill="url(#needle)" stroke-width="5"/>' + _box("hub", "url(#hub)", 8))
    ticks = "".join(f'<rect x="{256 + ww / 2 - 15}" y="{w0 + (w1 - w0) * i / 5 - 2:.1f}" width="13" height="4" fill="#f4f7fb"/>' for i in range(1, 5))
    win = f'<rect x="{256 - ww / 2}" y="{w0}" width="{ww}" height="{w1 - w0}" rx="8" fill="#171b26" stroke="{INK}" stroke-width="5"/>'
    if not liquid:
        win += ticks + f'<rect x="{256 - ww / 2 + 8}" y="{w0 + 8}" width="7" height="{w1 - w0 - 16}" rx="3.5" fill="#ffffff" opacity="0.35"/>'
    x = 256 - G["body"][2] / 2
    return _svg(f'''<g {s}>{tip}{_box("btn", col, 12)}{_box("body", "url(#pen)", 8)}
<rect x="{256 - bw / 2}" y="{b0}" width="{bw}" height="{b1 - b0}" rx="5" fill="url(#band)" stroke-width="5"/>
{_box("rear", "url(#dark)", 10)}{_box("front", "url(#dark)", 10)}</g>{win}
<g fill="#ffffff"><rect x="{x + 8}" y="{w0 - 6}" width="7" height="{w1 - w0 + 10}" rx="3.5" opacity="0.45"/><rect x="{x + 2}" y="{G["rear"][0] + 9}" width="8" height="{G["rear"][1] - G["rear"][0] - 18}" rx="4" opacity="0.45"/><rect x="{x + 2}" y="{G["front"][0] + 9}" width="8" height="{G["front"][1] - G["front"][0] - 18}" rx="4" opacity="0.45"/></g>''', _band_def(tier) + _PEN)


_PEN = """<linearGradient id="pen" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#59626f"/><stop offset="0.35" stop-color="#6d7785"/><stop offset="1" stop-color="#3d4550"/></linearGradient>
<linearGradient id="dark" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#3a424d"/><stop offset="0.35" stop-color="#4b5561"/><stop offset="1" stop-color="#272d36"/></linearGradient>
<linearGradient id="hub" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#cfd6de"/><stop offset="0.35" stop-color="#f7f9fc"/><stop offset="1" stop-color="#a3acb8"/></linearGradient>
<linearGradient id="tint" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#e4e4e4"/><stop offset="0.35" stop-color="#ffffff"/><stop offset="1" stop-color="#b4b4b4"/></linearGradient>"""


def liquid_svg():
    """종류 색이 칠해지는 층: 버튼 · (뚜껑) · 약. 테두리(폭 7의 안쪽 반)를 남기고 안만 칠함"""
    w0, w1, ww = G["win"]
    def inner(y0, y1, w, rx): return f'<rect x="{256 - w / 2 + 3.5}" y="{y0 + 3.5}" width="{w - 7}" height="{y1 - y0 - 3.5}" rx="{rx}" fill="url(#tint)"/>'
    out = inner(G["btn"][0], G["rear"][0] - 3.5, G["btn"][2], 9)
    if CAP:
        out += inner(G["front"][1], G["end"][0] - 3.5, G["cap"][2], 2)
    return _svg(out + f'<rect x="{256 - ww / 2 + 5}" y="{w0 + 5}" width="{ww - 10}" height="{w1 - w0 - 10}" rx="4" fill="url(#liq)"/>', _PEN)


def shine_svg():
    w0, w1, ww = G["win"]
    ticks = "".join(f'<rect x="{256 + ww / 2 - 17}" y="{w0 + (w1 - w0) * i / 5 - 2.5:.1f}" width="13" height="5" fill="{INK}" opacity="0.75"/>' for i in range(1, 5))
    sh = f'<rect x="{256 - ww / 2 + 9}" y="{w0 + 12}" width="8" height="{w1 - w0 - 30}" rx="4" opacity="0.9"/>'
    sh += f'<rect x="{256 - G["btn"][2] / 2 + 10}" y="{G["btn"][0] + 11}" width="8" height="18" rx="4" opacity="0.8"/>'
    if CAP:
        sh += f'<rect x="{256 - G["cap"][2] / 2 + 10}" y="{G["front"][1] + 14}" width="9" height="{G["end"][0] - G["front"][1] - 30}" rx="4.5" opacity="0.7"/>'
    return _svg(ticks + f'<g fill="#ffffff">{sh}</g>')


def render(svg, out_png, size=SIZE):
    with tempfile.NamedTemporaryFile("w", suffix=".svg", delete=False) as f:
        f.write(svg)
    subprocess.run(["rsvg-convert", "-w", str(size), "-h", str(size), f.name, "-o", out_png], check=True)
    os.unlink(f.name)


def make_all(tex_item_dir):
    for t in (2, 3, 4, 5):
        render(base_svg(t), os.path.join(tex_item_dir, f"syringe_icon_t{t}.png"))
    render(base_svg(None, liquid=False), os.path.join(tex_item_dir, "syringe_icon_empty.png"))
    render(liquid_svg(), os.path.join(tex_item_dir, "syringe_icon_liquid.png"))
    render(shine_svg(), os.path.join(tex_item_dir, "syringe_icon_shine.png"))
