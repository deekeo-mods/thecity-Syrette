"""0.9.1(D 12-05): 주사기 아이콘 왼쪽 위에 붙는 종류 표시(동그란 배지 + 흰 기호). 주사기끼리 구분이 잘 안 돼서.
전부 직접 그린 SVG 기호(외부 그림 없음). 배지 색 = 그 주사기 약 색(또렷하게), 테두리 = 아이콘 선 색."""
import colorsys, os
from anime_icon import INK, render

# 기호: 가운데 (0,0), 반지름 약 38 칸 안에 그림. 흰색으로 칠함(stroke 기호는 fill 없음)
W = 'fill="#ffffff"'
def L(w=11):
    return f'fill="none" stroke="#ffffff" stroke-width="{w}" stroke-linecap="round" stroke-linejoin="round"'
GLYPH = {
    "first_aid":  f'<path {W} d="M-10 -32 h20 v22 h22 v20 h-22 v22 h-20 v-22 h-22 v-20 h22 z"/>',
    "antidote":   f'<path {W} d="M-10 -34 h20 v18 l18 34 a10 10 0 0 1 -9 16 h-38 a10 10 0 0 1 -9 -16 l18 -34 z"/>',
    "vaccine":    f'<circle {W} cx="0" cy="0" r="15"/><g {L(7)}>' + "".join(
                      f'<g transform="rotate({a})"><line x1="0" y1="-18" x2="0" y2="-28"/><circle cx="0" cy="-32" r="3" fill="#ffffff"/></g>' for a in range(0, 360, 60)) + '</g>'
                  f'<line x1="-32" y1="32" x2="32" y2="-32" stroke="{INK}" stroke-width="13" stroke-linecap="round"/>'
                  f'<line x1="-32" y1="32" x2="32" y2="-32" stroke="#ffffff" stroke-width="6" stroke-linecap="round"/>',
    "endurance":  f'<path {W} d="M-26 -34 h52 v8 l-20 24 l20 24 v8 h-52 v-8 l20 -24 l-20 -24 z"/>',
    "painkiller": f'<g transform="rotate(-45)"><rect {W} x="-34" y="-14" width="68" height="28" rx="14"/></g><line x1="-8" y1="8" x2="8" y2="-8" stroke="{INK}" stroke-width="6" transform="translate(0 0)"/>',
    "stimulant":  f'<path {W} d="M6 -36 L-22 4 h18 l-6 32 l28 -42 h-18 z"/>',
    "cleanse":    f'<path {W} d="M0 -36 Q6 -6 36 0 Q6 6 0 36 Q-6 6 -36 0 Q-6 -6 0 -36 z"/>',
    "mana":       f'<path {W} d="M0 -36 L24 -8 L0 36 L-24 -8 z"/><path d="M-24 -8 h48" stroke="{INK}" stroke-width="4"/>',
    "combat":     f'<g transform="rotate(45)"><path {W} d="M-6 -36 h12 v44 h-12 z"/><rect {W} x="-18" y="8" width="36" height="9" rx="3"/><rect {W} x="-5" y="17" width="10" height="17" rx="3"/></g>',
    "strong_stimulant": f'<path {W} d="M-2 -36 L-28 2 h14 l-6 30 l26 -40 h-14 z"/><path {W} d="M20 -36 L4 -10 h10 l-4 18 l20 -28 h-10 z"/>',
    "berserk":    f'<path {W} d="M2 -38 C 30 -12 30 12 22 26 C 14 38 -14 38 -22 26 C -30 12 -24 -4 -12 -14 C -12 -2 -6 4 0 4 C -6 -14 -4 -26 2 -38 z"/>',
    "focus":      f'<g {L(8)}><circle cx="0" cy="0" r="22"/><line x1="0" y1="-36" x2="0" y2="-12"/><line x1="0" y1="12" x2="0" y2="36"/><line x1="-36" y1="0" x2="-12" y2="0"/><line x1="12" y1="0" x2="36" y2="0"/></g>',
    "regen":      f'<path {W} d="M-26 26 C -30 -10 -4 -34 30 -32 C 32 0 10 26 -26 26 z"/><path d="M-22 22 L 16 -18" stroke="{INK}" stroke-width="5" stroke-linecap="round"/>',
    "hemostatic": f'<path {W} d="M0 -38 C 14 -18 26 -4 26 12 A26 26 0 0 1 -26 12 C -26 -4 -14 -18 0 -38 z"/><rect x="-16" y="4" width="32" height="10" rx="3" fill="{INK}"/>',
    "light_load": f'<path {W} d="M28 -34 C -4 -30 -24 -6 -26 24 L-32 34 L-24 30 C 0 26 22 6 28 -34 z"/><path d="M-22 26 L 18 -22" stroke="{INK}" stroke-width="4" stroke-linecap="round"/>',
    "climbing":   f'<g {L(8)}><line x1="-16" y1="-36" x2="-16" y2="36"/><line x1="16" y1="-36" x2="16" y2="36"/><line x1="-16" y1="-18" x2="16" y2="-18"/><line x1="-16" y1="0" x2="16" y2="0"/><line x1="-16" y1="18" x2="16" y2="18"/></g>',
    "warming":    f'<circle {W} cx="0" cy="0" r="15"/><g {L(7)}>' + "".join(
                      f'<line x1="0" y1="-23" x2="0" y2="-35" transform="rotate({a})"/>' for a in range(0, 360, 45)) + '</g>',
    "cooling":    f'<g {L(7)}>' + "".join(
                      f'<g transform="rotate({a})"><line x1="0" y1="0" x2="0" y2="-36"/><line x1="0" y1="-22" x2="-9" y2="-30"/><line x1="0" y1="-22" x2="9" y2="-30"/></g>' for a in range(0, 360, 60)) + '</g>',
    "heart_tonic": f'<path {W} d="M0 34 C -40 6 -36 -30 -14 -30 C -4 -30 0 -22 0 -18 C 0 -22 4 -30 14 -30 C 36 -30 40 6 0 34 z"/>',
    "shield":     f'<path {W} d="M0 -36 L30 -24 C 30 6 18 26 0 36 C -18 26 -30 6 -30 -24 z"/>',
    "evasion":    f'<g {L(10)}><path d="M-26 -26 L-4 0 L-26 26"/><path d="M4 -26 L26 0 L4 26"/></g>',
    "calming":    f'<path {W} d="M10 -34 A34 34 0 1 0 34 10 A26 26 0 1 1 10 -34 z"/>',
    "stealth":    f'<path {W} d="M-36 0 C -20 -24 20 -24 36 0 C 20 24 -20 24 -36 0 z"/><circle cx="0" cy="0" r="10" fill="{INK}"/><line x1="-30" y1="30" x2="30" y2="-30" stroke="{INK}" stroke-width="12" stroke-linecap="round"/><line x1="-30" y1="30" x2="30" y2="-30" stroke="#ffffff" stroke-width="5" stroke-linecap="round"/>',
    "brute_force": f'<g transform="rotate(-35)"><rect {W} x="-26" y="-34" width="52" height="24" rx="5"/><rect {W} x="-6" y="-12" width="12" height="48" rx="4"/></g>',
    "marksman":   f'<g {L(7)}><circle cx="0" cy="0" r="30"/><circle cx="0" cy="0" r="16"/></g><circle {W} cx="0" cy="0" r="6"/>',
    "heavy_armor": f'<path {W} d="M-34 -22 L-16 -32 C -8 -22 8 -22 16 -32 L34 -22 L26 -4 L18 -8 V34 H-18 V-8 L-26 -4 z"/>',
    "mining":     f'<g transform="rotate(-45)"><path {W} d="M-34 -14 Q0 -34 34 -14 L30 -6 Q0 -22 -30 -6 z"/><rect {W} x="-5" y="-22" width="10" height="58" rx="4"/></g>',
    "strong_mining": f'<g transform="rotate(-45)"><path {W} d="M-34 -14 Q0 -34 34 -14 L30 -6 Q0 -22 -30 -6 z"/><rect {W} x="-5" y="-22" width="10" height="58" rx="4"/></g><path {W} d="M22 14 L30 30 L14 22 z"/>',
    "resistance": f'<path {W} d="M0 -36 L30 -24 C 30 6 18 26 0 36 C -18 26 -30 6 -30 -24 z"/><path d="M-12 0 L-2 10 L14 -10" fill="none" stroke="{INK}" stroke-width="7" stroke-linecap="round" stroke-linejoin="round"/>',
    "xp_boost":   f'<path {W} d="M0 -36 L10 -10 L36 0 L10 10 L0 36 L-10 10 L-36 0 L-10 -10 z"/>',
    "strong_xp_boost": f'<path {W} d="M0 -36 L10 -10 L36 0 L10 10 L0 36 L-10 10 L-36 0 L-10 -10 z"/><circle cx="0" cy="0" r="9" fill="{INK}"/>',
    "conduit":    f'<circle {W} cx="0" cy="0" r="30"/><circle cx="0" cy="0" r="14" fill="{INK}"/><circle {W} cx="0" cy="0" r="7"/>',
    "dolphin":    f'<path {W} d="M-34 10 C -20 -24 16 -30 30 -10 L36 -20 L36 2 L24 0 C 12 -14 -10 -10 -20 8 z"/><path {W} d="M-14 -16 L-4 -30 L2 -18 z"/>',
    "luck":       f'<g {W}>' + "".join(f'<circle cx="{x}" cy="{y}" r="15"/>' for x, y in ((0, -16), (16, 0), (0, 16), (-16, 0))) + '</g><circle cx="0" cy="0" r="5" fill="{INK}"/>',
    "potion":     f'<path {W} d="M-8 -36 h16 v16 c16 6 24 18 24 32 a30 26 0 0 1 -64 0 c0 -14 8 -26 24 -32 z"/><rect x="-11" y="-38" width="22" height="8" rx="2" fill="{INK}"/>',
}


