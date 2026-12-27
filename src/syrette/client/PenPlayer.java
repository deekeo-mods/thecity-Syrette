package syrette.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import syrette.CaseItem;
import syrette.CaseRing;
import syrette.InjectorItem;
import syrette.Log;
import syrette.PotionInjectorItem;
import syrette.Syrette;

import java.io.Reader;
import java.util.List;
import java.util.Map;

/**
 * 0.9.3(D 12-23): 1인칭 주사 애니메이션 재생기(다른 모드 필요 없음).
 * 모델 assets/syrette/syrette_anim/pen.geo.json + 동작 pen.animation.json(inject · inject_fast · inject_end) + 그림 textures/item/syringe_pen.png.
 * 리소스팩으로 덮어쓸 수 있고 F3+T로 다시 읽음. 3인칭은 Player Animator 애니메이션 그대로.
 * 0.9.6(D 12-27): 케이스 휠 주사 = inject_case(왼손이 케이스를 들고 열어 고른 주사기를 꺼냄). 케이스 모델 case_large · case_small.geo.json,
 * 칸 속 주사기는 케이스에 실제로 든 것을 주사기 모델로 눕혀 그림. 짧은 주사(구급)와 케이스 파일을 못 읽었을 때는 예전처럼 꺼내기 없이.
 * 흐름: 주사 중(USE) → 다 놓으면 inject_end(END) / 도중에 그만두면 그 자세로 아래로 내려감(CANCEL) → 원래 손.
 */
public final class PenPlayer implements ResourceManagerReloadListener {
    private static final ResourceLocation GEO = id("syrette_anim/pen.geo.json"), ANIM = id("syrette_anim/pen.animation.json"),
            TEX = id("textures/item/syringe_pen.png");
    private static final String INJECT = "inject", FAST = "inject_fast", CASE = "inject_case";
    /** 꺼내기만큼 inject보다 늦음(초) · 케이스 칸의 주사기가 손으로 옮겨 가는 순간 */
    private static final float CASE_SHIFT = 0.35f, CASE_TAKE = 0.35f;
    /** 이 틱 이하로 짧은 주사(구급 6틱)는 뚜껑 없는 짧은 동작 */
    private static final int FAST_TICKS = 10;
    private static final float CANCEL_SEC = 0.18f;
    private static final int[] TIER = {0x969CA6, 0x969CA6, 0x46CD69, 0x3796FF, 0xFF961E, 0xBE5AFF};

    private enum Mode { NONE, USE, END, CANCEL }
    private static volatile PenRig rig;
    /** 케이스 모델 하나와 그 그림. turn = 고른 칸을 3시로 돌림(8칸). 6칸은 막힌 자리 판에 주사기가 묻혀서 돌리지 않고 3시 칸과 내용만 바꿔 그림 */
    private record CaseRig(PenRig rig, ResourceLocation tex, boolean turn) {}
    private static volatile CaseRig largeCase, smallCase;
    /** 주사를 시작할 때 케이스에 들어 있던 것과 고른 칸 */
    private static List<ItemStack> contents = List.of();
    private static int picked = -1;
    private static String anim = INJECT;
    private static Mode mode = Mode.NONE;
    private static ItemStack pen = ItemStack.EMPTY;
    private static boolean byCase;
    private static int total, left;       // 주사 중: 전체 틱, 남은 틱
    private static float cutAt;           // 그만둔 순간의 진행 0~1
    private static long since;            // END·CANCEL 시작 시각
    private static float soundAt = -1f;   // 여기까지 소리를 냈음(애니메이션 초)

    private static ResourceLocation id(String p) { return ResourceLocation.fromNamespaceAndPath(Syrette.ID, p); }

