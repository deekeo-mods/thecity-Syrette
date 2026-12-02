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
    ("painkiller", 3, 0xF0F0F0), ("stimulant", 3, 0x40B8F0), ("cleanse", 3, 0x70F0D8), ("mana", 3, 0x6A5CF0),
    ("combat", 4, 0xB01C2C), ("strong_stimulant", 4, 0x2060F0), ("berserk", 4, 0xF05020), ("focus", 4, 0xC040E0),
    ("regen", 5, 0xF070B0),
]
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



TIER_CAP2 = {2: (176, 182, 190), 3: (60, 130, 210), 4: (215, 160, 40), 5: (170, 70, 210)}


def icon_layers(cap):
    """아이콘(0.3.0, 펜형 자가주사기): 왼쪽 아래 버튼 → 오른쪽 위 바늘 덮개 대각선.
    픽셀 가운데가 펜 모양 안에 드는지로 칠하고, 바깥 테두리 1칸을 어둡게. 돌려줌: (몸통 층, 약 층)"""
    base = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    liq = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    b, l = base.load(), liq.load()
    ax0, ax1 = (1.6, 14.4), (14.4, 1.6)
    L = math.hypot(ax1[0] - ax0[0], ax1[1] - ax0[1])
    ux, uy = (ax1[0] - ax0[0]) / L, (ax1[1] - ax0[1]) / L
    capd = tuple(max(0, c - 70) for c in cap) + (255,)
    capl = tuple(min(255, c + 40) for c in cap) + (255,)
    def shade(d, light, mid, dark):
        return light if d < -0.55 else (dark if d > 0.55 else mid)
    inside = [[False] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            px, py = x + 0.5 - ax0[0], y + 0.5 - ax0[1]
            t = (px * ux + py * uy) / L          # 0 = 버튼 끝, 1 = 바늘 덮개 끝
            d = px * uy - py * ux                # 축에서 떨어진 거리(− = 위왼쪽, 밝은 쪽)
            if t < 0 or t > 1: continue
            if t < 0.09: hw, part = 0.95, "btn"
            elif t < 0.78: hw, part = 1.75, "body"
            else: hw, part = 1.2, "tip"
            if abs(d) > hw: continue
            inside[y][x] = True
            if part == "btn":
                c = shade(d, capl, (*cap, 255), capd)
            elif part == "tip":
                c = shade(d, capl, (*cap, 255), capd)
            else:
                if 0.20 < t < 0.27:  # 손잡이 띠
                    c = shade(d, (104, 110, 120, 255), (78, 84, 94, 255), (60, 64, 72, 255))
                elif 0.33 < t < 0.38 or 0.43 < t < 0.70:  # 종류 띠 / 약 창
                    c = (205, 220, 230, 255)
                    l[x, y] = shade(d, (255, 255, 255, 255), (226, 226, 226, 255), (172, 172, 172, 255))
                    if 0.43 < t < 0.70 and abs(d) > 1.2: l[x, y] = (0, 0, 0, 0); c = (90, 96, 106, 255)  # 창 테두리
                else:
                    c = shade(d, (252, 252, 250, 255), (230, 231, 233, 255), (192, 194, 198, 255))
            b[x, y] = c
    for y in range(16):
        for x in range(16):
            if inside[y][x]: continue
            if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and inside[y + dy][x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                b[x, y] = (40, 44, 52, 255)
    return base, liq


def parts_texture():
    """3D 모델용 부품 그림 16×16: 4×4 칸마다 한 재료"""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    def box(x0, y0, col, edge=None):
        for y in range(y0, y0 + 4):
            for x in range(x0, x0 + 4):
                e = edge and (x in (x0, x0 + 3) or y in (y0, y0 + 3))
                px[x, y] = edge if e else col
    box(0, 0, (214, 238, 248, 90), (240, 250, 255, 150))   # 창 유리(반투명)
    box(4, 0, (232, 232, 232, 255), (255, 255, 255, 255))  # 약·종류 띠(흰색, 게임이 칠함)
    box(8, 0, (238, 238, 236, 255), (214, 215, 218, 255))  # 몸통(흰 플라스틱)
    box(12, 0, (66, 72, 82, 255), (50, 54, 62, 255))       # 손잡이 띠(어두운 고무)
    caps = [(8, 4), (12, 4), (0, 8), (4, 8)]
    for (x0, y0), t in zip(caps, (2, 3, 4, 5)):
        c = TIER_CAP2[t]
        box(x0, y0, (*c, 255), tuple(max(0, v - 60) for v in c) + (255,))
    return img


CAP_UV = {2: (8, 4), 3: (12, 4), 4: (0, 8), 5: (4, 8)}


def cube(frm, to, uv, tint=False):
    u0, v0 = uv
    face = {"uv": [u0 + 0.5, v0 + 0.5, u0 + 3.5, v0 + 3.5], "texture": "#p"}
    if tint:
        face["tintindex"] = 1
    return {"from": frm, "to": to, "faces": {d: dict(face) for d in ("north", "south", "east", "west", "up", "down")}}


def syringe_model(tier, liquid=True):
    """3D 펜형 자가주사기: 세로(바늘 덮개가 +Y, 끝 = 15/16). 누르는 버튼 → 몸통 → 약 창 → 바늘 덮개"""
    cap = CAP_UV[tier]
    el = [
        cube([6.75, 0, 6.75], [9.25, 1.25, 9.25], cap),                 # 누르는 버튼
        cube([6, 1.25, 6], [10, 7, 10], (8, 0)),                        # 몸통 뒤
        cube([5.9, 3, 5.9], [10.1, 4, 10.1], (12, 0)),                  # 손잡이 띠
    ]
    if liquid:
        el.append(cube([5.95, 5.5, 5.95], [10.05, 6.25, 10.05], (4, 0), tint=True))  # 종류 띠(약 색)
        el.append(cube([6.4, 7.2, 6.4], [9.6, 10.8, 9.6], (4, 0), tint=True))       # 창 안 약
    el += [
        cube([6, 7, 6], [10, 11, 10], (0, 0)),                          # 약 창(유리)
        cube([6, 11, 6], [10, 12.5, 10], (8, 0)),                       # 몸통 앞
        cube([6.5, 12.5, 6.5], [9.5, 15, 9.5], cap),                    # 바늘 덮개
    ]
    disp = {
        "firstperson_righthand": {"rotation": [-15, 0, 20], "translation": [0, 1.5, -1], "scale": [0.45, 0.45, 0.45]},
        "firstperson_lefthand": {"rotation": [-15, 0, -20], "translation": [0, 1.5, -1], "scale": [0.45, 0.45, 0.45]},
        "thirdperson_righthand": {"rotation": [70, 0, 0], "translation": [0, 1, 1], "scale": [0.45, 0.45, 0.45]},
        "thirdperson_lefthand": {"rotation": [70, 0, 0], "translation": [0, 1, 1], "scale": [0.45, 0.45, 0.45]},
        "ground": {"rotation": [0, 0, 90], "translation": [0, 2, 0], "scale": [0.4, 0.4, 0.4]},
        "head": {"rotation": [0, 0, 0], "translation": [0, 8, 0], "scale": [0.6, 0.6, 0.6]},
    }
    return {"render_type": "minecraft:translucent", "textures": {"p": "syrette:item/syringe_parts", "particle": "syrette:item/syringe_parts"},
            "elements": el, "display": disp}


def combined(name, model3d, icon):
    """손에 들면 3D, 인벤토리·액자에서는 아이콘 (NeoForge separate_transforms)"""
    w(os.path.join(A, "models", "item", name + ".json"), {
        "loader": "neoforge:separate_transforms",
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


def slot_icon():
    img = syringe((0, 0, 0), (0, 0, 0)).convert("LA")
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    src, dst = img.load(), out.load()
    for y in range(16):
        for x in range(16):
            if src[x, y][1] > 0:
                dst[x, y] = (139, 139, 139, 110)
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
    for t in (2, 3, 4, 5):
        w(os.path.join(A, "models", "item", f"syringe_3d_t{t}.json"), syringe_model(t))
        base, liq = icon_layers(TIER_CAP2[t])
        base.save(os.path.join(tex, "item", f"syringe_icon_t{t}.png"))
    liq.save(os.path.join(tex, "item", "syringe_icon_liquid.png"))
    w(os.path.join(A, "models", "item", "syringe_3d_empty.json"), syringe_model(2, liquid=False))
    def icon(name, layers):
        w(os.path.join(A, "models", "item", "icon", name + ".json"),
          {"parent": "minecraft:item/generated", "textures": {f"layer{i}": t for i, t in enumerate(layers)}})
    icon("empty_syringe", ["syrette:item/syringe_icon_t2"])
    combined("empty_syringe", "syrette:item/syringe_3d_empty", "syrette:item/icon/empty_syringe")
    for tid, tier, col in TYPES:
        icon(tid + "_injector", [f"syrette:item/syringe_icon_t{tier}", "syrette:item/syringe_icon_liquid"])
        combined(tid + "_injector", f"syrette:item/syringe_3d_t{tier}", f"syrette:item/icon/{tid}_injector")
    icon("potion_injector", ["syrette:item/syringe_icon_t3", "syrette:item/syringe_icon_liquid"])
    combined("potion_injector", "syrette:item/syringe_3d_t3", "syrette:item/icon/potion_injector")
    case_img(False).save(os.path.join(tex, "item", "injector_case.png"))
    case_img(True).save(os.path.join(tex, "item", "large_injector_case.png"))
    item_model("injector_case", ["syrette:item/injector_case"])
    item_model("large_injector_case", ["syrette:item/large_injector_case"])
    os.makedirs(os.path.join(tex, "slot"), exist_ok=True)
    slot_icon().save(os.path.join(tex, "slot", "injector_case.png"))
    os.makedirs(os.path.join(tex, "mob_effect"), exist_ok=True)
    for name, col, shape in [("painkiller", 0xE0E0E0, "shield"), ("stimulant", 0x40B8F0, "bolt"), ("berserk", 0xF05020, "flame"),
                             ("focus", 0xC040E0, "eye"), ("endurance", 0xE0A040, "drop"), ("immunized", 0xE8E070, "shield"),
                             ("mana_surge", 0x6A5CF0, "drop")]:
        effect_icon(col, shape).save(os.path.join(tex, "mob_effect", name + ".png"))
    # 소리
    make_sound(os.path.join(A, "sounds", "inject.ogg"))
    w(os.path.join(A, "sounds.json"), {"inject": {"subtitle": "subtitles.syrette.inject", "sounds": ["syrette:inject"]}})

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
        "1": ["syrette:painkiller_injector", "syrette:stimulant_injector", "syrette:cleanse_injector", "syrette:mana_injector"],
        "2": ["syrette:combat_injector", "syrette:strong_stimulant_injector"],
        "3": ["syrette:berserk_injector", "syrette:focus_injector", "syrette:large_injector_case"],
    })
    recipes()


def rcp(name, data, mod=None):
    if mod:
        data["neoforge:conditions"] = [{"type": "neoforge:mod_loaded", "modid": mod}]
    w(os.path.join(D, "syrette", "recipe", name + ".json"), data)


def shapeless(out, items, count=1):
    return {"type": "minecraft:crafting_shapeless", "category": "misc",
            "ingredients": [{"item": i} if not i.startswith("#") else {"tag": i[1:]} for i in items],
            "result": {"id": out, "count": count}}


def recipes():
    # 임시 제작법(5단계 밸런스에서 바꿈). 바닐라 재료만 씀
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
        "stimulant": ["minecraft:sugar", "minecraft:redstone"],
        "cleanse": ["minecraft:milk_bucket", "minecraft:glowstone_dust"],
        "mana": ["minecraft:lapis_lazuli", "minecraft:amethyst_shard"],
        "combat": ["minecraft:golden_apple", "minecraft:iron_ingot"],
        "berserk": ["minecraft:blaze_powder", "minecraft:nether_wart", "minecraft:rabbit_foot"],
        "focus": ["minecraft:ender_pearl", "minecraft:glowstone_dust", "minecraft:spider_eye"],
        "regen": ["minecraft:ghast_tear", "minecraft:golden_apple", "minecraft:glistering_melon_slice"],
    }
    for tid, extra in table.items():
        rcp(tid + "_injector", shapeless(f"syrette:{tid}_injector", [S] + extra), "irons_spellbooks" if tid == "mana" else None)
    rcp("strong_stimulant_injector", shapeless("syrette:strong_stimulant_injector",
                                               ["syrette:stimulant_injector", "minecraft:blaze_powder", "minecraft:redstone"]))
    rcp("potion_injector", {"type": "syrette:potion_injector", "category": "misc"})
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
