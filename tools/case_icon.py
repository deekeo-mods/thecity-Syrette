"""0.9.0(D 12-04 15:58): 주사기 케이스 아이콘 — 열린 하드 케이스(안경집 모양), 주사기와 같은 그림체(굵은 테두리 + 단순 명암, 직접 그린 SVG → 64×64).
뚜껑이 뒤로 열려 있고, 회색 스펀지 안에 주사기가 누워 있음. 6칸 = 짙은 회색(주사기 2개), 9칸 = 남색 + 주황 줄(주사기 3개). 앞면에 약 방울 표시.
(D가 보여 준 안경집 사진은 모양 참고만, 그림은 직접 그림)"""
import os
import anime_icon as A

INK = A.INK


def pen(x, y, length, band):
    """누운 주사기(0.9.3 새 모양 단순판): 종류 색 버튼 · 짙은 몸통 · 약 창 · 밝은 받침 · 바늘"""
    s = f'stroke="{INK}" stroke-width="5" stroke-linejoin="round"'
    e = x + length
    return (f'<g {s}>'
            f'<path d="M{e} {y + 10} L{e + 32} {y + 13} L{e} {y + 16} Z" fill="#dfe3ea" stroke-width="4"/>'
            f'<rect x="{e - 22}" y="{y + 5}" width="24" height="16" rx="4" fill="#eef1f5"/>'
            f'<rect x="{x}" y="{y + 3}" width="26" height="20" rx="6" fill="{band}"/>'
            f'<rect x="{x + 20}" y="{y}" width="{length - 40}" height="26" rx="6" fill="#59626f"/>'
            f'<rect x="{x + 58}" y="{y + 6}" width="{length - 104}" height="14" rx="4" fill="{band}"/></g>'
            f'<rect x="{x + 64}" y="{y + 9}" width="{length - 130}" height="4" rx="2" fill="#ffffff" opacity="0.8"/>')


def case_svg(big):
    if big:
        c0, c1, c2 = "#2f4a7a", "#4f6fa8", "#1f3358"     # 남색
        bands, stripe = ["#ff7a00", "#0066ff", "#00c040"], True
    else:
        c0, c1, c2 = "#4a515e", "#6b7383", "#323843"     # 짙은 회색
        bands, stripe = ["#ff7a00", "#0066ff"], False
    s = f'stroke="{INK}" stroke-width="9" stroke-linejoin="round"'
    # 뚜껑(뒤, 열림): 바깥 껍데기 + 안쪽 스펀지(홈 몇 개)
    lid = (f'<rect x="78" y="96" width="356" height="150" rx="66" fill="url(#shell)" {s}/>'
           f'<rect x="100" y="114" width="312" height="112" rx="50" fill="url(#foam)" stroke="{INK}" stroke-width="6"/>'
           + "".join(f'<path d="M{150 + i * 70} 150 l22 26 l-44 0 Z" fill="#b9bec8" stroke="{INK}" stroke-width="4" stroke-linejoin="round"/>' for i in range(3)))
    # 바닥(앞): 껍데기 + 위가 열린 스펀지 홈 + 주사기
    base = (f'<rect x="58" y="228" width="396" height="176" rx="80" fill="url(#shell)" {s}/>'
            f'<rect x="84" y="240" width="344" height="92" rx="44" fill="url(#foam)" stroke="{INK}" stroke-width="6"/>')
    ys = [250, 278, 306][:len(bands)] if big else [258, 292]
    pens = "".join(pen(112, y, 220, b) for y, b in zip(ys, bands))
    if big:
        pens = "".join(pen(104 + i * 6, 246 + i * 27, 212, b) for i, b in enumerate(bands))
    front = ""
    if stripe:
        front += f'<rect x="64" y="350" width="384" height="18" fill="#ff8a1c" stroke="{INK}" stroke-width="5"/>'
    cx, cy = 256, 372 if not big else 384
    # 앞면 표시 = 약 방울(0.9.3: 빨간 십자는 적십자 표장이라 뺌)
    front += (f'<rect x="{cx - 26}" y="{cy - 22}" width="52" height="44" rx="10" fill="#ffffff" stroke="{INK}" stroke-width="5"/>'
              f'<path d="M{cx} {cy - 17} C {cx + 8} {cy - 5} {cx + 13} {cy} {cx + 13} {cy + 6} A13 12 0 0 1 {cx - 13} {cy + 6} C {cx - 13} {cy} {cx - 8} {cy - 5} {cx} {cy - 17} Z" fill="#1fa3b8"/>')
    shine = f'<rect x="96" y="104" width="160" height="10" rx="5" fill="#ffffff" opacity="0.25"/>'
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512"><defs>
<linearGradient id="shell" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{c1}"/><stop offset="0.5" stop-color="{c0}"/><stop offset="1" stop-color="{c2}"/></linearGradient>
<linearGradient id="foam" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#c9ced6"/><stop offset="1" stop-color="#e6e9ee"/></linearGradient>
<linearGradient id="grip" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#7d8698"/><stop offset="1" stop-color="#3e4452"/></linearGradient></defs>
<g transform="translate(256 256) scale(1.24) translate(-256 -256)"><g transform="rotate(-10 256 256)">
{lid}{shine}{base}{pens}{front}
</g></g></svg>'''


def make_all(tex_item_dir):
    A.render(case_svg(False), os.path.join(tex_item_dir, "injector_case.png"))
    A.render(case_svg(True), os.path.join(tex_item_dir, "large_injector_case.png"))


if __name__ == "__main__":
    import sys
    make_all(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "res", "assets", "syrette", "textures", "item"))
