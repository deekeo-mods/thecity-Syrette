package syrette.client;

import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import syrette.JsonLite;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.9.3: Blockbench 베드락 모델(.geo.json) + 애니메이션(.animation.json)의 뼈·면·키를 읽어 자세를 계산(게임 클래스 안 씀 → 밖에서도 시험 가능).
 * 좌표는 Blockbench 화면 기준(x 오른쪽, y 위, z 보는 사람 쪽, 1칸 = 1/16블록).
 * 파일 값은 위치 x, 회전 x·y의 부호가 반대라 읽을 때 뒤집음. 뼈 = 부모 × 이동(기준점 + 위치) × Rz·Ry·Rx × 크기 × 이동(−기준점).
 */
public final class PenRig {
    /** 면 하나: 점 4개(왼위·왼아래·오른아래·오른위), uv 0~1, 법선 */
    public record Quad(float[][] p, float[][] uv, Vector3f n) {}
    public static final class Bone {
        public String name; public Bone parent; public final Vector3f pivot = new Vector3f(), rot = new Vector3f();
        public final List<Quad> quads = new ArrayList<>();
    }
    record Chan(float[] t, float[][] v) {}
    /** 애니메이션 하나: 길이(초), 뼈 이름 → (rotation·position·scale) */
    public static final class Anim { public float length; final Map<String, Map<String, Chan>> bones = new HashMap<>(); }

    public final Map<String, Bone> bones = new LinkedHashMap<>();
    public final Map<String, Anim> anims = new HashMap<>();

    // ------------------------------------------------------------ 읽기

    /** 모델만 읽고 동작은 다른 PenRig 것을 같이 씀(케이스 = 주사기와 같은 inject_case) */
    public PenRig(String geoJson, PenRig animsOf) {
        geo(geoJson);
        anims.putAll(animsOf.anims);
    }

    public PenRig(String geoJson, String animJson) {
        geo(geoJson);
        anims(animJson);
    }

    private void geo(String geoJson) {
        Object g0 = JsonLite.arr(JsonLite.parse(geoJson), "minecraft:geometry").get(0);
        Map<String, Object> desc = JsonLite.obj(g0, "description");
        float tw = num(desc.get("texture_width"), 64), th = num(desc.get("texture_height"), 64);
        for (Object o : JsonLite.arr(g0, "bones")) {
            Map<?, ?> m = (Map<?, ?>) o;
            Bone b = new Bone();
            b.name = String.valueOf(m.get("name"));
            b.parent = m.get("parent") == null ? null : bones.get(String.valueOf(m.get("parent")));
            float[] pv = vec(m.get("pivot"), 0), r = vec(m.get("rotation"), 0);
            b.pivot.set(-pv[0], pv[1], pv[2]);
            b.rot.set(-r[0], -r[1], r[2]);
            List<Object> cubes = JsonLite.arr(m, "cubes");
            if (cubes != null) for (Object c : cubes) cube(b, (Map<?, ?>) c, tw, th);
            bones.put(b.name, b);
        }
    }

    private void anims(String animJson) {
        for (Map.Entry<String, Object> e : JsonLite.obj(JsonLite.parse(animJson), "animations").entrySet()) {
            Anim a = new Anim();
            a.length = num(((Map<?, ?>) e.getValue()).get("animation_length"), 1);
            Map<String, Object> bs = JsonLite.obj(e.getValue(), "bones");
            if (bs != null) for (Map.Entry<String, Object> be : bs.entrySet()) {
                Map<String, Chan> ch = new HashMap<>();
                for (Map.Entry<?, ?> ce : ((Map<?, ?>) be.getValue()).entrySet()) ch.put(String.valueOf(ce.getKey()), chan(String.valueOf(ce.getKey()), ce.getValue()));
                a.bones.put(be.getKey(), ch);
            }
            anims.put(e.getKey(), a);
        }
    }

