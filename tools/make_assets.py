"""Syrette 그림·소리·모델·데이터 JSON 생성기 (전부 자체 제작, 외부 그림 없음).
실행: python3 tools/make_assets.py  (syrette 폴더에서) → res/ 아래에 파일을 씀.
"""
import json, math, os, random, struct, subprocess, wave
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), "..", "res")
A = os.path.join(ROOT, "assets", "syrette")
D = os.path.join(ROOT, "data")

TYPES = [  # id, tier, color  (InjectorType.java와 같게)
    ("first_aid", 2, 0xD83A3A), ("antidote", 2, 0x5BC85B), ("vaccine", 2, 0xE8E070), ("endurance", 2, 0xE0A040),
    ("painkiller", 3, 0xB0B0D8), ("stimulant", 3, 0x40B8F0), ("cleanse", 3, 0x70F0D8), ("mana", 3, 0x6A5CF0),
    ("combat", 4, 0xB01C2C), ("strong_stimulant", 4, 0x2060F0), ("berserk", 4, 0xF05020), ("focus", 4, 0xC040E0),
    ("regen", 5, 0xF070B0),
    # 0.9.1(D 12-05): 옛 More Potion Effects·Cold Sweat 포션 14종 → 주사기 (색 = 옛 포션 색)
    ("hemostatic", 2, 0xC2185B), ("light_load", 2, 0xF5B041), ("climbing", 2, 0x229954),
    # 0.9.2(D 12-13): 내한·내열 뺌
    ("heart_tonic", 3, 0xE74C3C), ("shield", 3, 0xF4D03F), ("evasion", 3, 0x5CF0A0), ("calming", 3, 0x6FB7FF),
    ("stealth", 3, 0x34495E), ("brute_force", 3, 0xA04000), ("marksman", 3, 0xA569BD),
    ("heavy_armor", 4, 0x5D6D7E),
    # 0.9.1(D 12-06): 바닐라·자체 효과 (다른 모드 필요 없음)
    ("mining", 2, 0xE6C229), ("strong_mining", 3, 0xF0A500), ("resistance", 4, 0x8E44AD),
    ("xp_boost", 3, 0x7ED957), ("strong_xp_boost", 4, 0x3CC46E),
    ("conduit", 3, 0x1DA1A8), ("dolphin", 2, 0x5DADE2), ("luck", 3, 0x59C135),
]
# 필요한 모드(없으면 제작법이 안 생김)
# 0.9.2(D 12-13): More Potion Effects 안 씀 — 그 8종은 자체 효과(필요 모드 없음), 진정 = Frayed 긴장 완화제
NEEDS = {"mana": "irons_spellbooks", "vaccine": "hordes", "calming": "frayed"}
TIER_CAP = {2: (150, 155, 160), 3: (70, 130, 200), 4: (200, 150, 40), 5: (170, 70, 200)}


