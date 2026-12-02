"""Blockbench용 플레이어 틀(.bbmodel, Bedrock 형식) + 시작용 주사 애니메이션(.animation.json)을 만듦.
- 뼈 이름은 Player Animator가 읽는 이름: head, torso, rightArm, leftArm, rightLeg, leftLeg
- rightArm 안에 'pen' 그룹(실제 펜 모양, 0.6.4: 게임에서 손에 쥐는 자리 = 모델 Display "3인칭 오른손" 그대로.
  애니메이션 파일에는 안 들어감 — 팔을 움직이면 같이 따라옴)
- 애니메이션 이름에 'inject'가 들어가야 Syrette가 찾음
실행: python3 tools/make_player_template.py <출력 폴더>
"""
import base64, io, json, os, sys, uuid
from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else "."
U = lambda: str(uuid.uuid4())

# (뼈 이름, 피벗, 큐브 from, 크기, 박스 UV 시작)
# Blockbench 화면 좌표(앞 = 북쪽 −Z, 캐릭터의 오른쪽 = +X). Bedrock 파일 좌표와 X가 반대라 여기서는 오른팔이 +X
BONES = [
    ("head", [0, 24, 0], [-4, 24, -4], [8, 8, 8], [0, 0]),
    ("torso", [0, 24, 0], [-4, 12, -2], [8, 12, 4], [16, 16]),
    ("rightArm", [5, 22, 0], [4, 12, -2], [4, 12, 4], [40, 16]),
    ("leftArm", [-5, 22, 0], [-8, 12, -2], [4, 12, 4], [32, 48]),
    ("rightLeg", [1.9, 12, 0], [-0.1, 0, -2], [4, 12, 4], [0, 16]),
    ("leftLeg", [-1.9, 12, 0], [-3.9, 0, -2], [4, 12, 4], [16, 48]),
]

# 시작용 주사 동작(0.6.6, D 요청 B안): 흐름만 TaCZ 장비팩 Med Injector 'use'(1.92초)를 참고 — 숫자는 우리 것.
# 최종 자세는 D가 만든 시험 애니메이션 값(파일 좌표: 오른팔 안쪽 = y 음수, 왼팔 안쪽 = y 양수).
# 0~0.25 두 팔 올림 → 0.29 뚜껑 톡 → 0.38 뒤로 살짝 → 0.5 찌르기(조금 지나침) → 0.6 자리 → 0.875 꾹 누름
# → 1.375까지 버팀 → 1.5 뽑기 → 1.92 내림. 시간(초): [x, y, z] 회전(도)
START_ANIM = {
    "leftArm": {0.0: [0, 0, 0], 0.25: [-63, 32, 18], 1.45: [-63, 32, 18], 1.7: [-25, 10, 5], 1.92: [0, 0, 0]},
    "rightArm": {0.0: [0, 0, 0], 0.2: [-45, -5, -5], 0.29: [-42, -2, -15], 0.38: [-55, -12, -8],
                 0.5: [-66, -26, -14], 0.6: [-64, -24, -14], 0.875: [-66, -25, -14], 1.0: [-64, -24, -14],
                 1.375: [-64, -24, -14], 1.5: [-50, -10, -5], 1.7: [-25, 0, 0], 1.92: [0, 0, 0]},
}
LENGTH = 1.92
# D가 처음 만든 시험 애니메이션(보관용, 이름에 inject가 없어서 게임은 안 씀)
D_TEST = {
    "leftArm": {0.0: [0, 0, 0], 0.85: [-63.3185, 32.4029, 18.2031]},
    "rightArm": {0.0: [0, 0, 0], 0.1: [-37.5, 0, 0], 0.2: [-36.5453, -9.0652, -12.0011], 0.4: [-43.1675, -9.0652, -12.0011],
                 0.75: [-64.0357, -24.2447, -14.2992]},
}
ANIM_NAME = "animation.player.inject"