def vivid_hex(c):
    """ClientSetup.vivid과 같은 규칙: 채도 ×1.35, 밝기 최소 0.85"""
    r, g, b = [(c >> s & 255) / 255 for s in (16, 8, 0)]
    h, s, v = colorsys.rgb_to_hsv(r, g, b)
    r, g, b = colorsys.hsv_to_rgb(h, min(1, s * 1.35), max(0.85, v))
    return "#%02x%02x%02x" % (int(r * 255), int(g * 255), int(b * 255))


def darker(hexc, k=0.62):
    r, g, b = (int(hexc[i:i + 2], 16) for i in (1, 3, 5))
    return "#%02x%02x%02x" % (int(r * k), int(g * k), int(b * k))


def badge_svg(kind, color_hex):
    # 512 칸 그림의 왼쪽 위(주사기는 왼쪽 아래 → 오른쪽 위 대각선이라 이 자리가 비어 있음)
    cx, cy, r = 112, 112, 100
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">'
            f'<defs><radialGradient id="bg" cx="0.35" cy="0.3" r="0.8"><stop offset="0" stop-color="{color_hex}"/>'
            f'<stop offset="1" stop-color="{darker(color_hex)}"/></radialGradient></defs>'
            f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="url(#bg)" stroke="{INK}" stroke-width="14"/>'
            f'<g transform="translate({cx} {cy}) scale(2.1)">'
            f'<g transform="translate(3 3)" opacity="0.35">{GLYPH[kind].replace("#ffffff", INK)}</g>{GLYPH[kind]}</g></svg>')


