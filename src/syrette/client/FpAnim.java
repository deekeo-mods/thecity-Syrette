package syrette.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import syrette.JsonLite;
import syrette.Log;
import syrette.Syrette;

import java.io.Reader;
import java.util.*;

/**
 * 0.7.0: 1인칭 전용 팔 애니메이션(Blockbench 팔 틀로 만든 것)을 Syrette가 직접 그림 — 다른 모드 필요 없음.
 * 파일: assets/syrette/fp_animations/*.animation.json (Bedrock/AzureLib 형식), 이름에 "inject"가 들어간 것.
 * 뼈: fp_player_arms(전체), rightArm·leftArm(팔), fp_r_item(오른손에 든 것 = 주사기), fp_camera(아직 안 씀).
 *
 * 그리는 순서·숫자(카메라 기준점, 팔 피벗, 팔 모양 맞추는 배율, 회전 순서 Z→Y→X, 파일의 X·Y 부호)는
 * First Person PAL Expansion(RazorPlay01, MIT)의 FpArmRenderUtil·FpArmRendererMixin과 같게 맞춤 —
 * 그래서 그 모드의 Blockbench 틀·1인칭 카메라 플러그인 화면과 게임이 같게 보임. 출처: THIRD_PARTY_NOTICES.
 */
public final class FpAnim implements ResourceManagerReloadListener {
    static final float[] R_ARM_PIVOT = {6f, 6f, 6f}, L_ARM_PIVOT = {-6f, 6f, 6f};
    static final float[] R_ITEM_PIVOT = {6f, 6f, 6f}, L_ITEM_PIVOT = {-6f, 6f, 6f};

    record Key(float t, float[] v, String easing) {}
    record Track(List<Key> keys) {
        float[] at(float t, float[] def) {
            if (keys.isEmpty()) return def;
            if (t <= keys.get(0).t) return keys.get(0).v;
            for (int i = 1; i < keys.size(); i++) {
                Key b = keys.get(i);
                if (t <= b.t) {
                    Key a = keys.get(i - 1);
                    float k = b.t > a.t ? (t - a.t) / (b.t - a.t) : 1f;
                    k = ease(b.easing, k);
                    return new float[]{a.v[0] + (b.v[0] - a.v[0]) * k, a.v[1] + (b.v[1] - a.v[1]) * k, a.v[2] + (b.v[2] - a.v[2]) * k};
                }
            }
            return keys.get(keys.size() - 1).v;
        }
    }
    record Bone(Track rot, Track pos, Track scale) {
        /** Blockbench 화면 값(파일은 X·Y 회전, X 위치가 거울로 저장됨) */
        float[] rot(float t) { float[] f = rot.at(t, ZERO); return new float[]{-f[0], -f[1], f[2]}; }
        float[] pos(float t) { float[] f = pos.at(t, ZERO); return new float[]{-f[0], f[1], f[2]}; }
        float[] scale(float t) { return scale.at(t, ONE); }
    }
    record Anim(String name, float length, Map<String, Bone> bones) {}

    static final float[] ZERO = {0, 0, 0}, ONE = {1, 1, 1};
    static volatile Anim anim;

    public static boolean available() { return anim != null; }

    @Override
    public void onResourceManagerReload(ResourceManager rm) {
        Anim found = null;
        for (Map.Entry<ResourceLocation, Resource> e : rm.listResources("fp_animations", id -> id.getPath().endsWith(".json")).entrySet()) {
            if (!Syrette.ID.equals(e.getKey().getNamespace())) continue;
            try (Reader r = e.getValue().openAsReader()) {
                StringBuilder sb = new StringBuilder(); char[] buf = new char[4096]; int n;
                while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
                Map<String, Object> anims = JsonLite.obj(JsonLite.parse(sb.toString()), "animations");
                if (anims == null) continue;
                for (Map.Entry<String, Object> a : anims.entrySet()) {
                    if (!a.getKey().contains("inject")) continue;
                    found = parse(a.getKey(), a.getValue());
                    break;
                }
            } catch (Exception ex) {
                Log.error("1인칭 애니메이션 읽기 실패 " + e.getKey() + ": " + ex);
            }
            if (found != null) break;
        }
        anim = found;
        if (found != null) Log.info("1인칭 주사 애니메이션 읽음: " + found.name + " (" + found.length + "초, 뼈 " + found.bones.keySet() + ")");
        else Log.info("1인칭 주사 애니메이션 없음(fp_animations) — 다른 방식으로 그림");
    }

