package syrette.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ComputeFovModifierEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import syrette.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 클라이언트: 휠 키, 1인칭 꽂기 모션, 포션 주사기 액체 색, 케이스 주사 진행 막대, 진통제(맞아도 화면 안 흔들림), 집중(시야 좁아짐).
 */
public final class ClientSetup {
    public static final KeyMapping WHEEL = new KeyMapping("key.syrette.wheel", InputConstants.Type.KEYSYM, InputConstants.KEY_H, "key.categories.syrette");
    private static final int HOLD_TICKS = 4;
    private static int held;
    private static ItemStack progIcon = ItemStack.EMPTY;
    private static int progTotal, progLeft;

    private ClientSetup() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> e.register(WHEEL));
        modBus.addListener(RegisterClientExtensionsEvent.class, e -> {
            List<Item> items = new ArrayList<>();
            ModItems.INJECTORS.values().forEach(d -> items.add(d.get()));
            items.add(ModItems.POTION_INJECTOR.get());
            e.registerItem(new InjectMotion(), items.toArray(new Item[0]));
        });
        modBus.addListener(RegisterColorHandlersEvent.Item.class, e -> {
            e.register((stack, layer) -> layer == 1 ? PotionInjectorItem.liquidColor(stack) : -1, ModItems.POTION_INJECTOR.get());
            ModItems.INJECTORS.forEach((t, d) -> e.register((stack, layer) -> layer == 1 ? 0xFF000000 | t.color : -1, d.get()));
        });
        modBus.addListener(RegisterMenuScreensEvent.class, e -> e.register(CaseMenu.TYPE.get(), CaseScreen::new));
        NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, ClientSetup::onRenderHand);
        modBus.addListener(RegisterGuiLayersEvent.class, e ->
                e.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Syrette.ID, "case_progress"), (g, dt) -> drawProgress(g)));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(ComputeFovModifierEvent.class, e -> {
            if (e.getPlayer().hasEffect(ModEffects.FOCUS)) e.setNewFovModifier(e.getNewFovModifier() * 0.85f);
        });
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        if (progLeft > 0) { progLeft--; CaseInjection.clientLeft = progLeft; }
        // 진통제: 맞았을 때 화면 기울어짐 없음
        if (p.hasEffect(ModEffects.PAINKILLER)) p.hurtTime = 0;
        // 휠 키 꾹
        if (mc.screen == null && WHEEL.isDown()) {
            if (++held == HOLD_TICKS) openWheel(mc, p);
        } else if (!WHEEL.isDown()) {
            held = 0;
        }
    }

    private static void openWheel(Minecraft mc, LocalPlayer p) {
        ItemStack c = CaseFinder.find(p);
        if (c.isEmpty()) { p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.syrette.no_case"), true); return; }
        NonNullList<ItemStack> l = CaseItem.read(c);
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) if (!l.get(i).isEmpty()) slots.add(i);
        if (slots.isEmpty() && progLeft <= 0) { p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.syrette.case_empty"), true); return; }
        mc.setScreen(new WheelScreen(l, slots, progLeft > 0));
    }

    public static void onProgress(ItemStack icon, int total) {
        progIcon = icon;
        progTotal = total;
        progLeft = total;
    }

    private static void drawProgress(GuiGraphics g) {
        if (progLeft <= 0 || progTotal <= 0) return;
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight();
        int bw = 80, x = w / 2 - bw / 2, y = h - 62;
        float f = 1f - progLeft / (float) progTotal;
        g.fill(x - 1, y - 1, x + bw + 1, y + 4, 0xA0000000);
        g.fill(x, y, x + (int) (bw * f), y + 3, 0xFF60D0FF);
        if (!progIcon.isEmpty()) g.renderItem(progIcon, x - 20, y - 7);
        g.drawCenteredString(mc.font, net.minecraft.network.chat.Component.translatable("hud.syrette.injecting"), w / 2, y - 10, 0xFFFFFFFF);
    }

    /** 사용 진행도 0~1 (손에 든 주사기를 쓰는 중일 때) */
    static float useProgress(LocalPlayer p, ItemStack stack, float pt) {
        int dur = stack.getUseDuration(p);
        float used = dur - (p.getUseItemRemainingTicks() - pt + 1.0f);
        return Mth.clamp(used / Math.max(1, dur), 0f, 1f);
    }

    static float seg(float t, float a, float b) { return Mth.clamp((t - a) / (b - a), 0f, 1f); }
    static float ease(float t) { return t * t * (3 - 2 * t); }

    // 팔 자세(시뮬레이터 tools/fp_sim.py로 맞춘 값): 화면 축 회전 각도, 화면 이동
    private static final float ARM_ANG = 70f, ARM_SX = 0.25f, ARM_SY = -0.5f;
    /** 들고 있을 때(모델 표시값과 같게: 회전 [-15,0,±20], 이동 [±1,-2.5,0]/16, 크기 0.75) → 주사 중 크기 */
    private static final float HOLD_SCALE = 0.75f, PEN_SCALE = 0.6f;
    private static final float HOLD_TX = 1f / 16f, HOLD_TY = -2.5f / 16f, HOLD_TZ = 0f;
    /** 모델 가운데에서 바늘 쪽 끝까지(모델 길이 17/16, -0.5 뒤) */
    private static final float TIP = 9f / 16f;

    private static boolean injecting(LocalPlayer p) {
        return p != null && p.isUsingItem() && p.getUsedItemHand() == InteractionHand.MAIN_HAND && Inject.isInjector(p.getUseItem());
    }

    /** 케이스 주사 중인가(서버가 보낸 진행) */
    private static boolean caseInjecting() { return progLeft > 0 && progTotal > 0 && !progIcon.isEmpty(); }

    /** 다른 팔(팔뚝)의 자세. f = 그 팔 쪽(오른팔 1, 왼팔 -1), a = 올라온 정도 0~1. 바닐라 맨손 자세 앞에 화면 이동·회전을 붙임 */
    private static void armPose(PoseStack ps, float f, float a) {
        ps.translate(-f * ARM_SX * a, ARM_SY * a - 0.7f * (1f - a), 0f);
        ps.mulPose(Axis.ZP.rotationDegrees(f * ARM_ANG * a));
        ps.translate(f * 0.64f, -0.6f, -0.72f);
        ps.mulPose(Axis.YP.rotationDegrees(f * 45f));
        ps.translate(f * -1.0f, 3.6f, 3.5f);
        ps.mulPose(Axis.ZP.rotationDegrees(f * 120f));
        ps.mulPose(Axis.XP.rotationDegrees(200f));
        ps.mulPose(Axis.YP.rotationDegrees(f * -135f));
        ps.translate(f * 5.6f, 0f, 0f);
    }

    /**
     * 주사 중 1인칭은 우리가 직접 그림(다른 1인칭 모드가 손 그리기를 바꿔도 같게):
     * 다른 손 차례 = 그 팔을 화면 아래에서 올려 팔뚝을 가로로 / 주로 쓰는 손 차례 = 펜을 팔뚝 안쪽 면에 수직으로 눌러 댐.
     * 0~30% 팔이 올라옴, 15~50% 펜이 팔 위로 이동하며 방향을 맞춤, 50~60% 눌러 댐, 그 뒤 끝까지 누른 채 유지.
     */
    private static void onRenderHand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        ItemStack pen;
        float prog;
        if (injecting(p)) {
            pen = p.getUseItem();
            prog = useProgress(p, pen, e.getPartialTick());
        } else if (caseInjecting()) { // 케이스 휠로 고른 주사: 손에 뭘 들었든 같은 모션
            pen = progIcon;
            prog = Mth.clamp(1f - (progLeft - e.getPartialTick()) / progTotal, 0f, 1f);
        } else return;
        e.setCanceled(true);
        if (p.isInvisible()) return;
        float a = ease(seg(prog, 0f, 0.3f));
        HumanoidArm other = p.getMainArm().getOpposite();
        float f = other == HumanoidArm.RIGHT ? 1f : -1f;
        PoseStack ps = e.getPoseStack();
        if (e.getHand() == InteractionHand.OFF_HAND) {
            ps.pushPose();
            armPose(ps, f, a);
            if (mc.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer r) {
                if (other == HumanoidArm.RIGHT) r.renderRightHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
                else r.renderLeftHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
            }
            ps.popPose();
            return;
        }
        // 팔뚝 안쪽 면 가운데(팔 모델 좌표)와 그 면의 바깥 방향 → 화면 좌표
        PoseStack tmp = new PoseStack();
        armPose(tmp, f, a);
        Matrix4f armM = tmp.last().pose();
        Vector3f P = armM.transformPosition(new Vector3f(f < 0 ? 8f / 16f : -8f / 16f, 7f / 16f, 0f));
        Vector3f N = armM.transformDirection(new Vector3f(-f, 0f, 0f)).normalize();
        float side = -f;
        float m = ease(seg(prog, 0.15f, 0.5f)), c = ease(seg(prog, 0.5f, 0.6f));
        // 시작: 들고 있을 때와 같은 자리·기울기·크기(모델 표시값)
        Quaternionf qs = new Quaternionf().rotationXYZ((float) Math.toRadians(-15), 0f, (float) Math.toRadians(side * 20));
        Vector3f center = new Vector3f(side * (0.56f + HOLD_TX), -0.52f + HOLD_TY, -0.72f + HOLD_TZ);
        Vector3f st = new Vector3f(0f, TIP * HOLD_SCALE, 0f).rotate(qs).add(center);
        Quaternionf qc = new Quaternionf().rotationTo(new Vector3f(0f, 1f, 0f), new Vector3f(N).negate());
        Vector3f hover = new Vector3f(N).mul(0.10f).add(P);
        Vector3f tip = new Vector3f(st).lerp(hover, m).sub(new Vector3f(N).mul(0.11f * c));
        if (c >= 1f) tip.add(new Vector3f(N).mul((float) Math.sin(prog * 90) * 0.002f)); // 누르는 동안 손 떨림 조금
        Quaternionf q = new Quaternionf(qs).slerp(qc, m);
        ps.pushPose();
        ps.translate(tip.x, tip.y, tip.z);
        ps.mulPose(q);
        float k = HOLD_SCALE + (PEN_SCALE - HOLD_SCALE) * m;
        ps.scale(k, k, k);
        ps.translate(0f, -TIP, 0f); // 바늘 쪽 끝이 기준점
        mc.getItemRenderer().renderStatic(p, pen, ItemDisplayContext.NONE, false, ps, e.getMultiBufferSource(), p.level(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, p.getId());
        ps.popPose();
    }

    /** 3인칭: 주사 중엔 두 팔을 앞으로(쇠뇌 장전 자세) */
    static final class InjectMotion implements IClientItemExtensions {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity e, InteractionHand hand, ItemStack stack) {
            return e.isUsingItem() && e.getUseItem() == stack ? HumanoidModel.ArmPose.CROSSBOW_CHARGE : null;
        }
    }
}
