package syrette.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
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

    /** 주로 쓰는 손으로 주사 중이면 그 사람의 팔뚝(다른 팔)을 화면에 올림 */
    private static void onRenderHand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || e.getHand() != InteractionHand.OFF_HAND) return;
        if (!p.isUsingItem() || p.getUsedItemHand() != InteractionHand.MAIN_HAND || !Inject.isInjector(p.getUseItem())) return;
        e.setCanceled(true); // 왼손에 든 것 대신 맨팔을 그림
        if (p.isInvisible()) return;
        float prog = useProgress(p, p.getUseItem(), e.getPartialTick());
        float a = ease(seg(prog, 0f, 0.3f));
        HumanoidArm arm = p.getMainArm().getOpposite();
        float f = arm == HumanoidArm.RIGHT ? 1f : -1f;
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        // 화면 아래에서 올라와 팔뚝이 화면 가로로 눕도록 화면 축으로 돌림 (나머지는 바닐라 맨손 자세와 같음)
        ps.mulPose(Axis.ZP.rotationDegrees(f * 38f * a));
        ps.translate(f * (0.64f - 0.10f * a), -0.6f - 0.7f * (1f - a) + 0.02f * a, -0.72f);
        ps.mulPose(Axis.YP.rotationDegrees(f * 45f));
        ps.mulPose(Axis.XP.rotationDegrees(-12f * a)); // 손목 쪽을 살짝 위로
        ps.translate(f * -1.0f, 3.6f, 3.5f);
        ps.mulPose(Axis.ZP.rotationDegrees(f * 120f));
        ps.mulPose(Axis.XP.rotationDegrees(200f));
        ps.mulPose(Axis.YP.rotationDegrees(f * -135f));
        ps.translate(f * 5.6f, 0f, 0f);
        if (mc.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer r) {
            if (arm == HumanoidArm.RIGHT) r.renderRightHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
            else r.renderLeftHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
        }
        ps.popPose();
    }

    /**
     * 1인칭 꽂기 모션(팔뚝): 0~30% 다른 팔이 올라옴 → 20~60% 주사기를 팔뚝 위로 가져가며 바늘을 팔 쪽으로 기울임
     * → 60~72% 찌름 → 72~100% 누름대를 누르는 동안 살짝 더 밀어 넣음. 안 쓸 때는 바닐라.
     * 3인칭은 두 팔을 앞으로(쇠뇌 장전 자세).
     */
    static final class InjectMotion implements IClientItemExtensions {
        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
            if (!player.isUsingItem() || player.getUseItem() != stack) return false; // 안 쓸 때는 바닐라(휘두르기 포함)
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            float prog = useProgress(player, stack, pt);
            float move = ease(seg(prog, 0.2f, 0.6f));
            float jab = ease(seg(prog, 0.6f, 0.72f));
            float press = seg(prog, 0.72f, 1f);
            pose.translate(side * 0.56f, -0.52f, -0.72f);
            // 팔뚝 위로 이동
            pose.translate(-side * 0.50f * move, 0.06f * move, 0.02f * move);
            // 바늘을 팔 쪽(화면 가운데 아래)으로 기울임
            pose.mulPose(Axis.ZP.rotationDegrees(side * 55f * move));
            pose.mulPose(Axis.XP.rotationDegrees(-20f * move));
            // 찌르기 + 누르는 동안 조금 더
            float d = 0.10f * jab + 0.02f * press;
            // 바늘 방향(모델 표시 회전 [-20,-10,40] 뒤 바늘 = 대략 (-0.64, 0.77))으로 밀기
            pose.translate(-side * 0.64f * d, 0.77f * d, -0.15f * d);
            if (press > 0) pose.translate(0f, (float) Math.sin(press * Math.PI * 6) * 0.003f, 0f); // 손 떨림 조금
            return true;
        }

        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity e, InteractionHand hand, ItemStack stack) {
            return e.isUsingItem() && e.getUseItem() == stack ? HumanoidModel.ArmPose.CROSSBOW_CHARGE : null;
        }
    }
}
