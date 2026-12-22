"""0.9.3: 주사 애니메이션 소리 3개를 합성(외부 소리 없음): cap 뚜껑 '톡' · stab 꽂힘 '툭' · pull 빼기 '슥'"""
import os, subprocess, wave
import numpy as np
SR = 44100
def _noise(n, seed): return np.random.default_rng(seed).uniform(-1, 1, n)
def _lp(x, k):
    y = np.zeros_like(x); a = 0.0
    for i, v in enumerate(x): a += (v - a) * k; y[i] = a
    return y
def cap():
    t = np.arange(int(SR * .13)) / SR
    pop = np.sin(2 * np.pi * (520 + 900 * np.exp(-t * 90)) * t) * np.exp(-t * 55) * .7
    return pop + _lp(_noise(len(t), 1), .5) * np.exp(-t * 60) * .5 + np.sin(2 * np.pi * 2100 * t) * np.exp(-t * 160) * .35
def stab():
    t = np.arange(int(SR * .16)) / SR
    return np.sin(2 * np.pi * (95 + 90 * np.exp(-t * 60)) * t) * np.exp(-t * 32) * .9 + _lp(_noise(len(t), 2), .12) * np.exp(-t * 45) * 1.1
def pull():
    t = np.arange(int(SR * .16)) / SR
    return _lp(_noise(len(t), 3), .3) * np.sin(np.pi * np.clip(t / .16, 0, 1)) ** 1.5 * .8
def make_all(d):
    for f in (cap, stab, pull):
        x = f(); x = x / np.abs(x).max() * .8; w = os.path.join(d, f.__name__ + '.wav')
        with wave.open(w, 'wb') as o:
            o.setnchannels(1); o.setsampwidth(2); o.setframerate(SR); o.writeframes((x * 32000).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', w[:-4] + '.ogg'], check=True); os.remove(w)
if __name__ == '__main__': make_all(os.path.join('res', 'assets', 'syrette', 'sounds'))
