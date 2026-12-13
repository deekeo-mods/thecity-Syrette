"""0.9.2 주사기 조제대 블록 그림(16×16, 자체 제작). 실행: make_assets.py가 부름, 또는 단독으로
python3 tools/bench_icon.py → res/assets/syrette/textures/block/injector_bench_*.png"""
import os
from PIL import Image

WHITE, EDGE, SHADE, SEAM = (232, 236, 239), (120, 130, 140), (205, 211, 216), (170, 178, 186)
RED, STEEL, STEEL_D, MAT, MAT_D = (210, 48, 48), (184, 192, 200), (120, 128, 136), (78, 143, 106), (58, 112, 82)


def panel():
    im = Image.new("RGBA", (16, 16), WHITE + (255,))
    px = im.load()
    for i in range(16):
        px[i, 0] = px[i, 15] = px[0, i] = px[15, i] = EDGE + (255,)
    for i in range(1, 15):
        px[i, 14] = SHADE + (255,)
        px[14, i] = SHADE + (255,)
    return im


def side():
    im = panel()
    px = im.load()
    for x in range(1, 15):
        px[x, 3] = SEAM + (255,)  # 위판 밑 선
    return im


def front():
    im = side()
    px = im.load()
    for y in range(4, 15):
        px[7, y] = px[8, y] = EDGE + (255,)  # 문 두 짝 사이
    for y in range(8, 11):
        px[5, y] = px[10, y] = STEEL_D + (255,)  # 손잡이
    # 빨간 십자(왼쪽 문 위)
    for (x, y) in [(3, 5), (2, 6), (3, 6), (4, 6), (3, 7)]:
        px[x, y] = RED + (255,)
    for (x, y) in [(12, 5), (11, 6), (12, 6), (13, 6), (12, 7)]:
        px[x, y] = RED + (255,)
    return im


def top():
    im = Image.new("RGBA", (16, 16), STEEL + (255,))
    px = im.load()
    for i in range(16):
        px[i, 0] = px[i, 15] = px[0, i] = px[15, i] = STEEL_D + (255,)
    for y in range(2, 14):
        for x in range(2, 14):
            px[x, y] = (MAT if (x + y) % 5 else MAT_D) + (255,)
    return im


def rack():
    """꽂이: 강철 몸통 + 위쪽 0~3줄 = 꽂힌 주사기 색(빨강·파랑·노랑·하양), 4~5줄 = 약병(투명 파랑)"""
    im = Image.new("RGBA", (16, 16), STEEL + (255,))
    px = im.load()
    for x in range(16):
        px[x, 15] = STEEL_D + (255,)
    for x in range(16):
        for y in range(0, 4):
            px[x, y] = [(216, 58, 58), (64, 150, 230), (230, 190, 60), (240, 240, 240)][x // 4] + (255,)
        for y in range(4, 6):
            px[x, y] = (150, 200, 235, 255)
    for x in range(16):
        px[x, 7] = STEEL_D + (255,)
    return im


def make_all(out_dir):
    os.makedirs(out_dir, exist_ok=True)
    for name, f in (("side", side), ("front", front), ("top", top), ("rack", rack)):
        f().save(os.path.join(out_dir, f"injector_bench_{name}.png"))


if __name__ == "__main__":
    make_all(os.path.join(os.path.dirname(__file__), "..", "res", "assets", "syrette", "textures", "block"))
