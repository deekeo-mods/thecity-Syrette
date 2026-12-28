"""0.9.3: 주사 애니메이션 소리를 합성(외부 소리 없음). D 12-23: 저음·긴 잡음 없이 짧고 경쾌하게.
cap 볼펜 뚜껑 뽑는 '뽁/딸깍' · stab '촉' · press 볼펜 버튼 '딸깍' · pull 아주 작은 '톡'
세트 A 볼펜 느낌 / B 더 딱딱한 플라스틱 / C 가볍고 귀여운 뽁. 고른 것 = SET
python3 tools/pen_sounds.py [미리듣기 폴더]"""
import os, subprocess, sys, wave
import numpy as np
SR = 44100
SET = 'A'
def T(ms): return np.arange(int(SR * ms / 1000)) / SR
def band(n, lo, hi, seed):
    """lo~hi Hz만 남긴 잡음"""
    f = np.fft.rfft(np.random.default_rng(seed).normal(size=n)); q = np.fft.rfftfreq(n, 1 / SR)
    f *= 1 / (1 + (lo / np.maximum(q, 1)) ** 8) / (1 + (q / hi) ** 8); x = np.fft.irfft(f, n); return x / np.abs(x).max()
def modes(t, ms): return sum(a * np.sin(2 * np.pi * f * t) * np.exp(-t / (tau / 1000)) for f, tau, a in ms)
def tick(ms, ns=(3000, 11000, 2, .6), seed=1, n=60):
    """플라스틱 딸깍 한 번: 짧은 잡음 + 빨리 죽는 울림"""
    t = T(n); return modes(t, ms) + band(len(t), ns[0], ns[1], seed) * np.exp(-t / (ns[2] / 1000)) * ns[3]
def pop(f0, f1, glide, tau, n=70):
    """뽁: 음이 휙 올라가는 짧은 울림"""
    t = T(n); f = f1 - (f1 - f0) * np.exp(-t / (glide / 1000)); return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / (tau / 1000)) * np.minimum(1, t / .0008)
def mix(*p):
    """(시작 ms, 크기, 소리)"""
    n = max(int(SR * s / 1000) + len(x) for s, _, x in p); o = np.zeros(n)
    for s, g, x in p: i = int(SR * s / 1000); o[i:i + len(x)] += x * g
    return o