    @Override
    public void onResourceManagerReload(ResourceManager rm) {
        try {
            PenRig r = new PenRig(read(rm, GEO), read(rm, ANIM));
            for (String a : new String[]{"inject", "inject_fast", "inject_end"}) if (!r.anims.containsKey(a)) throw new IllegalArgumentException("동작 없음: " + a);
            for (String b : new String[]{"idle_view", "righthand_pos", "lefthand_pos"}) if (!r.bones.containsKey(b)) throw new IllegalArgumentException("뼈 없음: " + b);
            CaseRig large = null, small = null;
            if (r.anims.containsKey(CASE)) try {
                large = caseRig(rm, r, "large", 8, true);
                small = caseRig(rm, r, "small", 6, false);
            } catch (Exception e) { Log.error("주사기 케이스 모델 읽기 실패(꺼내기 동작 없이 감): " + e); large = small = null; }
            rig = r;
            largeCase = large;
            smallCase = small;
            Log.info("주사 애니메이션 읽음: 뼈 " + r.bones.size() + "개, 동작 " + r.anims.keySet());
        } catch (Exception e) {
            Log.error("주사 애니메이션 읽기 실패(" + (rig == null ? "1인칭 동작 없이 감" : "이전 것 유지") + "): " + e);
        }
    }

    private static CaseRig caseRig(ResourceManager rm, PenRig pen, String size, int slots, boolean turn) throws java.io.IOException {
        PenRig c = new PenRig(read(rm, id("syrette_anim/case_" + size + ".geo.json")), pen);
        if (!c.bones.containsKey("tray")) throw new IllegalArgumentException("뼈 없음: tray");
        for (int i = 0; i < slots; i++) if (!c.bones.containsKey("slot_" + i)) throw new IllegalArgumentException("뼈 없음: slot_" + i);
        return new CaseRig(c, id("textures/item/injector_case_3d_" + size + ".png"), turn);
    }

    /** 지금 케이스에 맞는 모델(없으면 null) */
    private static CaseRig caseRig() { return contents.isEmpty() ? null : contents.size() > 6 ? largeCase : smallCase; }

