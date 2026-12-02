"""Blockbench용 플레이어 틀(.bbmodel, Bedrock 형식) + 시작용 주사 애니메이션(.animation.json)을 만듦.
- 뼈 이름은 Player Animator가 읽는 이름: head, torso, rightArm, leftArm, rightLeg, leftLeg
- rightArm 안에 'pen_guide'(펜 자리 표시용 큐브, 애니메이션 파일에는 안 들어감)
- 애니메이션 이름에 'inject'가 들어가야 Syrette가 찾음
실행: python3 tools/make_player_template.py <출력 폴더>
"""
import json, os, sys, uuid

OUT = sys.argv[1] if len(sys.argv) > 1 else "."
U = lambda: str(uuid.uuid4())

# (뼈 이름, 피벗, 큐브 from, 크기, 박스 UV 시작)
BONES = [
    ("head", [0, 24, 0], [-4, 24, -4], [8, 8, 8], [0, 0]),
    ("torso", [0, 24, 0], [-4, 12, -2], [8, 12, 4], [16, 16]),
    ("rightArm", [-5, 22, 0], [-8, 12, -2], [4, 12, 4], [40, 16]),
    ("leftArm", [5, 22, 0], [4, 12, -2], [4, 12, 4], [32, 48]),
    ("rightLeg", [-1.9, 12, 0], [-3.9, 0, -2], [4, 12, 4], [0, 16]),
    ("leftLeg", [1.9, 12, 0], [-0.1, 0, -2], [4, 12, 4], [16, 48]),
]

# 시작용 주사 동작(대충 잡은 값 — Blockbench에서 고치는 게 목적). 시간(초): [x, y, z] 회전(도)
START_ANIM = {
    "leftArm": {0.0: [0, 0, 0], 0.25: [-75, -30, 0], 1.0: [-75, -30, 0]},
    "rightArm": {0.0: [0, 0, 0], 0.25: [-60, 20, 0], 0.5: [-75, 35, 0], 0.6: [-85, 40, 0], 1.0: [-85, 40, 0]},
}
LENGTH = 1.0
ANIM_NAME = "animation.player.inject"


def cube(name, frm, size, uv, origin, color=0):
    to = [frm[i] + size[i] for i in range(3)]
    return {"name": name, "box_uv": True, "rescale": False, "locked": False, "render_order": "default",
            "allow_mirror_modeling": True, "from": frm, "to": to, "autouv": 0, "color": color,
            "origin": origin, "uv_offset": uv,
            "faces": {d: {"uv": [0, 0, 0, 0], "texture": None} for d in ("north", "east", "south", "west", "up", "down")},
            "type": "cube", "uuid": U()}


def main():
    elements, outliner, bone_uuid = [], [], {}
    for name, pivot, frm, size, uv in BONES:
        c = cube(name, frm, size, uv, pivot, color={"head": 1, "torso": 2, "rightArm": 3, "leftArm": 4}.get(name, 5))
        elements.append(c)
        children = [c["uuid"]]
        if name == "rightArm":  # 펜 자리 표시(손끝에서 앞으로)
            g = cube("pen_guide", [-6.5, 10, -10], [1, 1, 9], [0, 0], pivot, color=0)
            elements.append(g)
            children.append(g["uuid"])
        bu = U(); bone_uuid[name] = bu
        outliner.append({"name": name, "origin": pivot, "color": 0, "uuid": bu, "export": True, "mirror_uv": False,
                         "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": children})
    animators = {}
    for bone, keys in START_ANIM.items():
        kfs = []
        for t, r in keys.items():
            kfs.append({"channel": "rotation", "data_points": [{"x": str(r[0]), "y": str(r[1]), "z": str(r[2])}],
                        "uuid": U(), "time": t, "color": -1, "interpolation": "linear"})
        animators[bone_uuid[bone]] = {"name": bone, "type": "bone", "keyframes": kfs}
    bb = {
        "meta": {"format_version": "4.10", "model_format": "bedrock", "box_uv": True},
        "name": "syrette_player", "model_identifier": "syrette_player",
        "visible_box": [1, 2, 0], "variable_placeholders": "", "variable_placeholder_buttons": [],
        "timeline_setups": [], "unhandled_root_fields": {},
        "resolution": {"width": 64, "height": 64},
        "elements": elements, "outliner": outliner, "textures": [],
        "animations": [{"uuid": U(), "name": ANIM_NAME, "loop": "hold", "override": False, "length": LENGTH,
                        "snapping": 20, "selected": True, "anim_time_update": "", "blend_weight": "",
                        "start_delay": "", "loop_delay": "", "animators": animators}],
    }
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, "syrette_player.bbmodel"), "w", encoding="utf-8") as f:
        json.dump(bb, f, indent=1)
    # 게임이 읽는 파일(= Blockbench의 '애니메이션 내보내기' 결과와 같은 모양)
    bones = {b: {"rotation": {f"{t:.2f}": r for t, r in keys.items()}} for b, keys in START_ANIM.items()}
    anim = {"format_version": "1.8.0", "animations": {ANIM_NAME: {"loop": "hold_on_last_frame", "animation_length": LENGTH, "bones": bones}}}
    with open(os.path.join(OUT, "inject.animation.json"), "w", encoding="utf-8") as f:
        json.dump(anim, f, indent=1)
    print("ok")


if __name__ == "__main__":
    main()
