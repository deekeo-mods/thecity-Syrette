"""0.9.0: 모드 목록 로고(128×128) — 애니풍 주사기 아이콘(anime_icon.py, 직접 그린 SVG) 2개를 겹쳐 둥근 사각형 배경 위에."""
import os, sys, tempfile
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import anime_icon as A

def colored(tier, tint, size):
    d = tempfile.mkdtemp()
    A.render(A.base_svg(tier), os.path.join(d, "b.png"), size)
    A.render(A.liquid_svg(), os.path.join(d, "l.png"), size)
    A.render(A.shine_svg(), os.path.join(d, "s.png"), size)
    b = Image.open(os.path.join(d, "b.png")).convert("RGBA")
    l = Image.open(os.path.join(d, "l.png")).convert("RGBA")
    px = l.load()
    for y in range(l.height):
        for x in range(l.width):
            r, g, bb, a = px[x, y]
            px[x, y] = (r * tint[0] // 255, g * tint[1] // 255, bb * tint[2] // 255, a)
    b.alpha_composite(l)
    b.alpha_composite(Image.open(os.path.join(d, "s.png")).convert("RGBA"))
    return b

S = 128
logo = Image.new("RGBA", (S, S), (0, 0, 0, 0))
bg = ImageDraw.Draw(logo)
bg.rounded_rectangle((2, 2, S - 3, S - 3), radius=22, fill=(28, 34, 44, 255), outline=(90, 200, 170, 255), width=4)
a = colored(4, (255, 140, 60), 78).rotate(25, resample=Image.BICUBIC, expand=True)
b = colored(3, (80, 200, 255), 78).rotate(-25, resample=Image.BICUBIC, expand=True)
logo.alpha_composite(b, (S // 2 - b.width // 2 - 13, S // 2 - b.height // 2 + 2))
logo.alpha_composite(a, (S // 2 - a.width // 2 + 13, S // 2 - a.height // 2 - 2))
out = os.path.join(os.path.dirname(__file__), "..", "res", "logo.png")
logo.save(out)
print("logo", out)
