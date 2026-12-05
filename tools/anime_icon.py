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


def base_svg(tier, liquid=True):
    s = f'stroke="{INK}" stroke-width="7" stroke-linejoin="round" stroke-linecap="round"'
    win = '<rect x="226" y="144" width="60" height="76" rx="8" fill="#eef8ff" stroke="%s" stroke-width="4"/>' % INK
    if not liquid:   # 빈 창: 유리 반사만
        win += '<rect x="236" y="152" width="8" height="58" rx="4" fill="#ffffff"/><rect x="266" y="152" width="6" height="30" rx="3" fill="#cfe6f5"/>'
    return _svg(f'''<g {s}>
<path d="M250 392 L262 392 L258 478 L254 478 Z" fill="url(#needle)" stroke-width="5"/>
<rect x="232" y="44" width="48" height="56" rx="12" fill="url(#grip)"/>
<rect x="210" y="88" width="92" height="48" rx="14" fill="url(#grip)"/>
<rect x="216" y="134" width="80" height="96" rx="10" fill="#dff3ff"/>
<rect x="216" y="228" width="80" height="170" rx="16" fill="url(#body)"/>
<rect x="208" y="300" width="96" height="44" rx="12" fill="url(#band)"/>
</g>{win}
<g fill="{INK}" opacity="0.12"><rect x="272" y="236" width="20" height="156" rx="8"/></g>
<g fill="#ffffff"><rect x="228" y="240" width="10" height="140" rx="5"/><rect x="222" y="306" width="8" height="30" rx="4" opacity="0.8"/><rect x="222" y="96" width="8" height="30" rx="4" opacity="0.55"/></g>''', _band_def(tier))


def liquid_svg():
    return _svg('<rect x="228" y="146" width="56" height="72" rx="6" fill="url(#liq)"/>'
                f'<rect x="270" y="146" width="14" height="72" rx="6" fill="{INK}" opacity="0.05"/>')


def shine_svg():
    return _svg('<g fill="#ffffff"><rect x="232" y="150" width="9" height="60" rx="4.5" opacity="0.9"/><circle cx="236" cy="222" r="4"/></g>')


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
