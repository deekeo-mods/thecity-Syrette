"""3D 펜 모델(JSON 큐브)을 빛·그림자로 그려 32×32 아이콘을 만듦(이미지 느낌, 우리 모델에서 만든 것).
돌려줌: (몸통 층, 약 층) — 약 층은 흰색 명암이라 게임이 종류마다 색을 칠함."""
import json, math
import numpy as np
from PIL import Image

SS = 8          # 한 픽셀을 8×8로 나눠 그린 뒤 줄임(부드러운 가장자리)
OUT = 32

def _rot(rx, ry, rz):
    def R(ax, d):
        a = math.radians(d); c, s = math.cos(a), math.sin(a)
        if ax == 'x': return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
        if ax == 'y': return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
        return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])
    return R('x', rx) @ R('y', ry) @ R('z', rz)

def render(model_path, parts_png, view=(20, -35, -22), light=(-0.4, 0.7, 0.6), flip=True):
    """flip: 바늘이 -Y인 모델(0.6.1 D 모델)을 X축 180° 돌려 예전과 같은 방향으로"""
    m = json.load(open(model_path))
    tex = Image.open(parts_png).convert("RGBA")
    Rm = _rot(*view)
    L = np.array(light, float); L /= np.linalg.norm(L)
    N = OUT * SS
    zbuf = np.full((N, N), -1e9)
    base = np.zeros((N, N, 4)); liq = np.zeros((N, N, 4))
    # 모델 크기: y 0~17, x·z 6~10 → 가운데(8, 8.5, 8)
    k = tex.width / 16.0                               # 그림 크기(64면 4) — uv는 16 기준
    if flip:
        for e in m["elements"]:
            f, t = e["from"], e["to"]
            e["from"], e["to"] = [f[0], 16 - t[1], 16 - t[2]], [t[0], 16 - f[1], 16 - f[2]]
    lo = np.min([e["from"] for e in m["elements"]], axis=0); hi = np.max([e["to"] for e in m["elements"]], axis=0)
    center = (lo + hi) / 2; scale = N / ((hi[1] - lo[1]) + 0.2)
    faces = {"north": ((0, 0, -1)), "south": ((0, 0, 1)), "east": ((1, 0, 0)), "west": ((-1, 0, 0)), "up": ((0, 1, 0)), "down": ((0, -1, 0))}
    for e in m["elements"]:
        f, t = np.array(e["from"], float), np.array(e["to"], float)
        fc = list(e["faces"].values())[0]
        u0, v0 = int(fc["uv"][0] * k), int(fc["uv"][1] * k)
        col = np.array(tex.getpixel((u0 + 1, v0 + 1)), float)
        tint = "tintindex" in fc
        glass = col[3] < 200
        for name, nrm in faces.items():
            n = Rm @ np.array(nrm, float)
            if n[2] <= 0: continue                     # 뒤쪽 면
            ax = [i for i in range(3) if nrm[i] != 0][0]
            fixed = t[ax] if nrm[ax] > 0 else f[ax]
            others = [i for i in range(3) if i != ax]
            corners = []
            for a_, b_ in ((0, 0), (1, 0), (1, 1), (0, 1)):
                p = np.zeros(3); p[ax] = fixed
                p[others[0]] = (f, t)[a_][others[0]]; p[others[1]] = (f, t)[b_][others[1]]
                q = Rm @ (p - center)
                corners.append((N / 2 + q[0] * scale, N / 2 - q[1] * scale, q[2]))
            shade = 0.55 + 0.45 * max(0.0, float(n @ L))
            xs = [c[0] for c in corners]; ys = [c[1] for c in corners]
            x0, x1 = max(0, int(min(xs))), min(N - 1, int(max(xs)) + 1)
            y0, y1 = max(0, int(min(ys))), min(N - 1, int(max(ys)) + 1)
            P = np.array([c[:2] for c in corners])
            C = np.array(corners); nn = np.cross(C[1] - C[0], C[2] - C[0])   # 면의 평면 → 점마다 깊이
            if abs(nn[2]) < 1e-9: continue
            for yy in range(y0, y1 + 1):
                for xx in range(x0, x1 + 1):
                    px, py = xx + 0.5, yy + 0.5
                    inside = True
                    for i in range(4):
                        ax_, ay_ = P[i]; bx_, by_ = P[(i + 1) % 4]
                        if (bx_ - ax_) * (py - ay_) - (by_ - ay_) * (px - ax_) < 0: inside = False; break
                    if not inside:
                        inside = True
                        for i in range(4):
                            ax_, ay_ = P[i]; bx_, by_ = P[(i + 1) % 4]
                            if (bx_ - ax_) * (py - ay_) - (by_ - ay_) * (px - ax_) > 0: inside = False; break
                    if not inside: continue
                    Z = C[0][2] - (nn[0] * (px - C[0][0]) + nn[1] * (py - C[0][1])) / nn[2]
                    if Z <= zbuf[yy, xx]: continue
                    if glass:                          # 유리: 뒤 색 위에 살짝 덮음
                        a = 0.35
                        base[yy, xx, :3] = base[yy, xx, :3] * (1 - a) + col[:3] * shade * a
                        base[yy, xx, 3] = max(base[yy, xx, 3], 255)
                        continue
                    zbuf[yy, xx] = Z
                    if tint:
                        g = 255 * shade
                        liq[yy, xx] = (g, g, g, 255)
                        base[yy, xx] = (200, 215, 225, 255)
                    else:
                        liq[yy, xx] = 0
                        base[yy, xx] = (*(col[:3] * shade), 255)
    def down(img):
        im = img.reshape(OUT, SS, OUT, SS, 4)
        a = im[..., 3].mean(axis=(1, 3))
        w = im[..., 3:4] / 255.0
        rgb = (im[..., :3] * w).sum(axis=(1, 3)) / np.maximum(w.sum(axis=(1, 3)), 1e-6)
        out = np.dstack([rgb, a]).clip(0, 255).astype(np.uint8)
        return Image.fromarray(out, "RGBA")
    b, l = down(base), down(liq)
    # 아주 옅은 바깥 그림자(칸 배경에서 잘 보이게)
    sh = Image.new("RGBA", (OUT, OUT), (0, 0, 0, 0)); spx = sh.load(); bpx = b.load()
    for y in range(OUT):
        for x in range(OUT):
            if bpx[x, y][3] < 40 and any(0 <= x + dx < OUT and 0 <= y + dy < OUT and bpx[x + dx, y + dy][3] > 160
                                        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                spx[x, y] = (20, 22, 28, 150)
    sh.alpha_composite(b)
    return sh, l