    private static float num(Object o, float d) { return o instanceof Number n ? n.floatValue() : d; }

    /** [x,y,z] · 숫자 하나 · {"post":[..]} 꼴 */
    private static float[] vec(Object o, float d) {
        if (o instanceof Map<?, ?> m) return vec(m.containsKey("post") ? m.get("post") : m.get("vector"), d);
        if (o instanceof Number n) return new float[]{n.floatValue(), n.floatValue(), n.floatValue()};
        float[] r = {d, d, d};
        if (o instanceof List<?> l) for (int i = 0; i < 3 && i < l.size(); i++) r[i] = num(l.get(i), d);
        return r;
    }

    private static Chan chan(String kind, Object o) {
        List<float[]> v = new ArrayList<>();
        List<Float> t = new ArrayList<>();
        boolean keyed = o instanceof Map<?, ?> m0 && !m0.containsKey("post") && !m0.containsKey("vector");
        if (keyed) {
            java.util.TreeMap<Float, Object> s = new java.util.TreeMap<>();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) o).entrySet()) s.put(Float.parseFloat(String.valueOf(e.getKey())), e.getValue());
            s.forEach((k, x) -> { t.add(k); v.add(vec(x, 0)); });
        } else { t.add(0f); v.add(vec(o, 0)); }
        float[] tt = new float[t.size()];
        for (int i = 0; i < tt.length; i++) {
            tt[i] = t.get(i);
            float[] x = v.get(i);
            if (kind.equals("rotation")) { x[0] = -x[0]; x[1] = -x[1]; }
            if (kind.equals("position")) x[0] = -x[0];
        }
        return new Chan(tt, v.toArray(new float[0][]));
    }

    private static void cube(Bone b, Map<?, ?> c, float tw, float th) {
        float[] o = vec(c.get("origin"), 0), s = vec(c.get("size"), 0), r = vec(c.get("rotation"), 0), pv = vec(c.get("pivot"), 0);
        float x0 = -(o[0] + s[0]), x1 = -o[0], y0 = o[1], y1 = o[1] + s[1], z0 = o[2], z1 = o[2] + s[2];
        Matrix4f m = new Matrix4f().translate(-pv[0], pv[1], pv[2]).mul(euler(-r[0], -r[1], r[2])).translate(pv[0], -pv[1], -pv[2]);
        if (!(c.get("uv") instanceof Map<?, ?> uv)) return;
        for (Map.Entry<?, ?> e : uv.entrySet()) {
            String f = String.valueOf(e.getKey());
            float[] a = vec(((Map<?, ?>) e.getValue()).get("uv"), 0), z = vec(((Map<?, ?>) e.getValue()).get("uv_size"), 0);
            float u0 = a[0], v0 = a[1], u1 = a[0] + z[0], v1 = a[1] + z[1];
            if (f.equals("up") || f.equals("down")) { float q = u0; u0 = u1; u1 = q; q = v0; v0 = v1; v1 = q; }
            float[][] p; Vector3f n;
            switch (f) {
                case "north" -> { p = new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}}; n = new Vector3f(0, 0, -1); }
                case "south" -> { p = new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}}; n = new Vector3f(0, 0, 1); }
                case "west" -> { p = new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}}; n = new Vector3f(-1, 0, 0); }
                case "east" -> { p = new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}}; n = new Vector3f(1, 0, 0); }
                case "up" -> { p = new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}}; n = new Vector3f(0, 1, 0); }
                default -> { p = new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}}; n = new Vector3f(0, -1, 0); }
            }
            for (float[] q : p) { Vector3f w = m.transformPosition(new Vector3f(q[0], q[1], q[2])); q[0] = w.x; q[1] = w.y; q[2] = w.z; }
            m.transformDirection(n);
            u0 /= tw; u1 /= tw; v0 /= th; v1 /= th;
            b.quads.add(new Quad(p, new float[][]{{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}}, n));
        }
    }

    // ------------------------------------------------------------ 자세

    private static Matrix4f euler(float x, float y, float z) {
        return new Matrix4f().rotateZ((float) Math.toRadians(z)).rotateY((float) Math.toRadians(y)).rotateX((float) Math.toRadians(x));
    }

    private static float[] at(Anim a, String bone, String kind, float t, float d) {
        Map<String, Chan> m = a == null ? null : a.bones.get(bone);
        Chan c = m == null ? null : m.get(kind);
        if (c == null || c.t.length == 0) return new float[]{d, d, d};
        int n = c.t.length;
        if (t <= c.t[0]) return c.v[0];
        if (t >= c.t[n - 1]) return c.v[n - 1];
        int i = 0;
        while (c.t[i + 1] < t) i++;
        float u = (t - c.t[i]) / (c.t[i + 1] - c.t[i]);
        float[] r = new float[3];
        for (int k = 0; k < 3; k++) r[k] = c.v[i][k] + (c.v[i + 1][k] - c.v[i][k]) * u;
        return r;
    }

    /** 애니메이션 a의 t초일 때 모든 뼈의 행렬(모델 칸 → 모델 칸). 크기 0인 뼈와 그 자식은 빠짐 */
    public Map<String, Matrix4f> pose(Anim a, float t) { return pose(a, t, null, 0f); }

    /** 위와 같고, turn 뼈만 위에서 봐서 시계 방향으로 deg도 더 돌림(케이스 tray) */
    public Map<String, Matrix4f> pose(Anim a, float t, String turn, float deg) {
        Map<String, Matrix4f> out = new HashMap<>();
        for (Bone b : bones.values()) {
            Matrix4f p = b.parent == null ? new Matrix4f() : out.get(b.parent.name);
            if (p == null) continue;
            float[] r = at(a, b.name, "rotation", t, 0), o = at(a, b.name, "position", t, 0), s = at(a, b.name, "scale", t, 1);
            if (Math.abs(s[0]) < 1e-3f || Math.abs(s[1]) < 1e-3f || Math.abs(s[2]) < 1e-3f) continue;
            if (b.name.equals(turn)) r = new float[]{r[0], r[1] - deg, r[2]};
            out.put(b.name, new Matrix4f(p).translate(b.pivot.x + o[0], b.pivot.y + o[1], b.pivot.z + o[2])
                    .mul(euler(b.rot.x + r[0], b.rot.y + r[1], b.rot.z + r[2])).scale(s[0], s[1], s[2]).translate(-b.pivot.x, -b.pivot.y, -b.pivot.z));
        }
        return out;
    }

    /** 케이스 칸(slot 뼈)에 누운 주사기: 바늘이 케이스 가운데, 약 창이 위. clock = 칸의 시계각(도). 주사기 모델 칸 → 케이스 모델 칸 */
    public static Matrix4f lying(Matrix4f slot, Vector3f pivot, float clock) {
        return new Matrix4f(slot).translate(pivot.x, pivot.y, pivot.z).rotateY((float) Math.toRadians(-clock))
                .rotateX((float) Math.toRadians(-90)).scale(0.47f).translate(0f, -0.925f, 0f);
    }

    /** 화면 튐(camera 뼈 회전, 도) */
    public float[] camera(Anim a, float t) { return at(a, "camera", "rotation", t, 0); }

    /** 모델 칸 → 눈 기준(블록 단위, x 오른쪽 · y 위 · −z 앞). 화면 튐만큼 반대로 돌려 물건은 제자리에 있게 */
    public Matrix4f view(float[] cam) {
        Vector3f e = bones.get("idle_view").pivot;
        return new Matrix4f().scale(1 / 16f).mul(euler(cam[0], cam[1], cam[2]).invert()).translate(-e.x, -e.y, -e.z);
    }

    public static Matrix3f normal(Matrix4f m) { return new Matrix3f(m).invert().transpose(); }
}