    @SuppressWarnings("unchecked")
    static Anim parse(String name, Object o) {
        Float len = JsonLite.num(o, "animation_length");
        Map<String, Bone> bones = new HashMap<>();
        Map<String, Object> bs = JsonLite.obj(o, "bones");
        if (bs != null) for (Map.Entry<String, Object> b : bs.entrySet()) {
            bones.put(b.getKey(), new Bone(track(((Map<String, Object>) b.getValue()).get("rotation")),
                    track(((Map<String, Object>) b.getValue()).get("position")),
                    track(((Map<String, Object>) b.getValue()).get("scale"))));
        }
        return new Anim(name, len == null ? 1f : len, bones);
    }

    @SuppressWarnings("unchecked")
    static Track track(Object o) {
        List<Key> keys = new ArrayList<>();
        if (o == null) return new Track(keys);
        float[] direct = vec(o);
        if (direct != null) { keys.add(new Key(0f, direct, "linear")); return new Track(keys); }
        if (o instanceof Map<?, ?> m) {
            if (m.containsKey("vector")) { float[] v = vec(m.get("vector")); if (v != null) keys.add(new Key(0f, v, "linear")); return new Track(keys); }
            for (Map.Entry<?, ?> e : m.entrySet()) {
                float t;
                try { t = Float.parseFloat(String.valueOf(e.getKey())); } catch (NumberFormatException ex) { continue; }
                Object kv = e.getValue();
                float[] v = vec(kv);
                String easing = "linear";
                if (v == null && kv instanceof Map<?, ?> km) {
                    Object vv = km.containsKey("vector") ? km.get("vector") : km.containsKey("post") ? km.get("post") : km.get("pre");
                    if (vv instanceof Map<?, ?> vm && vm.containsKey("vector")) vv = vm.get("vector");
                    v = vec(vv);
                    if (km.get("easing") instanceof String s) easing = s;
                }
                if (v != null) keys.add(new Key(t, v, easing));
            }
        }
        keys.sort(Comparator.comparingDouble(Key::t));
        return new Track(keys);
    }

    static float[] vec(Object o) {
        if (o instanceof List<?> l && l.size() >= 3) {
            float[] v = new float[3];
            for (int i = 0; i < 3; i++) {
                Object x = l.get(i);
                if (x instanceof Number n) v[i] = n.floatValue();
                else try { v[i] = Float.parseFloat(String.valueOf(x).trim()); } catch (NumberFormatException e) { v[i] = 0f; } // molang 식은 0
            }
            return v;
        }
        if (o instanceof Number n) return new float[]{n.floatValue(), n.floatValue(), n.floatValue()};
        return null;
    }

    static float ease(String e, float k) {
        if (e == null) return k;
        return switch (e) {
            case "easeInSine" -> 1f - (float) Math.cos(k * Math.PI / 2);
            case "easeOutSine" -> (float) Math.sin(k * Math.PI / 2);
            case "easeInOutSine" -> -((float) Math.cos(Math.PI * k) - 1f) / 2f;
            case "easeInQuad" -> k * k;
            case "easeOutQuad" -> 1f - (1f - k) * (1f - k);
            case "easeInOutQuad" -> k < 0.5f ? 2f * k * k : 1f - (float) Math.pow(-2f * k + 2f, 2) / 2f;
            case "easeInCubic" -> k * k * k;
            case "easeOutCubic" -> 1f - (float) Math.pow(1f - k, 3);
            case "easeInOutCubic" -> k < 0.5f ? 4f * k * k * k : 1f - (float) Math.pow(-2f * k + 2f, 3) / 2f;
            case "step" -> k < 1f ? 0f : 1f;
            default -> k;
        };
    }

