"""0.7.0: 1인칭 전용 팔 틀(First Person PAL Expansion의 player_arms_import.bbmodel, MIT)에
오른손 주사기(실제 모양, 게임과 같은 자리 = fp_r_item 뼈 가운데) + 시작용 주사 애니메이션을 넣은 틀을 만듦.
사용: python3 tools/make_fp_rig.py <원본 bbmodel> <출력 bbmodel>"""
import json, sys, uuid, copy, os

src, out = sys.argv[1], sys.argv[2]
b = json.load(open(src, encoding="utf-8"))
pen = json.load(open(os.path.join(os.path.dirname(__file__), "..", "res", "assets", "syrette", "models", "item", "syringe_3d_t3.json"), encoding="utf-8"))
U = lambda: str(uuid.uuid4())
groups = {g["name"]: g for g in b["groups"]}

def find(o, uid):
    for c in o:
        if isinstance(c, dict):
            if c["uuid"] == uid: return c
            r = find(c.get("children", []), uid)
            if r: return r
    return None

item_node = find(b["outliner"], groups["fp_r_item"]["uuid"])
old = set(c for c in item_node["children"] if isinstance(c, str))
b["elements"] = [e for e in b["elements"] if e["uuid"] not in old]
item_node["children"] = [c for c in item_node["children"] if not isinstance(c, str)]
COLOR = {"바늘": 2, "약": 7, "약띠": 1, "종류띠": 0, "창 안 약": 0, "손잡이 띠": 6, "버튼": 6}
cx, cy, cz = groups["fp_r_item"]["origin"]
for e in pen["elements"]:
    f = [cx + e["from"][0] - 8, cy + e["from"][1] - 8, cz + e["from"][2] - 8]
    t = [cx + e["to"][0] - 8, cy + e["to"][1] - 8, cz + e["to"][2] - 8]
    u = U()
    b["elements"].append({"name": "pen_" + e["name"], "box_uv": False, "render_order": "default", "locked": False, "export": True,
                          "scope": 0, "allow_mirror_modeling": True, "from": f, "to": t, "autouv": 0, "color": COLOR.get(e["name"], 7),
                          "origin": [cx, cy, cz], "faces": {d: {"uv": [0, 0, 1, 1]} for d in ("north", "east", "south", "west", "up", "down")},
                          "type": "cube", "uuid": u})
    item_node["children"].append(u)

# 시작용 1인칭 주사 애니메이션(Blockbench 화면 값). 흐름은 3인칭 시작판과 같은 시간: 올림 → 찌르기 → 누름 → 뽑기 → 내림
KEYS = {
    "rightArm": {"rotation": {0: [-90, 0, -180], 0.25: [-80, -15, -175], 0.38: [-78, -10, -178], 0.5: [-72, -28, -168],
                              0.6: [-73, -26, -169], 0.875: [-71, -28, -168], 1.375: [-73, -26, -169], 1.5: [-82, -12, -176], 1.92: [-90, 0, -180]},
                 "position": {0: [-1.5, -6.3, -0.9], 0.25: [-2.5, -4.5, -1.5], 0.5: [-4.5, -4, -3], 0.875: [-4.8, -4.2, -3.3],
                              1.375: [-4.5, -4, -3], 1.5: [-2.5, -4.5, -1.5], 1.92: [-1.5, -6.3, -0.9]}},
    "leftArm": {"rotation": {0: [-90, 0, -180], 0.25: [-60, 35, -200], 1.45: [-60, 35, -200], 1.92: [-90, 0, -180]},
                "position": {0: [1.5, -14, -0.9], 0.25: [2.5, -6, -2], 1.45: [2.5, -6, -2], 1.92: [1.5, -14, -0.9]}},
    "fp_r_item": {"rotation": {0: [0, 0, 0]}, "scale": {0: [0.75, 0.75, 0.75]}},
}
animators = {}
for bone, chans in KEYS.items():
    kfs = []
    for ch, ks in chans.items():
        for t, v in ks.items():
            kfs.append({"channel": ch, "data_points": [{"x": str(v[0]), "y": str(v[1]), "z": str(v[2])}], "uuid": U(),
                        "time": t, "color": -1, "interpolation": "linear", "easing": "easeInOutSine" if t else "linear"})
    animators[groups[bone]["uuid"]] = {"name": bone, "type": "bone", "rotation_global": False, "quaternion_interpolation": False, "keyframes": kfs}
tmpl = copy.deepcopy(b["animations"][0])
tmpl.update({"uuid": U(), "name": "animation.syrette.inject_fp", "loop": "hold", "length": 1.92, "snapping": 24, "selected": True,
             "path": "", "animators": animators})
b["animations"] = [tmpl]
b["name"] = "syrette_fp_arms"
json.dump(b, open(out, "w", encoding="utf-8"), ensure_ascii=False)
print("ok", out)