def make_all(tex_item_dir, types):
    """types = [(id, tier, color)] → syringe_badge_<id>.png (포션 주사기는 게임에서 버프 아이콘으로 — client/PotionBadge)"""
    for tid, _tier, col in types:
        render(badge_svg(tid, vivid_hex(col)), os.path.join(tex_item_dir, f"syringe_badge_{tid}.png"))


# ---- 포션 주사기용 작은 포션 병(D 12-05: 버프 아이콘 아래에 살짝 겹치는 병 — 게임 병 아이템 대신 우리 그림체)
# 층 2개: glass(테두리·유리·마개, 칠 안 함) / liquid(흰 명암, 게임이 포션 색을 곱해 칠함)
def _bottle(inner):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 64 64" width="64" height="64">{inner}</svg>'


BOTTLE_GLASS = _bottle(
    f'<path d="M25 6 h14 v12 c11 4 17 13 17 23 a24 20 0 0 1 -48 0 c0 -10 6 -19 17 -23 z" fill="#e8f6ff" fill-opacity="0.22" stroke="{INK}" stroke-width="4.5" stroke-linejoin="round"/>'
    f'<rect x="22" y="2" width="20" height="9" rx="3" fill="#a0724a" stroke="{INK}" stroke-width="4"/>'
    '<path d="M17 36 c0 -6 3 -10 7 -13" fill="none" stroke="#ffffff" stroke-width="4" stroke-linecap="round" opacity="0.9"/>')
BOTTLE_LIQUID = _bottle(
    '<path d="M14 30 h36 c4 3 6 7 6 11 a24 20 0 0 1 -48 0 c0 -4 2 -8 6 -11 z" fill="#ffffff"/>'
    '<path d="M44 40 a18 14 0 0 1 -6 13" fill="none" stroke="#d8d8d8" stroke-width="4" stroke-linecap="round"/>')


def make_bottle(tex_item_dir):
    render(BOTTLE_LIQUID, os.path.join(tex_item_dir, "mini_bottle_liquid.png"), size=64)
    render(BOTTLE_GLASS, os.path.join(tex_item_dir, "mini_bottle_glass.png"), size=64)