# 부위마다 색(그림 64×64 안의 8×8 칸). 앞면(north)은 조금 밝게 해서 어느 쪽이 앞인지 보이게
PART_COLOR = {"head": (226, 186, 150), "torso": (40, 150, 180), "rightArm": (60, 170, 200), "leftArm": (240, 170, 60),
              "rightLeg": (60, 70, 150), "leftLeg": (80, 90, 170),
              "바늘": (150, 150, 160), "약": (245, 245, 248), "약띠": (40, 120, 255), "종류띠": (230, 50, 70),
              "손잡이 띠": (120, 126, 136), "버튼": (70, 74, 82)}
SLOT = {}


def make_texture():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    for i, (k, c) in enumerate(PART_COLOR.items()):
        x0, y0 = (i % 4) * 16, (i // 4) * 16
        SLOT[k] = (x0, y0)
        for y in range(8):
            for x in range(8):
                img.putpixel((x0 + x, y0 + y), (*c, 255))                                   # 옆·위·아래
                img.putpixel((x0 + 8 + x, y0 + y), tuple(min(255, v + 45) for v in c) + (255,))  # 앞면
        # 앞면 가운데 표시(얼굴 쪽)
        for y in range(3, 5):
            for x in range(3, 5):
                img.putpixel((x0 + 8 + x, y0 + y), (20, 20, 20, 255))
    b = io.BytesIO(); img.save(b, "PNG")
    return "data:image/png;base64," + base64.b64encode(b.getvalue()).decode()


def cube(name, frm, size, uv, origin, color=0, part=None):
    to = [frm[i] + size[i] for i in range(3)]
    x0, y0 = SLOT[part or name]
    side = [x0, y0, x0 + 8, y0 + 8]; front = [x0 + 8, y0, x0 + 16, y0 + 8]
    faces = {d: {"uv": front if d == "north" else side, "texture": 0} for d in ("north", "east", "south", "west", "up", "down")}
    return {"name": name, "box_uv": False, "rescale": False, "locked": False, "render_order": "default",
            "allow_mirror_modeling": True, "from": frm, "to": to, "autouv": 0, "color": color,
            "origin": origin, "faces": faces, "type": "cube", "uuid": U()}


def pen_in_hand():
    """게임(ItemInHandLayer)에서 오른손에 쥔 펜 자리를 Blockbench 좌표로 계산.
    자바 모델 좌표 J(픽셀, y 아래) → Blockbench B = (−x, 24−y, z)."""
    import numpy as np
    from scipy.spatial.transform import Rotation as Rr
    here = os.path.dirname(__file__)
    m = json.load(open(os.path.join(here, "pen_src", "pen.json"), encoding="utf-8"))
    d = m["display"]["thirdperson_righthand"]
    t = np.array(d.get("translation", [0, 0, 0]), float); sc = float(d.get("scale", [1, 1, 1])[0])
    R = Rr.from_euler("XYZ", d.get("rotation", [0, 0, 0]), degrees=True).as_matrix()   # 마크 Display = Rx·Ry·Rz
    H = Rr.from_euler("X", -90, degrees=True).as_matrix() @ Rr.from_euler("Y", 180, degrees=True).as_matrix()
    P = np.array([-5.0, 2.0, 0.0])                                                        # 오른팔 피벗(자바)
    F = np.diag([-1.0, -1.0, 1.0])
    pivot = F @ (P + H @ (np.array([1.0, 2.0, -10.0]) + t)) + np.array([0, 24.0, 0])
    L = F @ H @ R
    z, y, x = Rr.from_matrix(L).as_euler("ZYX", degrees=True)                               # Blockbench 그룹 = Rz·Ry·Rx
    return [round(float(v), 4) for v in pivot], [round(float(x), 3), round(float(y), 3), round(float(z), 3)], sc, m["elements"]


def main():
    tex_src = make_texture()
    elements, outliner, bone_uuid = [], [], {}
    for name, pivot, frm, size, uv in BONES:
        c = cube(name, frm, size, uv, pivot, color={"head": 1, "torso": 2, "rightArm": 3, "leftArm": 4}.get(name, 5))
        elements.append(c)
        children = [c["uuid"]]
        if name == "rightArm":  # 실제 펜(게임과 같은 자리)
            pen_children = []
            pivot_b, euler, sc, pen_el = pen_in_hand()
            for e in pen_el:
                frm = [pivot_b[i] + sc * (e["from"][i] - 8) for i in range(3)]
                size = [sc * (e["to"][i] - e["from"][i]) for i in range(3)]
                c2 = cube(e["name"], frm, size, [0, 0], pivot_b, color=0, part=e["name"] if e["name"] in SLOT else "약")
                elements.append(c2); pen_children.append(c2["uuid"])
            children.append({"name": "pen", "origin": pivot_b, "rotation": euler, "color": 0, "uuid": U(), "export": True,
                             "mirror_uv": False, "isOpen": False, "locked": False, "visibility": True, "autouv": 0,
                             "children": pen_children})
        bu = U(); bone_uuid[name] = bu
        outliner.append({"name": name, "origin": pivot, "color": 0, "uuid": bu, "export": True, "mirror_uv": False,
                         "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": children})
    def animators_of(anim):
        out = {}
        for bone, keys in anim.items():
            kfs = []
            for t, r in keys.items():
                kfs.append({"channel": "rotation", "data_points": [{"x": str(r[0]), "y": str(r[1]), "z": str(r[2])}],
                            "uuid": U(), "time": t, "color": -1, "interpolation": "linear"})
            out[bone_uuid[bone]] = {"name": bone, "type": "bone", "keyframes": kfs}
        return out
    bb = {
        "meta": {"format_version": "4.10", "model_format": "bedrock", "box_uv": False},
        "name": "syrette_player", "model_identifier": "syrette_player",
        "visible_box": [1, 2, 0], "variable_placeholders": "", "variable_placeholder_buttons": [],
        "timeline_setups": [], "unhandled_root_fields": {},
        "resolution": {"width": 64, "height": 64},
        "elements": elements, "outliner": outliner,
        "textures": [{"path": "", "name": "syrette_player.png", "folder": "", "namespace": "", "id": "0",
                      "width": 64, "height": 64, "uv_width": 64, "uv_height": 64, "particle": False,
                      "render_mode": "default", "render_sides": "auto", "frame_time": 1, "frame_order_type": "loop",
                      "frame_order": "", "frame_interpolate": False, "visible": True, "internal": True,
                      "saved": False, "uuid": U(), "relative_path": "", "source": tex_src}],
        "animations": [{"uuid": U(), "name": ANIM_NAME, "loop": "hold", "override": False, "length": LENGTH,
                        "snapping": 24, "selected": True, "anim_time_update": "", "blend_weight": "",
                        "start_delay": "", "loop_delay": "", "animators": animators_of(START_ANIM)},
                       {"uuid": U(), "name": "animation.player.d_test", "loop": "hold", "override": False, "length": 0.85,
                        "snapping": 20, "selected": False, "anim_time_update": "", "blend_weight": "",
                        "start_delay": "", "loop_delay": "", "animators": animators_of(D_TEST)}],
    }
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, "syrette_player.bbmodel"), "w", encoding="utf-8") as f:
        json.dump(bb, f, indent=1)
    # 게임이 읽는 파일(= Blockbench의 '애니메이션 내보내기' 결과와 같은 모양)
    bones = {b: {"rotation": {str(t): r for t, r in keys.items()}} for b, keys in START_ANIM.items()}
    anim = {"format_version": "1.8.0", "animations": {ANIM_NAME: {"loop": "hold_on_last_frame", "animation_length": LENGTH, "bones": bones}}}
    with open(os.path.join(OUT, "inject.animation.json"), "w", encoding="utf-8") as f:
        json.dump(anim, f, indent=1)
    print("ok")


if __name__ == "__main__":
    main()