def w(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def rgb(c):
    return ((c >> 16) & 255, (c >> 8) & 255, c & 255)


def dist_seg(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    t = max(0.0, min(1.0, ((px - ax) * vx + (py - ay) * vy) / (vx * vx + vy * vy)))
    cx, cy = ax + t * vx, ay + t * vy
    return math.hypot(px - cx, py - cy), t


def syringe(liquid, cap, liquid_layer_only=False, body_only=False):
    """16x16 주사기: 왼쪽 아래 누름대 → 오른쪽 위 바늘(바닐라 도구처럼 대각선)"""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    A0, B0 = (5.0, 10.0), (10.6, 4.4)  # 몸통 축
    for y in range(16):
        for x in range(16):
            cx, cy = x + 0.5, y + 0.5
            d, t = dist_seg(cx, cy, *A0, *B0)
            if d <= 2.05:
                if d > 1.3:   # 테두리(유리)
                    c = (60, 66, 74, 255)
                elif t < 0.12:  # 몸통 끝 마개
                    c = (110, 116, 124, 255)
                else:          # 안쪽: 액체(앞 75%) / 빈 유리
                    c = (*liquid, 255) if t < 0.78 else (200, 225, 235, 170)
                if liquid_layer_only:
                    if d <= 1.3 and 0.12 <= t < 0.78:
                        px[x, y] = (255, 255, 255, 255)
                    continue
                if body_only and d <= 0.95 and 0.12 <= t < 0.78:
                    c = (200, 225, 235, 170)
                px[x, y] = c
    if liquid_layer_only:
        return img
    # 바늘
    for (x, y) in [(11, 4), (12, 3), (13, 2), (14, 1)]:
        px[x, y] = (205, 210, 215, 255)
    px[14, 1] = (240, 240, 245, 255)
    # 손잡이 날개(몸통 끝에 수직)
    for (x, y) in [(3, 9), (4, 9), (6, 12), (6, 11)]:
        px[x, y] = (70, 76, 84, 255)
    # 누름대 막대 + 끝 마개(티어 색)
    for (x, y) in [(4, 11), (3, 12)]:
        px[x, y] = (150, 156, 164, 255)
    for (x, y) in [(1, 13), (2, 13), (2, 14), (3, 14), (1, 12)]:
        px[x, y] = (*cap, 255)
    # 유리 반짝임
    px[8, 6] = (255, 255, 255, 200)
    return img



TIER_CAP2 = {2: (70, 205, 105), 3: (55, 150, 255), 4: (255, 150, 30), 5: (190, 90, 255)}


def icon_layers(cap):
    """아이콘(0.4.0, 펜형 자가주사기): 왼쪽 아래 = 누르는 버튼(티어 색), 오른쪽 위 = 투명 바늘 덮개 + 어두운 끝.
    픽셀 가운데가 펜 모양 안에 드는지로 칠하고, 바깥 테두리 1칸을 어둡게. 돌려줌: (몸통 층, 약 층)"""
    base = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    liq = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    b, l = base.load(), liq.load()
    ax0, ax1 = (1.4, 14.6), (14.6, 1.4)
    L = math.hypot(ax1[0] - ax0[0], ax1[1] - ax0[1])
    ux, uy = (ax1[0] - ax0[0]) / L, (ax1[1] - ax0[1]) / L
    capd = tuple(max(0, c - 80) for c in cap) + (255,)
    capl = tuple(min(255, c + 60) for c in cap) + (255,)
    def shade(d, light, mid, dark):
        return light if d < -0.55 else (dark if d > 0.55 else mid)
    inside = [[False] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            px, py = x + 0.5 - ax0[0], y + 0.5 - ax0[1]
            t = (px * ux + py * uy) / L
            d = px * uy - py * ux
            if t < 0 or t > 1: continue
            if t < 0.10: hw, part = 1.3, "btn"
            elif t < 0.80: hw, part = 1.75, "body"
            elif t < 0.94: hw, part = 1.25, "tip"
            else: hw, part = 1.0, "end"
            if abs(d) > hw: continue
            inside[y][x] = True
            if part == "btn":
                c = shade(d, capl, (*cap, 255), capd)
            elif part == "tip":
                c = shade(d, (240, 250, 255, 255), (205, 225, 235, 255), (160, 180, 192, 255))
            elif part == "end":
                c = (70, 74, 82, 255)
            else:
                if 0.17 < t < 0.24:  # 손잡이 띠
                    c = shade(d, (150, 156, 166, 255), (118, 124, 134, 255), (92, 98, 108, 255))
                elif 0.30 < t < 0.36 or 0.42 < t < 0.73:  # 종류 띠 / 약 창
                    c = (205, 220, 230, 255)
                    l[x, y] = shade(d, (255, 255, 255, 255), (240, 240, 240, 255), (196, 196, 196, 255))
                    if 0.42 < t < 0.73 and abs(d) > 1.2: l[x, y] = (0, 0, 0, 0); c = (120, 126, 136, 255)
                else:
                    c = shade(d, (255, 255, 255, 255), (244, 245, 247, 255), (208, 210, 214, 255))
            b[x, y] = c
    for y in range(16):
        for x in range(16):
            if inside[y][x]: continue
            if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and inside[y + dy][x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                b[x, y] = (34, 38, 46, 255)
    return base, liq


PEN_SRC = os.path.join(os.path.dirname(__file__), "pen_src")


def parts_texture():
    """0.6.1: D가 Blockbench로 칠한 64×64 그림(tools/pen_src/syringe_parts.png)을 그대로 쓰고,
    빈 칸(16,0)에 2티어 띠 색만 더함(D가 (8,4)를 바늘 색으로 바꿔서)."""
    img = Image.open(os.path.join(PEN_SRC, "syringe_parts.png")).convert("RGBA")
    px = img.load()
    c = TIER_CAP2[2]; edge = tuple(max(0, v - 60) for v in c) + (255,)
    for y in range(0, 4):
        for x in range(16, 20):
            if px[x, y][3] == 0:
                px[x, y] = edge if (x in (16, 19) or y in (0, 3)) else (*c, 255)
    return img


# 티어 띠 색 칸(64×64 그림의 픽셀 위치)
CAP_PX = {2: (16, 0), 3: (12, 4), 4: (0, 8), 5: (4, 8)}
LIQ_PX = (4, 0)   # 흰색 → 게임이 약 색으로 칠함(tintindex 1)


def _uv(px0, tex=64):
    u0, v0 = px0; k = 16 / tex
    return [(u0 + 0.5) * k, (v0 + 0.5) * k, (u0 + 3.5) * k, (v0 + 3.5) * k]


def _faces(uv, tint=False):
    f = {"uv": uv, "texture": "#p"}
    if tint:
        f["tintindex"] = 1
    return {d: dict(f) for d in ("north", "east", "south", "west", "up", "down")}


def _flipped_rot(rot):
    """바늘이 -Y인 D 모델을 예전(+Y) 모델과 똑같이 보이게: R' = R · Rx(180)"""
    from scipy.spatial.transform import Rotation as Rr
    r = Rr.from_euler("XYZ", rot, degrees=True) * Rr.from_euler("X", 180, degrees=True)
    return [round(float(v), 2) for v in r.as_euler("XYZ", degrees=True)]


def syringe_model(tier, liquid=True):
    """0.6.1: D가 Blockbench로 만든 펜(tools/pen_src/pen.json, 바늘이 -Y 아래). 부품은 이름으로 찾음.
    약띠 = 티어 색, 종류띠(유리 창) 안에 약(게임이 색 칠함), """
    src = json.load(open(os.path.join(PEN_SRC, "pen.json"), encoding="utf-8"))
    el = []
    for e in src["elements"]:
        e = json.loads(json.dumps(e))
        n = e.get("name")
        if n == "창 안 약":
            continue
        if n == "약띠" and tier:
            e["faces"] = _faces(_uv(CAP_PX[tier]))
        el.append(e)
        if n == "종류띠" and liquid:
            f, t = e["from"], e["to"]
            el.append({"name": "창 안 약", "from": [f[0] + 0.2, f[1] + 0.2, f[2] + 0.2], "to": [t[0] - 0.2, t[1] - 0.2, t[2] - 0.2],
                       "faces": _faces(_uv(LIQ_PX), tint=True)})
    # 약 → 유리 순서(반투명 그리기)
    el.sort(key=lambda e: 1 if e.get("name") in ("종류띠", "몸통뒤") else 0)
    d = src["display"]
    disp = dict(d)
    # 1인칭은 원본 그대로(0.6.1: 원본에 예전 모습이 되도록 돌린 값을 한 번 넣어 둠 → Blockbench 미리보기 = 게임)
    tr = d["thirdperson_righthand"]                                 # 3인칭 왼손 = D가 맞춘 오른손 거울
    disp["thirdperson_lefthand"] = {"rotation": [r * s for r, s in zip(tr.get("rotation", [0, 0, 0]), (1, -1, -1))],
                                    "translation": [-tr["translation"][0]] + tr["translation"][1:], "scale": tr["scale"]}
    return {"credit": "D (Blockbench) / syrette", "render_type": "minecraft:translucent", "texture_size": [64, 64],
            "textures": {"p": "syrette:item/syringe_parts", "particle": "syrette:item/syringe_parts"},
            "elements": el, "display": disp}


def combined(name, model3d, icon):
    """손에 들면 3D, 인벤토리·액자에서는 아이콘 (NeoForge separate_transforms)"""
    w(os.path.join(A, "models", "item", name + ".json"), {
        "loader": "neoforge:separate_transforms",
        # 0.9.1(D 12-05): GUI에서 아이콘이 블록처럼 옆 조명을 받아 흰색이 회색(약 50%)으로 어두워지던 것 → 앞 조명(평평한 아이템처럼)
        "gui_light": "front",
        "base": {"parent": model3d},
        "perspectives": {"gui": {"parent": icon}, "fixed": {"parent": icon}},
    })


def case_img(big):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    x0, y0, x1, y1 = (1, 3, 14, 13) if big else (2, 4, 13, 12)
    body = (52, 70, 58) if big else (70, 74, 82)
    edge = (26, 34, 28) if big else (34, 36, 42)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            e = x in (x0, x1) or y in (y0, y1)
            px[x, y] = (*(edge if e else body), 255)
    for x in range(x0 + 1, x1):  # 뚜껑 줄
        px[x, y0 + 2] = (*edge, 255)
    for x in range(6, 10):  # 손잡이
        px[x, y0 - 1] = (*edge, 255)
    px[6, y0 - 2] = px[9, y0 - 2] = (*edge, 255)
    for x in range(7, 9):
        px[x, y0 - 2] = (*edge, 255)
    cx, cy = (x0 + x1) // 2, (y0 + 3 + y1) // 2  # 흰 바탕 빨간 십자
    for y in range(cy - 2, cy + 3):
        for x in range(cx - 2, cx + 3):
            px[x, y] = (235, 235, 235, 255)
    for d in range(-1, 2):
        px[cx + d, cy] = (210, 40, 40, 255)
        px[cx, cy + d] = (210, 40, 40, 255)
    if big:
        for x in (x0 + 2, x1 - 2):  # 큰 케이스: 옆 띠
            for y in range(y0 + 3, y1):
                px[x, y] = (*edge, 255)
    return img


SLOT = """
....########....
...#........#...
..#..........#..
..#..........#..
...#........#...
...##########...
..#..........#..
.#....#..#....#.
.#....#..#....#.
.#............#.
.#.###....###.#.
.#............#.
.#....#..#....#.
..#...#..#...#..
...#........#...
....########....
""".split()


def slot_icon():
    """Curios 케이스 칸 실루엣: 뚜껑 열린 케이스. 색은 Curios 기본 칸 그림과 같은 #555555(전에는 칸 바탕과 같은 색이라 안 보였음)"""
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(SLOT):
        for x, c in enumerate(row):
            if c == "#": out.putpixel((x, y), (85, 85, 85, 255))
    return out


def effect_icon(color, shape):
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    px = img.load()
    c = (*rgb(color), 255)
    dark = tuple(max(0, v - 90) for v in rgb(color)) + (255,)
    for y in range(18):
        for x in range(18):
            dx, dy = x - 8.5, y - 8.5
            r = math.hypot(dx, dy)
            on = False
            if shape == "drop":
                on = (r < 5.5 and dy > -2) or (abs(dx) < (dy + 8) * 0.45 and -7 <= dy <= -1)
            elif shape == "bolt":
                on = abs((x - 9) + (y - 9) * 0.5) < 2 and 2 <= y <= 15
            elif shape == "shield":
                on = abs(dx) < 6 - max(0, dy) * 0.6 and -6 <= dy <= 7
            elif shape == "eye":
                on = abs(dy) < 4 - abs(dx) * 0.4 and abs(dx) < 8
            elif shape == "flame":
                on = r < 6 and dy > -6 or (abs(dx) < 2 and -8 < dy < -4)
            elif shape == "cross":
                on = (abs(dx) < 2 and abs(dy) < 7) or (abs(dy) < 2 and abs(dx) < 7)
            else:
                on = r < 6.5
            if on:
                px[x, y] = c
    # 테두리
    for y in range(18):
        for x in range(18):
            if px[x, y][3] == 0 and any(0 <= x + a < 18 and 0 <= y + b < 18 and px[x + a, y + b][3] == 255 and px[x + a, y + b] != dark
                                        for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = dark
    return img


def make_sound(path):
    """주사 소리: 짧은 '딸깍' + 압축 공기 '쉬익' (합성)"""
    sr = 44100
    n = int(sr * 0.42)
    rnd = random.Random(7)
    s = []
    lp = 0.0
    for i in range(n):
        t = i / sr
        v = 0.0
        if t < 0.012:  # 딸깍
            v += math.sin(2 * math.pi * 2400 * t) * (1 - t / 0.012) * 0.7
        if 0.05 < t:   # 쉬익(걸러진 잡음, 점점 작게)
            noise = rnd.uniform(-1, 1)
            lp += (noise - lp) * 0.35
            env = min(1.0, (t - 0.05) / 0.03) * math.exp(-(t - 0.05) * 7)
            v += lp * env * 0.55
        s.append(max(-1, min(1, v)))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    wav = path.replace(".ogg", ".wav")
    with wave.open(wav, "wb") as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(sr)
        f.writeframes(b"".join(struct.pack("<h", int(x * 32000)) for x in s))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-c:a", "libvorbis", "-q:a", "4", path], check=True)
    os.remove(wav)


def item_model(name, layers):
    m = {"parent": "minecraft:item/generated", "textures": {f"layer{i}": t for i, t in enumerate(layers)}}
    w(os.path.join(A, "models", "item", name + ".json"), m)


def main():
    tex = os.path.join(A, "textures")
    os.makedirs(os.path.join(tex, "item"), exist_ok=True)
    parts_texture().save(os.path.join(tex, "item", "syringe_parts.png"))
    # 아이콘(0.5.0): 3D 모델을 빛·그림자로 그려 32×32로(tools/render_icon.py). 버튼(티어 색)이 위
    import sys; sys.path.insert(0, os.path.dirname(__file__))
    from render_icon import render
    parts = os.path.join(tex, "item", "syringe_parts.png")
    VIEW = (18, -30, 160)
    for t in (2, 3, 4, 5):
        w(os.path.join(A, "models", "item", f"syringe_3d_t{t}.json"), syringe_model(t))
        base, liq = render(os.path.join(A, "models", "item", f"syringe_3d_t{t}.json"), parts, view=VIEW)
        base.save(os.path.join(tex, "item", f"syringe_icon_t{t}.png"))
    liq.save(os.path.join(tex, "item", "syringe_icon_liquid.png"))
    w(os.path.join(A, "models", "item", "syringe_3d_empty.json"), syringe_model(None, liquid=False))
    eb, _ = render(os.path.join(A, "models", "item", "syringe_3d_empty.json"), parts, view=VIEW)
    eb.save(os.path.join(tex, "item", "syringe_icon_empty.png"))
    # 0.6.2: 아이콘은 애니풍(tools/anime_icon.py)으로 덮어씀. 위 3D 그림 아이콘은 예전 방식(남겨 둠)
    from anime_icon import make_all
    make_all(os.path.join(tex, "item"))
    def icon(name, layers):
        w(os.path.join(A, "models", "item", "icon", name + ".json"),
          {"parent": "minecraft:item/generated", "textures": {f"layer{i}": t for i, t in enumerate(layers)}})
    icon("empty_syringe", ["syrette:item/syringe_icon_empty"])
    combined("empty_syringe", "syrette:item/syringe_3d_empty", "syrette:item/icon/empty_syringe")
    # 0.9.1(D 12-05): 왼쪽 위 종류 배지(주사기끼리 구분) — tools/badge_icon.py
    import badge_icon
    badge_icon.make_all(os.path.join(tex, "item"), TYPES)
    for tid, tier, col in TYPES:
        icon(tid + "_injector", [f"syrette:item/syringe_icon_t{tier}", "syrette:item/syringe_icon_liquid", "syrette:item/syringe_icon_shine",
                                 f"syrette:item/syringe_badge_{tid}"])
        combined(tid + "_injector", f"syrette:item/syringe_3d_t{tier}", f"syrette:item/icon/{tid}_injector")
    # 포션 주사기 배지는 그림 파일이 아니라 게임에서 그 포션의 버프 아이콘 + 병을 그림(client/PotionBadge)
    icon("potion_injector", ["syrette:item/syringe_icon_t3", "syrette:item/syringe_icon_liquid", "syrette:item/syringe_icon_shine"])
    combined("potion_injector", "syrette:item/syringe_3d_t3", "syrette:item/icon/potion_injector")
    # 0.9.0(D 12-04): 케이스 = 필통(지퍼 파우치) 모양, 주사기와 같은 애니풍 그림체 (옛 점 그림 case_img는 안 씀)
    import case_icon
    case_icon.make_all(os.path.join(tex, "item"))
    item_model("injector_case", ["syrette:item/injector_case"])
    item_model("large_injector_case", ["syrette:item/large_injector_case"])
    os.makedirs(os.path.join(tex, "slot"), exist_ok=True)
    slot_icon().save(os.path.join(tex, "slot", "injector_case.png"))
    os.makedirs(os.path.join(tex, "mob_effect"), exist_ok=True)
    for name, col, shape in [("painkiller", 0xE0E0E0, "shield"), ("stimulant", 0x40B8F0, "bolt"), ("berserk", 0xF05020, "flame"),
                             ("focus", 0xC040E0, "eye"), ("endurance", 0xE0A040, "drop"), ("immunized", 0xE8E070, "shield"),
                             ("mana_surge", 0x6A5CF0, "drop"), ("heart_tonic", 0xE74C3C, "cross"), ("barrier", 0xF4D03F, "shield"),
                             ("xp_boost", 0x7ED957, "circle"),
                             # 0.9.2(D 12-13): More Potion Effects 대신 자체 효과
                             ("bleed_guard", 0xC2185B, "cross"), ("light_load", 0xF5B041, "bolt"), ("heavy_armor", 0x5D6D7E, "shield"),
                             ("brute_force", 0xA04000, "flame"), ("marksman", 0xA569BD, "eye"), ("evasion", 0x5CF0A0, "drop"),
                             ("stealth", 0x34495E, "eye"), ("climbing", 0x229954, "bolt")]:
        effect_icon(col, shape).save(os.path.join(tex, "mob_effect", name + ".png"))
    # 0.9.2(D 12-13): 버프 아이콘은 주사기 아이콘을 줄인 것으로 덮어씀(위 도형 아이콘은 예전 방식)
    import effect_from_injector
    effect_from_injector.make_all(TYPES)
    # 0.9.2(D 12-13): 주사기 조제대 블록
    import bench_icon
    bench_icon.make_all(os.path.join(tex, "block"))
    bench_assets()
    # 0.9.3(D 12-23): 주사기·조제대 3D 모델은 Blockbench 모델(tools/model_src)로 덮어씀, 안 쓰는 옛 그림은 지움
    subprocess.run([sys.executable, os.path.join("tools", "import_models.py")], check=True, cwd=os.path.join(ROOT, ".."))
    for old in ["item/syringe_parts"] + [f"block/injector_bench_{k}" for k in ("front", "rack", "side", "top")]:
        f = os.path.join(tex, old + ".png")
        if os.path.exists(f): os.remove(f)
    # 소리
    make_sound(os.path.join(A, "sounds", "inject.ogg"))
    import import_sounds
    import_sounds.make_all(os.path.join(A, "sounds"))
    w(os.path.join(A, "sounds.json"), {n: {"subtitle": f"subtitles.syrette.{n}", "sounds": [f"syrette:{n}"]} for n in ("inject", "cap", "stab", "case_take")})

    # ---------------- 데이터
    ids = [f"syrette:{t[0]}_injector" for t in TYPES]
    w(os.path.join(D, "syrette", "tags", "item", "injectors.json"), {"values": ids + ["syrette:potion_injector"]})
    for tier in (2, 3, 4, 5):
        w(os.path.join(D, "syrette", "tags", "item", f"tier_{tier}.json"),
          {"values": [f"syrette:{t[0]}_injector" for t in TYPES if t[1] == tier]})
    w(os.path.join(D, "syrette", "tags", "item", "cases.json"), {"values": ["syrette:injector_case", "syrette:large_injector_case"]})
    w(os.path.join(D, "curios", "tags", "item", "injector_case.json"), {"values": ["#syrette:cases"]})
    w(os.path.join(D, "syrette", "curios", "slots", "injector_case.json"),
      {"size": 1, "order": 185, "icon": "syrette:slot/injector_case", "validators": ["curios:tag"]})
    w(os.path.join(D, "syrette", "curios", "entities", "injector_case.json"), {"entities": ["player"], "slots": ["injector_case"]})
    # 해금 표(약리학 1~3) — 기본은 설정 접두사가 비어 있어 아무것도 안 막음
    w(os.path.join(D, "syrette", "syrette_unlock", "pharma.json"), {
        "1": ["syrette:painkiller_injector", "syrette:stimulant_injector", "syrette:cleanse_injector", "syrette:mana_injector",
              # 0.9.1 포션 통합 3티어
              "syrette:heart_tonic_injector", "syrette:shield_injector", "syrette:evasion_injector", "syrette:calming_injector",
              "syrette:stealth_injector", "syrette:brute_force_injector", "syrette:marksman_injector",
              "syrette:strong_mining_injector", "syrette:xp_boost_injector", "syrette:conduit_injector", "syrette:luck_injector"],
        "2": ["syrette:combat_injector", "syrette:strong_stimulant_injector", "syrette:heavy_armor_injector",
              "syrette:resistance_injector", "syrette:strong_xp_boost_injector"],
        "3": ["syrette:berserk_injector", "syrette:focus_injector", "syrette:large_injector_case"],
    })
    recipes()


def bench_assets():
    B = "syrette:block/injector_bench_"
    def face(t, uv=(0, 0, 16, 16)):
        return {"texture": t, "uv": list(uv)}
    def box(f, t, faces):
        return {"from": f, "to": t, "faces": faces}
    side, front, top, rack = "#side", "#front", "#top", "#rack"
    els = [
        # 수납장(높이 13)
        box([0, 0, 0], [16, 13, 16], {"north": face(front, (0, 3, 16, 16)), "south": face(side, (0, 3, 16, 16)),
                                      "east": face(side, (0, 3, 16, 16)), "west": face(side, (0, 3, 16, 16)),
                                      "up": face(top), "down": face(side)}),
        # 주사기 꽂이(뒤쪽)
        box([3, 13, 10], [13, 15, 13], {d: face(rack, (0, 8, 10, 10)) for d in ("north", "south", "east", "west")} | {"up": face(rack, (0, 8, 10, 11))}),
    ]
    # 꽂힌 주사기 4개(빨강·파랑·노랑·하양)
    for i in range(4):
        x = 4 + i * 2.5
        uv = (i * 4, 0, i * 4 + 1, 4)
        els.append(box([x, 15, 11], [x + 1, 18, 12], {d: face(rack, uv) for d in ("north", "south", "east", "west", "up")}))
    # 앞쪽 약병
    els.append(box([10, 13, 3], [12, 15, 5], {d: face(rack, (0, 4, 2, 6)) for d in ("north", "south", "east", "west", "up")}))
    w(os.path.join(A, "models", "block", "injector_bench.json"), {
        "parent": "minecraft:block/block", "ambientocclusion": False,
        "textures": {"particle": B + "side", "side": B + "side", "front": B + "front", "top": B + "top", "rack": B + "rack"},
        "elements": els})
    w(os.path.join(A, "models", "item", "injector_bench.json"), {"parent": "syrette:block/injector_bench"})
    w(os.path.join(A, "blockstates", "injector_bench.json"), {"variants": {
        f"facing={d}": ({"model": "syrette:block/injector_bench", "y": y} if y else {"model": "syrette:block/injector_bench"})
        for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    w(os.path.join(D, "syrette", "loot_table", "blocks", "injector_bench.json"), {
        "type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "syrette:injector_bench"}],
                                              "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    w(os.path.join(D, "minecraft", "tags", "block", "mineable", "pickaxe.json"), {"values": ["syrette:injector_bench"]})


def rcp(name, data, mod=None):
    if mod:
        data["neoforge:conditions"] = [{"type": "neoforge:mod_loaded", "modid": mod}]
    w(os.path.join(D, "syrette", "recipe", name + ".json"), data)


def injecting(out, base, reagents, count=1):
    assert len(reagents) <= 3, out
    return {"type": "syrette:injecting", "base": {"item": base},
            "reagents": [{"item": i} if not i.startswith("#") else {"tag": i[1:]} for i in reagents],
            "result": {"id": out, "count": count}}


def shapeless(out, items, count=1):
    return {"type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [{"item": i} if not i.startswith("#") else {"tag": i[1:]} for i in items],
            "result": {"id": out, "count": count}}


def recipes():
    # 제작법(D 12-25 확정, 문서 01.K). 바닐라 재료만: 2티어 = 오버월드 · 3티어 = 지옥 재료 1개 이상 · 4·5티어 = 더 귀한 재료
    S = "syrette:empty_syringe"
    rcp("empty_syringe", {"type": "minecraft:crafting_shaped", "category": "misc",
                          "pattern": ["  N", " G ", "I  "],
                          "key": {"N": {"item": "minecraft:iron_nugget"}, "G": {"item": "minecraft:glass_pane"}, "I": {"item": "minecraft:iron_ingot"}},
                          "result": {"id": S, "count": 4}})
    table = {
        "first_aid": ["minecraft:glistering_melon_slice", "minecraft:paper"],
        "antidote": ["minecraft:milk_bucket"],
        "vaccine": ["minecraft:rotten_flesh", "minecraft:glistering_melon_slice"],
        "endurance": ["minecraft:sugar", "minecraft:bread"],
        "painkiller": ["minecraft:poppy", "minecraft:glowstone_dust"],
        "stimulant": ["minecraft:sugar", "minecraft:redstone", "minecraft:nether_wart"],
        "cleanse": ["minecraft:milk_bucket", "minecraft:glowstone_dust"],
        "mana": ["minecraft:lapis_lazuli", "minecraft:amethyst_shard", "minecraft:glowstone_dust"],
        "combat": ["minecraft:golden_apple", "minecraft:iron_ingot", "minecraft:blaze_powder"],
        "berserk": ["minecraft:blaze_powder", "minecraft:nether_wart", "minecraft:rabbit_foot"],
        "focus": ["minecraft:ender_pearl", "minecraft:glowstone_dust", "minecraft:spider_eye"],
        "regen": ["minecraft:ghast_tear", "minecraft:golden_apple", "minecraft:glistering_melon_slice"],
        # 0.9.1 포션 통합 14종: 임시로 "빈 주사기 + 옛 포션 재료 1개"(의약품-설계 3-2, 5단계에서 티어에 맞게)
        "hemostatic": ["minecraft:honeycomb"], "heart_tonic": ["minecraft:sweet_berries", "minecraft:nether_wart"],
        "shield": ["minecraft:golden_apple", "minecraft:quartz"], "evasion": ["minecraft:feather", "minecraft:rabbit_foot", "minecraft:glowstone_dust"], "brute_force": ["minecraft:flint", "minecraft:blaze_powder"],
        "marksman": ["minecraft:amethyst_shard", "minecraft:glowstone_dust"], "calming": ["minecraft:lily_of_the_valley", "minecraft:nether_wart"], "light_load": ["minecraft:leather"],
        "heavy_armor": ["minecraft:iron_block", "minecraft:obsidian"], "climbing": ["minecraft:vine"], "stealth": ["minecraft:fermented_spider_eye", "minecraft:nether_wart"],
        # 0.9.1(D 12-06) 임시
        "mining": ["minecraft:sugar", "minecraft:iron_nugget"], "resistance": ["minecraft:golden_apple", "minecraft:iron_block"],
        "xp_boost": ["minecraft:lapis_lazuli", "minecraft:book", "minecraft:quartz"],
        "conduit": ["minecraft:prismarine_crystals", "minecraft:nautilus_shell"], "dolphin": ["minecraft:cod", "minecraft:kelp"],
        "luck": ["minecraft:rabbit_foot", "minecraft:emerald"],
    }
    # 0.9.2(D 12-13): 약 주사기는 조제대에서만 — 바탕(빈 주사기 또는 아래 단계 주사기) + 재료 3개까지
    for tid, extra in table.items():
        rcp(tid + "_injector", injecting(f"syrette:{tid}_injector", S, extra), NEEDS.get(tid))
    rcp("strong_stimulant_injector", injecting("syrette:strong_stimulant_injector", "syrette:stimulant_injector",
                                               ["minecraft:blaze_powder", "minecraft:redstone"]))
    rcp("strong_mining_injector", injecting("syrette:strong_mining_injector", "syrette:mining_injector", ["minecraft:gold_ingot"]))
    rcp("strong_xp_boost_injector", injecting("syrette:strong_xp_boost_injector", "syrette:xp_boost_injector", ["minecraft:emerald"]))
    rcp("potion_injector", {"type": "syrette:potion_injecting"})
    # 조제대 자체(보통 작업대, 임시)
    rcp("injector_bench", {"type": "minecraft:crafting_shaped", "category": "misc",
                           "pattern": ["GSG", "ICI", "I I"],
                           "key": {"G": {"item": "minecraft:glass_pane"}, "S": {"item": S}, "I": {"item": "minecraft:iron_ingot"},
                                   "C": {"item": "minecraft:crafting_table"}},
                           "result": {"id": "syrette:injector_bench", "count": 1}})
    rcp("injector_case", {"type": "minecraft:crafting_shaped", "category": "equipment",
                          "pattern": ["LIL", "LSL", "LLL"],
                          "key": {"L": {"item": "minecraft:leather"}, "I": {"item": "minecraft:iron_ingot"}, "S": {"item": S}},
                          "result": {"id": "syrette:injector_case", "count": 1}})
    rcp("large_injector_case", {"type": "minecraft:crafting_shaped", "category": "equipment",
                                "pattern": ["ICI", "GXG", "III"],
                                "key": {"I": {"item": "minecraft:iron_ingot"}, "C": {"item": "syrette:injector_case"},
                                        "G": {"item": "minecraft:gold_ingot"}, "X": {"item": "minecraft:chest"}},
                                "result": {"id": "syrette:large_injector_case", "count": 1}})


if __name__ == "__main__":
    main()
