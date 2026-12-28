"""0.9.13(D 12-29): D가 만든 효과음(tools/sound_src/*.wav — 제미나이가 짠 Web Audio 합성 코드로 뽑음, 녹음 샘플 없음)을 잘라 게임 소리로. 음색은 안 건드리고 앞뒤 자르기·크기 맞추기만.
python3 tools/import_sounds.py"""
import os, subprocess
import numpy as np
SR = 44100
SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sound_src')
# 게임 소리: (원본, 시작 초, 끝 초) — 앞의 빈 곳을 잘라야 동작과 맞음
CUTS = {
    'case_take': ('case_open.wav', .008, .382),   # 케이스에서 빼기 (0.9.14, D 12-29)
    'cap': ('cap_pop.wav', .086, .290),           # 주사기 뚜껑 뽑기
    'stab': ('liquid_inject.wav', 0, .690),       # 주사 놓기
}
def make_all(d):
    for k, (f, a, b) in CUTS.items():
        raw = subprocess.run(['ffmpeg', '-loglevel', 'error', '-i', os.path.join(SRC, f), '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'], check=True, capture_output=True).stdout
        x = np.frombuffer(raw, 'f4')[int(a * SR):int(b * SR)].copy()
        i, o = int(SR * .002), int(SR * .03)
        if a > 0: x[:i] *= np.linspace(0, 1, i)
        x[-o:] *= np.linspace(1, 0, o)
        x *= .85 / np.abs(x).max()
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', '1', '-i', '-', '-c:a', 'libvorbis', '-q:a', '6', os.path.join(d, k + '.ogg')], input=x.astype('<f4').tobytes(), check=True)
if __name__ == '__main__':
    make_all(os.path.join('res', 'assets', 'syrette', 'sounds'))
