package syrette.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import syrette.JsonLite;
import syrette.Log;
import syrette.Syrette;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 1인칭 주사 모션 키프레임: assets/syrette/syrette_anim/inject.json (리소스팩으로 덮어쓸 수 있음, F3+T로 다시 읽음).
 * 시간 t = 0(시작) ~ 1(주사 끝). 키프레임 사이는 부드럽게(스무스스텝) 이어짐.
 *  - "arm": [{"t", "raise"}] — 다른 팔(팔뚝)이 올라온 정도 0~1
 *  - "arm_pose": {"angle", "shift_x", "shift_y"} — 다 올라왔을 때 팔뚝 자세(화면 축 회전 각도, 화면 이동)
 *  - "pen": [{"t", "pos":[x,y,z], "rot":[x,y,z], "scale"}] — 펜 가운데 위치(화면 기준 블록 단위: x 오른쪽 +, y 위 +, z 앞 −),
 *           회전(도, X→Y→Z 순, 회전 0 = 바늘 쪽이 위), 크기. 오른손 기준(왼손잡이는 자동으로 좌우 반전)
 *  - "shake": 누르고 있는 동안 손 떨림 크기
 */
public final class InjectAnim implements ResourceManagerReloadListener {
    public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(Syrette.ID, "syrette_anim/inject.json");

    record ArmKey(float t, float raise) {}
    record PenKey(float t, Vector3f pos, Quaternionf rot, float scale) {}

    static volatile List<ArmKey> arm = List.of(new ArmKey(0f, 0f), new ArmKey(0.3f, 1f), new ArmKey(1f, 1f));
    static volatile List<PenKey> pen = List.of();
    static volatile float angle = 70f, shiftX = 0.25f, shiftY = -0.5f, shake = 0.002f, shakeFrom = 0.6f;
    /** 펜 모델의 바늘이 -Y(아래)쪽이면 true: 그릴 때 X축으로 180° 돌림(0.6.1, D가 Blockbench로 만든 펜) */
    static volatile boolean penFlip = true;

    @Override
    public void onResourceManagerReload(ResourceManager rm) {
        Optional<Resource> r = rm.getResource(FILE);
        if (r.isEmpty()) { Log.error("주사 모션 파일 없음: " + FILE); return; }
        try (Reader rd = r.get().openAsReader()) {
            StringBuilder b = new StringBuilder();
            char[] buf = new char[4096];
            int n;
            while ((n = rd.read(buf)) > 0) b.append(buf, 0, n);
            Object j = JsonLite.parse(b.toString());
            if (!(j instanceof Map<?, ?> m)) throw new IllegalArgumentException("JSON 객체가 아님");
            Map<String, Object> ap = JsonLite.obj(m, "arm_pose");
            if (ap != null) {
                angle = f(ap.get("angle"), angle); shiftX = f(ap.get("shift_x"), shiftX); shiftY = f(ap.get("shift_y"), shiftY);
            }
            shake = f(m.get("shake"), shake);
            shakeFrom = f(m.get("shake_from"), shakeFrom);
            penFlip = !(m.get("pen_flip") instanceof Boolean bo) || bo;
            List<ArmKey> a = new ArrayList<>();
            List<Object> al = JsonLite.arr(m, "arm");
            if (al != null) for (Object o : al) if (o instanceof Map<?, ?> k) a.add(new ArmKey(f(k.get("t"), 0), f(k.get("raise"), 0)));
            List<PenKey> p = new ArrayList<>();
            List<Object> pl = JsonLite.arr(m, "pen");
            if (pl != null) for (Object o : pl) if (o instanceof Map<?, ?> k) {
                float[] pos = v3(k.get("pos")), rot = v3(k.get("rot"));
                p.add(new PenKey(f(k.get("t"), 0), new Vector3f(pos[0], pos[1], pos[2]),
                        new Quaternionf().rotationXYZ((float) Math.toRadians(rot[0]), (float) Math.toRadians(rot[1]), (float) Math.toRadians(rot[2])),
                        f(k.get("scale"), 0.6f)));
            }
            a.sort((x, y) -> Float.compare(x.t(), y.t()));
            p.sort((x, y) -> Float.compare(x.t(), y.t()));
            if (!a.isEmpty()) arm = a;
            pen = p;
            Log.info("주사 모션 읽음: 팔 키 " + a.size() + "개, 펜 키 " + p.size() + "개");
        } catch (Exception e) {
            Log.error("주사 모션 파일 읽기 실패(이전 것 유지): " + e);
        }
    }

    private static float f(Object o, float d) { return o instanceof Number n ? n.floatValue() : d; }
    private static float[] v3(Object o) {
        float[] r = new float[3];
        if (o instanceof List<?> l) for (int i = 0; i < 3 && i < l.size(); i++) r[i] = f(l.get(i), 0);
        return r;
    }
    private static float ease(float t) { return t * t * (3 - 2 * t); }

    static float raise(float t) {
        List<ArmKey> l = arm;
        if (t <= l.get(0).t()) return l.get(0).raise();
        for (int i = 1; i < l.size(); i++) {
            ArmKey a = l.get(i - 1), b = l.get(i);
            if (t <= b.t()) return a.raise() + (b.raise() - a.raise()) * ease((t - a.t()) / Math.max(1e-4f, b.t() - a.t()));
        }
        return l.get(l.size() - 1).raise();
    }

    /** t에서의 펜(위치·회전·크기). 키가 없으면 null */
    static PenKey penAt(float t) {
        List<PenKey> l = pen;
        if (l.isEmpty()) return null;
        if (t <= l.get(0).t()) return l.get(0);
        for (int i = 1; i < l.size(); i++) {
            PenKey a = l.get(i - 1), b = l.get(i);
            if (t <= b.t()) {
                float s = ease((t - a.t()) / Math.max(1e-4f, b.t() - a.t()));
                return new PenKey(t, new Vector3f(a.pos()).lerp(b.pos(), s), new Quaternionf(a.rot()).slerp(b.rot(), s), a.scale() + (b.scale() - a.scale()) * s);
            }
        }
        return l.get(l.size() - 1);
    }
}
