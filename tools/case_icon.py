"""0.9.7(D 12-28): 주사기 케이스 아이콘 — 새 3D 케이스 모양(납작한 8각, 뚜껑이 뒤로 열림, 주사기가 방사형으로 누움).
주사기와 같은 그림체(굵은 테두리 + 단순 명암). 케이스 모델과 같은 자리·비율을 간단한 3D → 2D로 옮겨 SVG로 그림 → 128×128.
6칸 = 짙은 회색(4시 반·7시 반 막힘), 8칸 = 남색 + 주황 띠. 칸 방향 = CaseRing."""
import math
import os
import anime_icon as A

INK = A.INK
DEG = [0, 90, 180, 270, 45, 315, 135, 225]          # CaseRing과 같은 순서
COLORS = ["#ff3b3b", "#2fb0ff", "#35d060", "#ffc21a", "#b45cff", "#ff8a1f", "#ff5fb0", "#25d3c4"]
ELEV = math.radians(52)                              # 위에서 내려다보는 각도
K, CX, CY = 24, 256, 345                           # 1칸 = K, 케이스 가운데가 놓일 자리


def P(x, y, z):
    """케이스 칸(x 오른쪽, y 위, z 앞) → 그림 좌표"""
    return CX + x * K, CY + (z * math.sin(ELEV) - y * math.cos(ELEV)) * K


def path(pts, fill, w=9, extra=""):
    d = " ".join(("M" if i == 0 else "L") + f"{x:.1f} {y:.1f}" for i, (x, y) in enumerate(pts)) + " Z"
    st = f'stroke="{INK}" stroke-width="{w}" stroke-linejoin="round"' if w else ""
    return f'<path d="{d}" fill="{fill}" {st} {extra}/>'


def octa(r):
    """앞면이 평평한 8각(모델과 같은 방향). r = 가운데에서 면까지"""
    c = r / math.cos(math.pi / 8)
    return [(c * math.sin(math.radians(22.5 + 45 * i)), c * math.cos(math.radians(22.5 + 45 * i))) for i in range(8)]


def pen(deg, col):
    """누운 주사기: 바늘 쪽이 가운데, 종류 색 버튼이 바깥"""
    a = math.radians(deg)
    ux, uz, vx, vz = math.sin(a), -math.cos(a), math.cos(a), math.sin(a)
    q = lambda r0, r1, w: [P(ux * r + vx * s, 2.2, uz * r + vz * s) for r, s in ((r0, -w), (r1, -w), (r1, w), (r0, w))]
    return (path(q(1.7, 6.6, .74), "#4b5361", 7) + path(q(1.7, 3.5, .74), col, 0) + path(q(5.7, 6.6, .74), col, 0)
            + path(q(4.0, 5.2, .36), col, 0) + path(q(1.9, 3.4, .16), "#ffffff", 0, 'opacity="0.55"'))


def case_svg(big):
    rim, wall, dark, stripe = ("#4f6fa8", "#2f4a7a", "#1f3358", "#ff8c1a") if big else ("#7d8698", "#565e6d", "#3a404c", None)
    H, o, i = 3.0, octa(8), octa(6.9)
    # 몸통 옆면(앞쪽 면만)
    side = ""
    for k in range(8):
        (x0, z0), (x1, z1) = o[k], o[(k + 1) % 8]
        if z0 + z1 <= 0.1: continue
        front = abs(x0 + x1) < 0.1
        side += path([P(x0, H, z0), P(x1, H, z1), P(x1, 0, z1), P(x0, 0, z0)], wall if front else dark)
        if stripe: side += path([P(x0, 1.75, z0), P(x1, 1.75, z1), P(x1, .95, z1), P(x0, .95, z0)], stripe, 0)
    outline = [P(x, H, z) for x, z in o]
    body = side + path(outline, rim) + path([P(x, H, z) for x, z in i], "#dfe3ea", 7)
    n = 8 if big else 6
    pens = "".join(pen(DEG[s], COLORS[s]) for s in sorted(range(n), key=lambda s: -math.cos(math.radians(DEG[s]))))
    hub = path([P(x, 2.2, z) for x, z in octa(1.45)], "#f7f9fc", 6)
    latch = path([P(-1.5, H + .2, 8.1), P(1.5, H + .2, 8.1), P(1.5, 1.0, 8.3), P(-1.5, 1.0, 8.3)], rim, 6)
    # 뚜껑: 뒤쪽 경첩에서 열려 서 있음
    t = math.radians(69)
    def L(x, z, h): d = z + 8; return P(x, H + d * math.sin(t) + h * math.cos(t), -8.2 + d * math.cos(t) - h * math.sin(t))
    lid = path([L(x, z, 1.5) for x, z in o], dark) + path([L(x, z, 0) for x, z in o], rim) + path([L(x, z, 0) for x, z in i], "#b9bfca", 7)
    lid += path([L(-4.4, 4.6, 0), L(-2.6, 4.6, 0), L(1.6, -4.6, 0), L(-.2, -4.6, 0)], "#ffffff", 0, 'opacity="0.35"')
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">{lid}{body}{pens}{hub}{latch}</svg>')


def make_all(tex_item_dir):
    A.render(case_svg(False), os.path.join(tex_item_dir, "injector_case.png"))
    A.render(case_svg(True), os.path.join(tex_item_dir, "large_injector_case.png"))


if __name__ == "__main__":
    import sys
    make_all(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "..", "res", "assets", "syrette", "textures", "item"))
