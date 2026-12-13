"""0.9.2(D 12-13): 버프 아이콘 = 그 주사기 아이콘(티어 몸통 + 약 색 + 반짝임 + 종류 배지)을 줄인 것.
python3 tools/effect_from_injector.py → res/assets/syrette/textures/mob_effect/*.png (64×64)"""
import colorsys, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "res", "assets", "syrette", "textures")
SIZE = 72  # 0.9.2(D 12-13): 36은 자글자글 → 72 (GUI 크기 4에서 1:1, 2에서 2:1)
# 효과 id → 주사기 id (티어·색은 make_assets.TYPES)
MAP = {"painkiller": "painkiller", "stimulant": "stimulant", "berserk": "berserk", "focus": "focus", "endurance": "endurance",
       "immunized": "vaccine", "mana_surge": "mana", "heart_tonic": "heart_tonic", "barrier": "shield", "xp_boost": "xp_boost",
       "bleed_guard": "hemostatic", "light_load": "light_load", "heavy_armor": "heavy_armor", "brute_force": "brute_force",
       "marksman": "marksman", "evasion": "evasion", "stealth": "stealth", "climbing": "climbing"}


def vivid(c):  # ClientSetup.vivid와 같게
    r, g, b = (c >> 16) & 255, (c >> 8) & 255, c & 255
    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
    s, v = min(1, s * 1.35), max(0.85, v)
    return tuple(int(round(x * 255)) for x in colorsys.hsv_to_rgb(h, s, v))


def icon(tid, tier, color):
    item = os.path.join(ROOT, "item")
    base = Image.open(os.path.join(item, f"syringe_icon_t{tier}.png")).convert("RGBA")
    liq = Image.open(os.path.join(item, "syringe_icon_liquid.png")).convert("RGBA")
    cr, cg, cb = vivid(color)
    px = liq.load()
    for y in range(liq.height):
        for x in range(liq.width):
            r, g, b, a = px[x, y]
            px[x, y] = (r * cr // 255, g * cg // 255, b * cb // 255, a)
    out = base.copy()
    for layer in (liq, Image.open(os.path.join(item, "syringe_icon_shine.png")).convert("RGBA"),
                  Image.open(os.path.join(item, f"syringe_badge_{tid}.png")).convert("RGBA")):
        out = Image.alpha_composite(out, layer)
    # 투명한 곳의 검은 색이 가장자리로 번지지 않게 알파를 곱한 채로 줄임(D 12-13: 테두리가 깨져 보이던 것)
    small = out.convert("RGBa").resize((SIZE, SIZE), Image.LANCZOS).convert("RGBA")
    # 반쯤 투명한 가장자리는 0 또는 불투명으로(마크 GUI에서 흐린 테두리가 지저분하게 보임)
    px = small.load()
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = px[x, y]
            px[x, y] = (r, g, b, 0) if a < 90 else (r, g, b, 255)
    return small


def make_all(types):
    t = {tid: (tier, col) for tid, tier, col in types}
    d = os.path.join(ROOT, "mob_effect")
    os.makedirs(d, exist_ok=True)
    for eff, tid in MAP.items():
        icon(tid, *t[tid]).save(os.path.join(d, eff + ".png"))


if __name__ == "__main__":
    import sys; sys.path.insert(0, os.path.dirname(__file__))
    from make_assets import TYPES
    make_all(TYPES)