def rub(ms, lo, hi, seed): t = T(ms); return band(len(t), lo, hi, seed) * np.sin(np.pi * t / t[-1]) ** 2
SETS = {
 'A': dict(
  cap=lambda: mix((0, .16, rub(26, 3500, 9000, 3)), (24, .8, pop(750, 1750, 5, 11)), (24, .6, tick([(2900, 5, .6), (4700, 3, .4)], seed=4))),
  stab=lambda: mix((0, .9, tick([(2300, 5, .45), (3600, 3, .3)], (2200, 8500, 9, 1), 5)), (14, .25, tick([(3100, 3, .5)], (4000, 10000, 4, .8), 6))),
  press=lambda: mix((0, .6, tick([(3300, 4, .7), (5200, 2.5, .4)], seed=7)), (52, .9, tick([(2500, 6, .8), (4100, 3.5, .5)], seed=8))),
  pull=lambda: mix((0, .5, tick([(1900, 5, .5)], (2500, 8000, 6, .8), 9)))),
 'B': dict(
  cap=lambda: mix((0, .5, tick([(3600, 4, .7), (5600, 2, .5)], seed=11)), (30, 1, tick([(2100, 8, .9), (3400, 5, .6), (5100, 3, .3)], seed=12))),
  stab=lambda: mix((0, 1, tick([(3200, 4, .6), (4800, 2, .4)], (3000, 10000, 5, 1), 13))),
  press=lambda: mix((0, .8, tick([(4100, 3.5, .8), (6200, 2, .4)], seed=14)), (40, 1, tick([(3000, 5, .9), (4700, 3, .5)], seed=15))),
  pull=lambda: mix((0, .5, tick([(2700, 4, .6)], seed=16)))),
 'C': dict(
  cap=lambda: mix((0, 1, pop(600, 1500, 9, 17, 90)), (0, .2, tick([(4200, 3, .5)], seed=21))),
  stab=lambda: mix((0, .8, pop(1500, 2300, 3, 6, 45)), (0, .5, tick([(3400, 3, .3)], (3000, 9000, 6, 1), 22))),
  press=lambda: mix((0, .5, pop(1700, 2100, 2, 5, 40)), (55, .9, pop(1300, 1700, 2, 7, 45)), (55, .3, tick([(4000, 3, .5)], seed=23))),
  pull=lambda: mix((0, .5, pop(1500, 1000, 5, 8, 45)))),
}
# 0.9.7(D 12-28): 케이스 소리(열기 · 주사기 꺼내기 · 닫기). 고른 것 = CASE_SET
CASE_SET = 'A'
CASES = {
 # A 플라스틱 걸쇠: 가볍게 '딸깍' → 톡 → '탁'
 'A': dict(
  case_open=lambda: mix((0, .55, tick([(3000, 3.5, .7), (4800, 2, .4)], seed=31)), (34, .9, tick([(2200, 6, .8), (3700, 3.5, .5)], seed=32)), (95, .25, tick([(1700, 6, .6)], (2000, 7000, 4, .5), 33))),
  case_take=lambda: mix((0, .3, rub(22, 3500, 9000, 34)), (20, .8, tick([(2100, 4.5, .7), (3300, 3, .3)], (2500, 8000, 4, .5), 35))),
  case_close=lambda: mix((0, .9, tick([(1600, 7, .9), (2700, 4, .5)], (1800, 7000, 5, .7), 36)), (30, .6, tick([(3100, 4, .7), (4700, 2.5, .4)], seed=37)))),
 # B 조용한 안경집: 부드러운 '톡' → 스윽 → '톡'
 'B': dict(
  case_open=lambda: mix((0, .8, pop(900, 1300, 5, 9, 50)), (0, .25, tick([(2600, 3, .5)], seed=41)), (30, .16, rub(70, 2000, 6000, 42))),
  case_take=lambda: mix((0, .35, rub(45, 2500, 7000, 43)), (42, .7, pop(1300, 1700, 3, 6, 40))),
  case_close=lambda: mix((0, .14, rub(40, 2000, 6000, 44)), (38, .9, pop(1250, 950, 5, 10, 55)), (38, .25, tick([(2400, 3, .5)], seed=45)))),
 # C 얇은 금속 통: '찰칵' → 틱 → '착' (울림은 짧게)
 'C': dict(
  case_open=lambda: mix((0, .5, tick([(4300, 7, .6), (6900, 5, .4)], (4000, 12000, 2, .6), 51)), (40, .9, tick([(2950, 13, .5), (4870, 10, .45), (7310, 7, .3)], (3500, 12000, 3, .8), 52, 90))),
  case_take=lambda: tick([(3900, 7, .6), (6100, 5, .35)], (4000, 11000, 2, .5), 53),
  case_close=lambda: mix((0, 1, tick([(2350, 11, .6), (3980, 9, .45), (6400, 6, .3)], (2500, 10000, 5, 1), 54, 90)), (26, .5, tick([(4600, 6, .6), (7200, 4, .3)], seed=55)))),
}
# 1.0 준비(D 12-28): '뽁뽁' 말고 둔탁한 툭·탁. 음이 들리는 맑은 울림 대신 낮은 잡음 덩어리 + 서로 안 맞는 낮은 울림. 고른 것 = THUD_SET
THUD_SET = 'A'
def thud(ms, lo, hi, tau, body, seed, n=110):
    """둔탁한 한 번: lo~hi Hz 잡음(tau ms에 죽음)이 주인공, ms 울림은 body 크기로만. 시작을 1ms 눌러 날카로움을 뺌"""
    t = T(n); return (band(len(t), lo, hi, seed) * np.exp(-t / (tau / 1000)) + body * modes(t, ms)) * np.minimum(1, t / .001)
THUDS = {
 # A 단단한 플라스틱: 툭(빼기) · 탁(놓기)
 'A': dict(
  case_take=lambda: thud([(210, 14, 1), (337, 10, .6), (560, 6, .3)], 150, 1100, 14, .5, 61),
  stab=lambda: mix((0, 1, thud([(260, 12, 1), (430, 8, .6), (790, 5, .3)], 200, 1900, 10, .45, 62)), (0, .12, tick([], (1500, 4000, 3, 1), 63)))),
 # B 더 묵직하게: 고무·천에 닿는 느낌
 'B': dict(
  case_take=lambda: thud([(150, 20, 1), (241, 13, .5)], 100, 700, 18, .6, 64),
  stab=lambda: thud([(180, 18, 1), (290, 12, .6)], 120, 1000, 15, .6, 65)),
 # C 더 짧고 마른 탁
 'C': dict(
  case_take=lambda: thud([(330, 8, 1), (520, 6, .6)], 250, 1800, 8, .35, 66),
  stab=lambda: mix((0, 1, thud([(390, 7, 1), (640, 5, .6)], 300, 2600, 7, .35, 67)), (0, .15, tick([], (2000, 5000, 2, 1), 68)))),
}
THUD_VOL = .5   # 낮은 소리는 작게 들려서 전(.25)보다 키움. client/PenPlayer와 같게
def thud_sound(s, k):
    x = THUDS[s][k](); m = int(SR * .01); x[-m:] *= np.linspace(1, 0, m); return x / np.abs(x).max() * .85