    private static String read(ResourceManager rm, ResourceLocation f) throws java.io.IOException {
        try (Reader r = rm.getResourceOrThrow(f).openAsReader()) {
            StringBuilder b = new StringBuilder();
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) > 0) b.append(buf, 0, n);
            return b.toString();
        }
    }

    // ------------------------------------------------------------ 상태 (틱마다)

    /** 케이스 휠 주사가 시작됨: 그때 케이스 내용과 고른 칸을 기억 */
    static void openCase(ItemStack box, int slot) {
        contents = CaseItem.read(box).stream().map(ItemStack::copy).toList();
        picked = slot;
        if (slot < 0 || slot >= contents.size()) contents = List.of();
    }

    /** stack = 지금 놓는 주사기(없으면 EMPTY), dur = 전체 틱, rem = 남은 틱 */
    static void tick(LocalPlayer p, ItemStack stack, int dur, int rem, boolean fromCase) {
        if (rig == null) return;
        if (!stack.isEmpty()) {
            if (mode != Mode.USE) {
                mode = Mode.USE;
                total = Math.max(1, dur);
                anim = total <= FAST_TICKS ? FAST : fromCase && caseRig() != null ? CASE : INJECT;
                soundAt = 0f;
            }
            pen = stack.copyWithCount(1);
            left = rem;
            byCase = fromCase;
            float len = length(), t = use(0.5f) * len;
            boolean fast = anim.equals(FAST);
            float late = 0f;
            if (anim.equals(CASE)) {
                late = CASE_SHIFT;
                cue(p, t, 0.19f, Syrette.CASE_OPEN_SOUND.get(), 0.4f);
                cue(p, t, 0.36f, Syrette.CASE_TAKE_SOUND.get(), 0.25f);
                cue(p, t, 0.52f, Syrette.CASE_CLOSE_SOUND.get(), 0.35f);
            }
            cue(p, t, fast ? -1f : 0.26f + late, Syrette.CAP_SOUND.get(), 0.5f);
            cue(p, t, fast ? 0.15f : 0.68f + late, Syrette.STAB_SOUND.get(), 0.25f);
            cue(p, t, fast ? 0.21f : 0.77f + late, Syrette.PRESS_SOUND.get(), 0.4f);
            soundAt = Math.max(soundAt, t);
            return;
        }
        if (mode == Mode.USE) {
            boolean done = left <= (byCase ? 3 : 2); // 서버 소식이 한두 틱 먼저 와도 '다 놓음'으로 봄
            cutAt = done ? 1f : use(1f); // 마지막으로 그린 자세에서 이어지게
            mode = done ? Mode.END : Mode.CANCEL;
            since = System.nanoTime();
            if (done) play(p, Syrette.PULL_SOUND.get(), 0.25f);
        } else if (mode == Mode.END && sec() >= rig.anims.get("inject_end").length || mode == Mode.CANCEL && sec() >= CANCEL_SEC) {
            mode = Mode.NONE;
            // 원래 들고 있던 것이 아래에서 올라오게(바닐라 '바꿔 들기')
            var hands = Minecraft.getInstance().gameRenderer.itemInHandRenderer;
            hands.itemUsed(InteractionHand.MAIN_HAND);
            hands.itemUsed(InteractionHand.OFF_HAND);
        }
    }

    static void reset() { mode = Mode.NONE; pen = ItemStack.EMPTY; }

    private static void cue(LocalPlayer p, float t, float when, SoundEvent s, float vol) {
        if (when >= 0f && soundAt <= when && t > when) play(p, s, vol);
    }

    private static void play(LocalPlayer p, SoundEvent s, float vol) {
        p.level().playLocalSound(p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, vol, 0.96f + p.getRandom().nextFloat() * 0.08f, false);
    }

    private static float sec() { return (System.nanoTime() - since) / 1e9f; }
    private static float length() { return rig.anims.get(anim).length; }

    /** 진행 0~1: 첫 그림(남은 틱 = 전체−1)에서 0, 마지막 틱이 끝날 때 1 */
    private static float use(float pt) { return Math.clamp((total - 1 - left + pt) / Math.max(1, total - 1), 0f, 1f); }

    static boolean active() { return rig != null && mode != Mode.NONE; }

    // ------------------------------------------------------------ 그리기

    private record Shot(PenRig.Anim anim, float t, float drop) {}

    private static Shot shot(float pt) {
        PenRig r = rig;
        return switch (mode) {
            case USE -> new Shot(r.anims.get(anim), use(pt) * length(), 0f);
            case END -> new Shot(r.anims.get("inject_end"), sec(), 0f);
            case CANCEL -> { float k = Math.min(1f, sec() / CANCEL_SEC); yield new Shot(r.anims.get(anim), cutAt * length(), k * k * 18f); }
            default -> null;
        };
    }

    /** 1인칭 손 차례. 우리가 그렸으면 true(바닐라·다른 모드 손은 안 그림). preview = /syrette_anim 미리보기 진행(없으면 음수) */
    static boolean render(RenderHandEvent e, LocalPlayer p, float preview) {
        PenRig r = rig;
        if (r == null) return false;
        Shot s;
        ItemStack stack = pen;
        if (mode != Mode.NONE) s = shot(e.getPartialTick());
        else if (preview >= 0f) {
            stack = p.getMainHandItem();
            PenRig.Anim a = r.anims.get(syrette.Inject.baseUseTicks(stack) <= FAST_TICKS ? FAST : INJECT);
            s = new Shot(a, preview * a.length, 0f);
        } else return false;
        e.setCanceled(true);
        if (e.getHand() != InteractionHand.MAIN_HAND || p.isInvisible()) return true;
        boolean lefty = p.getMainArm() == HumanoidArm.LEFT;
        PoseStack ps = e.getPoseStack();
        MultiBufferSource buf = e.getMultiBufferSource();
        Matrix4f view = r.view(r.camera(s.anim, s.t));
        Map<String, Matrix4f> pose = r.pose(s.anim, s.t);
        ps.pushPose();
        if (lefty) mul(ps, new Matrix4f().scaling(-1f, 1f, 1f));
        ps.translate(0f, -s.drop / 16f, 0f);
        mul(ps, view);
        // 팔 먼저(다른 버퍼) → 주사기
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer pr) {
            arm(ps, buf, e.getPackedLight(), p, pr, r, pose, "righthand_pos", false, lefty);
            arm(ps, buf, e.getPackedLight(), p, pr, r, pose, "lefthand_pos", true, lefty);
        }
        CaseRig box = s.anim == r.anims.get(CASE) ? caseRig() : null; // 빼는 동작(inject_end)에는 케이스가 없음
        if (box != null) drawCase(ps, buf, e.getPackedLight(), r, box, s);
        drawPen(ps, buf, e.getPackedLight(), r, pose, stack);
        ps.popPose();
        return true;
    }

    /** 케이스와 칸 속 주사기. 고른 칸은 늘 3시(오른쪽)에 오고, 꺼내는 순간부터 비어 보임 */
    private static void drawCase(PoseStack ps, MultiBufferSource buf, int light, PenRig pen, CaseRig box, Shot s) {
        PenRig c = box.rig;
        Map<String, Matrix4f> pose = c.pose(s.anim, s.t, "tray", box.turn ? 90 - CaseRing.degrees(picked) : 0);
        if (!pose.containsKey("tray")) return; // 화면 밖으로 치운 뒤(크기 0)
        draw(ps, buf.getBuffer(RenderType.entityCutoutNoCull(box.tex)), light, c, pose, 0xFFFFFF, 0xFFFFFF);
        Map<String, Matrix4f> rest = pen.pose(null, 0f);
        for (int i = 0; i < contents.size(); i++) {
            int from = box.turn || i != picked && i != 1 ? i : i == 1 ? picked : 1; // 6칸: 고른 칸 ↔ 3시 칸(1번) 내용 바꾸기
            ItemStack in = contents.get(from);
            if (in.isEmpty() || from == picked && s.t >= CASE_TAKE) continue;
            Matrix4f lie = PenRig.lying(pose.get("slot_" + i), c.bones.get("slot_" + i).pivot, CaseRing.degrees(i));
            ps.pushPose();
            mul(ps, lie);
            drawPen(ps, buf, light, pen, rest, in);
            ps.popPose();
        }
    }

    private static void drawPen(PoseStack ps, MultiBufferSource buf, int light, PenRig r, Map<String, Matrix4f> pose, ItemStack stack) {
        int type = 0xFFFFFF, tier = TIER[3];
        if (stack.getItem() instanceof InjectorItem i) { type = ClientSetup.vivid(i.type.color); tier = TIER[Math.clamp(i.type.tier, 0, 5)]; }
        else if (stack.getItem() instanceof PotionInjectorItem) type = PotionInjectorItem.liquidColor(stack);
        draw(ps, buf.getBuffer(RenderType.entityCutoutNoCull(TEX)), light, r, pose, type, tier);
    }

    /** 뼈마다 면을 그림. type·tier = 주사기 종류 색·티어 색(그 이름의 뼈에만) */
    private static void draw(PoseStack ps, VertexConsumer vc, int packedLight, PenRig r, Map<String, Matrix4f> pose, int type, int tier) {
        Matrix4f base = ps.last().pose();
        for (PenRig.Bone b : r.bones.values()) {
            Matrix4f m = pose.get(b.name);
            if (m == null || b.quads.isEmpty() || b.name.endsWith("hand_pos")) continue; // 확인용 팔 큐브는 안 그림
            int c = b.name.endsWith("tint_type") ? type : b.name.equals("tint_tier") ? tier : 0xFFFFFF;
            int light = b.name.startsWith("liquid") ? LightTexture.FULL_BRIGHT : packedLight;
            Matrix4f full = new Matrix4f(base).mul(m);
            Matrix3f nm = new Matrix3f(ps.last().normal()).mul(PenRig.normal(m));
            Vector3f v = new Vector3f(), n = new Vector3f();
            for (PenRig.Quad q : b.quads) {
                nm.transform(q.n(), n).normalize();
                for (int k = 0; k < 4; k++) {
                    full.transformPosition(q.p()[k][0], q.p()[k][1], q.p()[k][2], v);
                    vc.addVertex(v.x, v.y, v.z).setColor((c >> 16) & 255, (c >> 8) & 255, c & 255, 255).setUv(q.uv()[k][0], q.uv()[k][1])
                            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
                }
            }
        }
    }

    private static void mul(PoseStack ps, Matrix4f m) {
        ps.last().pose().mul(m);
        Matrix3f n = PenRig.normal(m);
        float k = (float) Math.cbrt(Math.abs(n.determinant())); // 크기는 빼고 방향만
        ps.last().normal().mul(n.scale(1f / k));
    }

    /**
     * 플레이어 팔(스킨 그대로)을 *_pos 뼈 자리에. 마인크래프트 팔 모델의 칸(오른팔 X −8~−4 · 왼팔 X 4~8, 어깨 → 손끝 = Y 0~12)이 Blockbench 확인용 팔과 같음.
     * 왼손잡이는 전체가 좌우로 뒤집혀 있으므로 반대쪽 팔을 한 번 더 뒤집어 그림(스킨이 안 뒤집히게).
     */
    private static void arm(PoseStack ps, MultiBufferSource buf, int light, AbstractClientPlayer p, PlayerRenderer pr, PenRig r,
                            Map<String, Matrix4f> pose, String bone, boolean leftArm, boolean lefty) {
        Matrix4f m = pose.get(bone);
        if (m == null) return;
        boolean useLeft = leftArm != lefty;
        PlayerModel<AbstractClientPlayer> pm = pr.getModel();
        ps.pushPose();
        Vector3f pv = r.bones.get(bone).pivot;
        mul(ps, new Matrix4f(m).translate(pv.x, pv.y, pv.z));
        if (lefty) mul(ps, new Matrix4f().scaling(-1f, 1f, 1f));
        ps.last().pose().scale(16f); // ModelPart는 스스로 1/16로 줄여 그림
        ResourceLocation skin = p.getSkin().texture();
        part(ps, buf.getBuffer(RenderType.entitySolid(skin)), light, useLeft ? pm.leftArm : pm.rightArm, useLeft, true);
        part(ps, buf.getBuffer(RenderType.entityTranslucent(skin)), light, useLeft ? pm.leftSleeve : pm.rightSleeve, useLeft,
                p.isModelPartShown(useLeft ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE));
        ps.popPose();
    }

    private static void part(PoseStack ps, VertexConsumer vc, int light, ModelPart a, boolean left, boolean shown) {
        if (!shown) return;
        float x = a.x, y = a.y, z = a.z, rx = a.xRot, ry = a.yRot, rz = a.zRot, sx = a.xScale, sy = a.yScale, sz = a.zScale;
        boolean vis = a.visible;
        a.setPos(left ? 5f : -5f, 2f, 0f);
        a.setRotation(0f, 0f, 0f);
        a.xScale = a.yScale = a.zScale = 1f;
        a.visible = true;
        a.render(ps, vc, light, OverlayTexture.NO_OVERLAY);
        a.setPos(x, y, z);
        a.setRotation(rx, ry, rz);
        a.xScale = sx; a.yScale = sy; a.zScale = sz;
        a.visible = vis;
    }

    /** 꽂을 때 화면이 아주 살짝 튐(camera 뼈, 최대 0.75도) */
    static void camera(ViewportEvent.ComputeCameraAngles e) {
        Minecraft mc = Minecraft.getInstance();
        if (!active() || mode != Mode.USE || mc.player == null || !mc.options.getCameraType().isFirstPerson() || e.getCamera().getEntity() != mc.player) return;
        Shot s = shot((float) e.getPartialTick());
        float[] c = rig.camera(s.anim, s.t);
        float f = mc.player.getMainArm() == HumanoidArm.LEFT ? -1f : 1f;
        e.setPitch(e.getPitch() - c[0]);
        e.setYaw(e.getYaw() - f * c[1]);
        e.setRoll(e.getRoll() - f * c[2]);
    }
}