    /**
     * 1인칭 팔 둘 + 오른손 주사기를 그림. prog = 0~1(주사 진행). 바닐라 손 그리기 차례(RenderHandEvent)의 자세에서 부름.
     */
    static void render(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, ItemStack pen, float prog) {
        Anim a = anim;
        if (a == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer r)) return;
        float t = prog * a.length;
        PlayerModel<AbstractClientPlayer> model = r.getModel();
        ResourceLocation skin = p.getSkin().texture();
        Bone root = a.bones.get("fp_player_arms");
        Bone ra = a.bones.get("rightArm"), la = a.bones.get("leftArm"), ri = a.bones.get("fp_r_item");

        ps.pushPose();
        ps.translate(0f, -0.52f, -0.72f);                       // 카메라 기준점(눈 0.52 아래, 0.72 앞)
        if (root != null) bone(ps, root, t, ZERO, true);
        if (ra != null) { ps.pushPose(); bone(ps, ra, t, R_ARM_PIVOT, true); arm(ps, buf, light, model.rightArm, model.rightSleeve, p.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE), R_ARM_PIVOT, true, skin); ps.popPose(); }
        if (la != null) { ps.pushPose(); bone(ps, la, t, L_ARM_PIVOT, true); arm(ps, buf, light, model.leftArm, model.leftSleeve, p.isModelPartShown(PlayerModelPart.LEFT_SLEEVE), L_ARM_PIVOT, false, skin); ps.popPose(); }
        if (!pen.isEmpty() && (ra != null || ri != null)) {
            ps.pushPose();
            if (ra != null) bone(ps, ra, t, R_ARM_PIVOT, true);  // 주사기 뼈는 오른팔의 자식
            ps.translate(R_ITEM_PIVOT[0] / 16f, R_ITEM_PIVOT[1] / 16f, R_ITEM_PIVOT[2] / 16f);
            if (ri != null) bone(ps, ri, t, ZERO, false);
            // 아이템 모델의 1×1×1 상자 가운데가 뼈 자리(renderStatic NONE이 −0.5씩 옮김), 표시 변환 없음
            mc.getItemRenderer().renderStatic(p, pen, ItemDisplayContext.NONE, false, ps, buf, p.level(), light, OverlayTexture.NO_OVERLAY, p.getId());
            ps.popPose();
        }
        ps.popPose();
    }

    /** 뼈 하나: 위치 → (피벗) 회전 Z→Y→X → 크기 → (피벗 되돌림) */
    static void bone(PoseStack ps, Bone b, float t, float[] pivot, boolean back) {
        float[] pos = b.pos(t), rot = b.rot(t), sc = b.scale(t);
        ps.translate(pos[0] / 16f, pos[1] / 16f, pos[2] / 16f);
        ps.translate(pivot[0] / 16f, pivot[1] / 16f, pivot[2] / 16f);
        if (rot[2] != 0) ps.mulPose(Axis.ZP.rotationDegrees(rot[2]));
        if (rot[1] != 0) ps.mulPose(Axis.YP.rotationDegrees(rot[1]));
        if (rot[0] != 0) ps.mulPose(Axis.XP.rotationDegrees(rot[0]));
        ps.scale(sc[0], sc[1], sc[2]);
        if (back) ps.translate(-pivot[0] / 16f, -pivot[1] / 16f, -pivot[2] / 16f);
    }

    /** 바닐라 팔 모양을 틀의 팔 상자에 맞춰 그림(배율·이동 숫자는 First Person PAL Expansion과 같음) */
    static void arm(PoseStack ps, MultiBufferSource buf, int light, ModelPart arm, ModelPart sleeve, boolean sleeveShown,
                    float[] pivot, boolean right, ResourceLocation skin) {
        ps.pushPose();
        ps.scale(0.67f, 1.33f, 0.67f);
        ps.translate(right ? 0.25f : -0.25f, -0.43625f, 0.1625f);
        arm.resetPose(); sleeve.resetPose();
        arm.visible = true;
        arm.setPos(pivot[0], pivot[1], pivot[2]); arm.setRotation(0, 0, 0);
        arm.render(ps, buf.getBuffer(RenderType.entitySolid(skin)), light, OverlayTexture.NO_OVERLAY);
        if (sleeveShown) {
            sleeve.visible = true;
            sleeve.setPos(pivot[0], pivot[1], pivot[2]); sleeve.setRotation(0, 0, 0);
            sleeve.render(ps, buf.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY);
        }
        arm.resetPose(); sleeve.resetPose();
        ps.popPose();
    }
}