def thud_preview(out):
    """A·B·C 차례로, 세트마다 케이스 주사(툭 … 탁) 두 번"""
    o = np.zeros(int(SR * 12.6))
    for i, s in enumerate(THUDS):
        for r in range(2):
            for k, w in (('case_take', .36), ('stab', 1.03)):
                x = thud_sound(s, k); j = int(SR * (.4 + i * 4.2 + r * 1.9 + w)); o[j:j + len(x)] += x * THUD_VOL * 1.7
    save(np.clip(o, -1, 1), out)
# 게임에서 트는 크기(client/PenPlayer와 같게)와 시각(inject 1.0초 + inject_end)
VOL = {'cap': .5, 'stab': .25, 'press': .4, 'pull': .25}
WHEN = {'cap': .26, 'stab': .68, 'press': .77, 'pull': 1.07}
def sound(s, k):
    x = (CASES if k.startswith('case_') else SETS)[s][k](); m = int(SR * .004); x[-m:] *= np.linspace(1, 0, m); return x / np.abs(x).max() * .85
def save(x, out):
    w = out + '.wav'
    with wave.open(w, 'wb') as o: o.setnchannels(1); o.setsampwidth(2); o.setframerate(SR); o.writeframes((x * 32000).astype('<i2').tobytes())
    enc = ['-c:a', 'libvorbis', '-q:a', '6'] if out.endswith('.ogg') else ['-q:a', '2']
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, *enc, out], check=True); os.remove(w)
# D 12-23: 꽂는 소리는 크게 날 이유가 없음 → 뺄 때와 같은 작은 '톡'
PICK = {'cap': 'cap', 'stab': 'pull', 'press': 'press', 'pull': 'pull'}
def make_all(d):
    # 0.9.8(D 12-28): 게임에는 둘만 — 주사 놓는 소리(stab) · 케이스에서 빼는 소리(case_take). 나머지는 후보로만 남김
    save(thud_sound(THUD_SET, 'stab'), os.path.join(d, 'stab.ogg'))
    save(thud_sound(THUD_SET, 'case_take'), os.path.join(d, 'case_take.ogg'))
CASE_VOL = {'case_open': .4, 'case_take': .25, 'case_close': .35}
CASE_WHEN = {'case_open': .19, 'case_take': .36, 'case_close': .52, 'cap': .61, 'stab': 1.03, 'press': 1.12, 'pull': 1.42}
def case_track(s, n):
    """케이스 주사 한 번(inject_case 1.35초 + inject_end)의 소리 n초. 케이스 소리만 세트 s, 나머지는 게임과 같음"""
    o = np.zeros(int(SR * n))
    for k, t in CASE_WHEN.items():
        x = sound(s, k) if k in CASE_VOL else sound(SET, PICK[k]); i = int(SR * t); o[i:i + len(x)] += x * {**VOL, **CASE_VOL}[k] * 1.7
    return np.clip(o, -1, 1)
def preview(d):
    os.makedirs(d, exist_ok=True)
    for s in SETS:
        o = np.zeros(int(SR * 6.2))
        for r in range(3):
            for k in VOL: x = sound(s, k); i = int(SR * (.2 + r * 2 + WHEN[k])); o[i:i + len(x)] += x * VOL[k] * 1.7
        save(np.clip(o, -1, 1), os.path.join(d, f'주사기-소리-{s}.mp3'))
        for k in VOL:
            x = sound(s, k); q = np.abs(np.fft.rfft(x, 8192)) ** 2; f = np.fft.rfftfreq(8192, 1 / SR); e = np.cumsum(x ** 2) / np.sum(x ** 2)
            print(s, k, f'길이 {len(x)/SR*1000:.0f}ms, 소리의 90%가 {np.searchsorted(e,.9)/SR*1000:.0f}ms 안, 400Hz 아래 {q[f<400].sum()/q.sum()*100:.1f}%, 중심 {np.sum(q*f)/q.sum():.0f}Hz')
if __name__ == '__main__':
    # 0.9.13부터 게임 소리는 tools/import_sounds.py(D가 구한 것). 여기는 옛 합성 소리 미리듣기만
    if len(sys.argv) > 1: preview(sys.argv[1]); thud_preview(os.path.join(sys.argv[1], '둔탁한-소리-ABC.mp3'))
