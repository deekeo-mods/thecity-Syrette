"""0.9.0(D 12-04): 주사기 케이스 아이콘 — 필통(지퍼 파우치) 모양, 주사기 아이콘과 같은 그림체(굵은 테두리 + 단순 명암, 직접 그린 SVG → 64×64).
6칸 = 청록 파우치 / 9칸 = 더 크고 짙은 남색 파우치(주황 띠, 지퍼 두 줄). 둘 다 지퍼 틈으로 주사기 끝이 보이고 가운데에 흰 십자 패치."""
import os
import anime_icon as A

INK = A.INK


def pouch_svg(big):
    if big:
        c0, c1, c2 = "#2f4a7a", "#4f6fa8", "#1f3358"     # 남색
        x, y, w, h = 70, 170, 372, 210
        band = '<rect x="70" y="318" width="372" height="30" fill="#ff8a1c" stroke="%s" stroke-width="7"/>' % INK
    else:
        c0, c1, c2 = "#1f9a8c", "#45c9b6", "#147064"     # 청록
        x, y, w, h = 96, 196, 320, 176
        band = ""
    s = f'stroke="{INK}" stroke-width="9" stroke-linejoin="round" stroke-linecap="round"'
    zip_y = y + 26
    teeth = "".join(f'<rect x="{x + 34 + i * 18}" y="{zip_y - 5}" width="8" height="10" rx="2" fill="#c9ced8"/>' for i in range((w - 90) // 18))
    second = ""
    if big:
        second = "".join(f'<rect x="{x + 34 + i * 18}" y="{zip_y + 30}" width="8" height="10" rx="2" fill="#c9ced8"/>' for i in range((w - 90) // 18))
        second = f'<path d="M{x + 24} {zip_y + 35} L{x + w - 24} {zip_y + 35}" stroke="{INK}" stroke-width="6"/>' + second
    # 지퍼 틈으로 보이는 주사기 끝 두 개(같은 그림체: 회색 손잡이 + 티어 띠)
    s7 = s.replace('stroke-width="9"', 'stroke-width="7"')
    s6 = s.replace('stroke-width="9"', 'stroke-width="6"')
    peek = (f'<g {s7}>'
            f'<rect x="{x + 70}" y="{y - 84}" width="40" height="96" rx="10" fill="url(#grip)" transform="rotate(-12 {x + 90} {y})"/>'
            f'<rect x="{x + 66}" y="{y - 6}" width="48" height="18" rx="6" fill="#ff7a00" transform="rotate(-12 {x + 90} {y})"/>'
            f'<rect x="{x + 132}" y="{y - 70}" width="40" height="84" rx="10" fill="url(#grip)" transform="rotate(8 {x + 152} {y})"/>'
            f'<rect x="{x + 128}" y="{y - 4}" width="48" height="18" rx="6" fill="#0066ff" transform="rotate(8 {x + 152} {y})"/></g>')
    cx, cy = x + w / 2 + (30 if big else 20), y + h / 2 + (14 if big else 18)
    cross = (f'<rect x="{cx - 40}" y="{cy - 40}" width="80" height="80" rx="14" fill="#ffffff" stroke="{INK}" stroke-width="7"/>'
             f'<path d="M{cx - 12} {cy - 28} h24 v16 h16 v24 h-16 v16 h-24 v-16 h-16 v-24 h16 Z" fill="#e8343a"/>')
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512"><defs>
<linearGradient id="pouch" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="{c1}"/><stop offset="0.45" stop-color="{c0}"/><stop offset="1" stop-color="{c2}"/></linearGradient>
<linearGradient id="grip" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#596172"/><stop offset="0.4" stop-color="#7d8698"/><stop offset="1" stop-color="#3e4452"/></linearGradient></defs>
<g transform="translate(256 270) scale(1.32) translate(-256 -256)"><g transform="rotate(-8 256 256)">
{peek}
<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{h // 2.6:.0f}" fill="url(#pouch)" {s}/>
{band}
<path d="M{x + 24} {zip_y} L{x + w - 24} {zip_y}" stroke="{INK}" stroke-width="6"/>{teeth}{second}
<g {s6}><rect x="{x + w - 70}" y="{zip_y - 10}" width="34" height="20" rx="6" fill="#c9ced8"/><rect x="{x + w - 62}" y="{zip_y + 8}" width="18" height="34" rx="6" fill="#9aa1ad"/></g>
<rect x="{x + 22}" y="{y + 50}" width="{w * 0.5:.0f}" height="12" rx="6" fill="#ffffff" opacity="0.35"/>
{cross}
</g></g></svg>'''


def make_all(tex_item_dir):
    A.render(pouch_svg(False), os.path.join(tex_item_dir, "injector_case.png"))
    A.render(pouch_svg(True), os.path.join(tex_item_dir, "large_injector_case.png"))


if __name__ == "__main__":
    import sys
    make_all(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "res", "assets", "syrette", "textures", "item"))
