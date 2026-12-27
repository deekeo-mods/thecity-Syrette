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
    /** Player Animator가 있나 / 지금 주사 중인가 / Blockbench 애니메이션을 틀었나(틀었으면 우리 1인칭 그리기는 끔) */
    private static final boolean PANIM = net.neoforged.fml.ModList.get().isLoaded("playeranimator");
    private static boolean panimOn, panimUsed;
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
        // 0.9.3(D 12-23): 새 주사기 모델 — 주사하는 동안에는 뚜껑 없는 모델(models/item/open/*)로 바뀜
        modBus.addListener(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent.class, e -> e.enqueueWork(() -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Syrette.ID, "injecting");
            net.minecraft.client.renderer.item.ClampedItemPropertyFunction f = (stack, level, who, seed) -> penOpen(stack, who) ? 1f : 0f;
            ModItems.INJECTORS.values().forEach(d -> net.minecraft.client.renderer.item.ItemProperties.register(d.get(), id, f));
            net.minecraft.client.renderer.item.ItemProperties.register(ModItems.POTION_INJECTOR.get(), id, f);
        }));
        // 0.9.1(D 12-05): 포션 주사기 = 칸 그림 왼쪽 위에 그 포션의 버프 아이콘 + 포션 병
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent.class, e ->
                e.register(ModItems.POTION_INJECTOR.get(), (g, font, stack, x, y) -> { PotionBadge.draw(g, stack, x, y); return true; }));
        modBus.addListener(RegisterColorHandlersEvent.Item.class, e -> {
            // 0.9.1(D 12-05): 포션 주사기(포션으로 만든 것)는 포션 색 그대로(채도·밝기 안 바꿈, 약 창 명암도 밝게). 정식 주사기 27종은 또렷하게(vivid)
            e.register((stack, layer) -> layer == 1 ? PotionInjectorItem.liquidColor(stack) : -1, ModItems.POTION_INJECTOR.get());
            ModItems.INJECTORS.forEach((t, d) -> e.register((stack, layer) -> layer == 1 ? vivid(t.color) : -1, d.get()));
        });
        modBus.addListener(RegisterMenuScreensEvent.class, e -> {
            e.register(CaseMenu.TYPE.get(), CaseScreen::new);
            e.register(syrette.bench.Bench.MENU.get(), BenchScreen::new); // 0.9.2 조제대
        });
        syrette.Effects.jumpHeld = p -> p == net.minecraft.client.Minecraft.getInstance().player
                && net.minecraft.client.Minecraft.getInstance().options.keyJump.isDown(); // 0.9.2 등반
        // 0.9.3: 총 모드처럼 손을 직접 그리는 모드보다 먼저(주사 중엔 우리가 그리고 취소)
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.HIGHEST, false, RenderHandEvent.class, ClientSetup::onRenderHand);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles.class, PenPlayer::camera);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut.class, e -> PenPlayer.reset());
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre.class, ClientSetup::swapPenIn);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.RenderPlayerEvent.Post.class, ClientSetup::swapPenOut);
        AnimPreview.init();
        if (PANIM) syrette.compat.PlayerAnimHook.init();
        modBus.addListener(net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent.class, e -> {
            e.registerReloadListener(new PenPlayer());
            if (PANIM) e.registerReloadListener((net.minecraft.server.packs.resources.ResourceManagerReloadListener) syrette.compat.PlayerAnimHook::reload);
        });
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
        // 0.9.3: 1인칭 주사 애니메이션 상태
        if (injecting(p)) PenPlayer.tick(p, p.getUseItem(), p.getUseItem().getUseDuration(p), p.getUseItemRemainingTicks(), false);
        else if (caseInjecting()) PenPlayer.tick(p, progIcon, progTotal, progLeft, true);
        else PenPlayer.tick(p, ItemStack.EMPTY, 0, 0, false);
        // 3인칭: Blockbench 주사 애니메이션(Player Animator 있을 때): 손 주사·케이스 주사 시작/끝에 맞춰 틀고 끔
        if (PANIM) {
            boolean now = injecting(p) || caseInjecting();
            if (now && !panimOn) {
                int dur = injecting(p) ? p.getUseItem().getUseDuration(p) : progTotal;
                panimOn = true;
                panimUsed = syrette.compat.PlayerAnimHook.start(p, dur);
            } else if (!now && panimOn) {
                panimOn = false;
                panimUsed = false;
                syrette.compat.PlayerAnimHook.stop(p);
            }
        }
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

    public static void onProgress(ItemStack icon, int total, int slot) {
        // 서버가 케이스에서 하나 빼는 건 주사가 끝난 뒤라 지금 내용 = 고를 때 내용
        if (!icon.isEmpty()) PenPlayer.openCase(CaseFinder.find(Minecraft.getInstance().player), slot);
        progIcon = icon;
        progTotal = total;
        progLeft = total;
    }

    private static void drawProgress(GuiGraphics g) {
        Minecraft mc0 = Minecraft.getInstance();
        if (mc0.player != null) {
            float pt = AnimPreview.progress(mc0.player.getMainHandItem());
            if (pt >= 0f) g.drawCenteredString(mc0.font, String.format("미리보기 t = %.2f", pt), g.guiWidth() / 2, g.guiHeight() - 72, 0xFFFFE070);
        }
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

    static float ease(float t) { return t * t * (3 - 2 * t); }

    private static boolean injecting(LocalPlayer p) {
        return p != null && p.isUsingItem() && p.getUsedItemHand() == InteractionHand.MAIN_HAND && Inject.isInjector(p.getUseItem());
    }

    /** 케이스 주사 중인가(서버가 보낸 진행) */
    /**
     * 0.9.0: 케이스 휠 주사 + Blockbench 애니메이션 — Player Animator는 '손에 실제로 든 물건'을 그려서 펜이 손에 없었음(D: 손은 안 보이고 펜만 떠다님).
     * 내 캐릭터를 그리는 동안에만 주손 물건을 고른 주사기로 잠깐 바꿨다가 그리기가 끝나면 바로 되돌림(서버엔 안 보냄, 화면에만).
     */
    private static ItemStack swapped;

    private static void swapPenIn(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getEntity() != mc.player || swapped != null) return;
        if (refillT(mc.player, e.getPartialTick()) >= 0f) { // 0.9.0: 꺼내는 중엔 3인칭 손에서도 안 보이게
            swapped = mc.player.getMainHandItem();
            mc.player.getInventory().items.set(mc.player.getInventory().selected, ItemStack.EMPTY);
            return;
        }
        if (!caseInjecting() || !panimUsed) return;
        swapped = mc.player.getMainHandItem();
        mc.player.getInventory().items.set(mc.player.getInventory().selected, progIcon);
    }

    private static void swapPenOut(net.neoforged.neoforge.client.event.RenderPlayerEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (swapped == null || e.getEntity() != mc.player) return;
        mc.player.getInventory().items.set(mc.player.getInventory().selected, swapped);
        swapped = null;
    }

    /**
     * 0.9.0: 주사 뒤 '주머니에서 하나 더 꺼내는' 중인가 — 손에 든 주사기에 쿨다운이 걸려 있으면(서버가 refill_seconds만큼 검).
     * 반환 = 진행 0~1(0 = 막 버림, 1 = 다 꺼냄), 아니면 -1. 바로 주사 중이면 -1.
     */
    static float refillT(net.minecraft.world.entity.player.Player p, float pt) {
        if (p == null || p.isUsingItem()) return -1f;
        ItemStack s = p.getMainHandItem();
        if (!Inject.isInjector(s)) return -1f;
        float c = p.getCooldowns().getCooldownPercent(s.getItem(), pt);
        return c > 0f ? 1f - c : -1f;
    }

    /** 꺼내는 동안의 팔 높이(바닐라 '바꿔 들기' 값, 0 = 제자리, 1 = 화면 아래로 내려감): 앞 15% 내리고, 숨겼다가, 뒤 25% 올림 */
    static float refillDrop(float t) {
        if (t < 0.15f) return ease(t / 0.15f);
        if (t > 0.75f) return ease((1f - t) / 0.25f);
        return 1f;
    }

    /** 이 주사기를 지금 놓는 중인가(뚜껑 없는 모델을 쓸 때). 케이스 휠 주사는 progIcon을 그대로 그리므로 같은 물건인지로 봄 */
    private static boolean penOpen(ItemStack stack, LivingEntity who) {
        if (who != null && who.isUsingItem() && who.getUseItem() == stack) return true;
        return stack == progIcon && caseInjecting() || who instanceof LocalPlayer && AnimPreview.progress(stack) >= 0f;
    }

    private static boolean caseInjecting() { return progLeft > 0 && progTotal > 0 && !progIcon.isEmpty(); }

    /** 1인칭: 주사 중(과 미리보기)이면 PenPlayer가 팔·주사기를 다 그림, 아니면 들고 있는 모습 */
    private static void onRenderHand(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        if (PenPlayer.render(e, p, AnimPreview.progress(p.getMainHandItem()))) return;
        idleHold(e, mc, p);
    }

    /** 3인칭: 주사 중엔 두 팔을 앞으로(쇠뇌 장전 자세) */
    static final class InjectMotion implements IClientItemExtensions {
        @Override
        public HumanoidModel.ArmPose getArmPose(LivingEntity e, InteractionHand hand, ItemStack stack) {
            return e.isUsingItem() && e.getUseItem() == stack ? HumanoidModel.ArmPose.CROSSBOW_CHARGE : null;
        }
    }

    /** 주사기·빈 주사기인가(케이스 빼고) */
    static boolean isPen(ItemStack s) {
        if (s.isEmpty()) return false;
        ResourceLocation k = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem());
        return Syrette.ID.equals(k.getNamespace()) && (k.getPath().endsWith("_injector") || k.getPath().equals("empty_syringe"));
    }

    /**
     * 0.6.4: 그냥 들고 있을 때 1인칭 — 바닐라 맨손 팔을 그리고, 그 손에 3인칭처럼 펜을 쥐어 줌.
     * 펜 위치 = 모델 Display "3인칭 오른손/왼손"(Blockbench에서 손과 같이 보이는 그 값).
     */
    private static void idleHold(RenderHandEvent e, Minecraft mc, LocalPlayer p) {
        ItemStack s = e.getItemStack();
        if (!isPen(s) || p.isInvisible()) return;
        if (!(mc.getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer r)) return;
        e.setCanceled(true);
        HumanoidArm arm = e.getHand() == InteractionHand.MAIN_HAND ? p.getMainArm() : p.getMainArm().getOpposite();
        float eq = e.getEquipProgress();
        if (e.getHand() == InteractionHand.MAIN_HAND) {
            float t = refillT(p, e.getPartialTick());
            if (t >= 0f) { eq = refillDrop(t); if (eq >= 0.999f) return; } // 0.9.0: 버리고 → 손 내림 → 꺼내 올림
        }
        heldArm(e.getPoseStack(), mc, p, r, arm, s, e, eq);
    }

    /** 바닐라 맨손 팔 + 그 손에 3인칭 자리로 펜(idleHold·0.9.0 주사 대체 모션 공용) */
    private static void heldArm(PoseStack ps, Minecraft mc, LocalPlayer p, PlayerRenderer r, HumanoidArm arm, ItemStack s, RenderHandEvent e, float eq) {
        float f = arm == HumanoidArm.RIGHT ? 1f : -1f;
        float sw = e.getSwingProgress();
        ps.pushPose();
        // 바닐라 ItemInHandRenderer.renderPlayerArm 그대로
        float sq = Mth.sqrt(sw);
        ps.translate(f * (-0.3f * Mth.sin(sq * (float) Math.PI) + 0.64000005f),
                0.4f * Mth.sin(sq * ((float) Math.PI * 2f)) - 0.6f + eq * -0.6f,
                -0.4f * Mth.sin(sw * (float) Math.PI) - 0.71999997f);
        ps.mulPose(Axis.YP.rotationDegrees(f * 45f));
        ps.mulPose(Axis.YP.rotationDegrees(f * Mth.sin(sq * (float) Math.PI) * 70f));
        ps.mulPose(Axis.ZP.rotationDegrees(f * Mth.sin(sw * sw * (float) Math.PI) * -20f));
        ps.translate(f * -1.0f, 3.6f, 3.5f);
        ps.mulPose(Axis.ZP.rotationDegrees(f * 120f));
        ps.mulPose(Axis.XP.rotationDegrees(200f));
        ps.mulPose(Axis.YP.rotationDegrees(f * -135f));
        ps.translate(f * 5.6f, 0f, 0f);
        if (arm == HumanoidArm.RIGHT) r.renderRightHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
        else r.renderLeftHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
        // 바닐라 ItemInHandLayer(3인칭 손에 든 물건)와 같은 자리
        r.getModel().translateToHand(arm, ps);
        ps.mulPose(Axis.XP.rotationDegrees(-90f));
        ps.mulPose(Axis.YP.rotationDegrees(180f));
        boolean left = arm == HumanoidArm.LEFT;
        ps.translate((left ? -1f : 1f) / 16f, 0.125f, -0.625f);
        mc.getItemRenderer().renderStatic(p, s, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                left, ps, e.getMultiBufferSource(), p.level(), e.getPackedLight(), OverlayTexture.NO_OVERLAY, p.getId());
        ps.popPose();
    }

    /** 아이콘 약 색을 또렷하게(0.6.3): 채도 ×1.35, 밝기 최소 0.85 */
    static int vivid(int rgb) {
        float[] h = java.awt.Color.RGBtoHSB((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, null);
        float sat = Math.min(1f, h[1] * 1.35f), bri = Math.max(0.85f, h[2]);
        return 0xFF000000 | (java.awt.Color.HSBtoRGB(h[0], sat, bri) & 0xFFFFFF);
    }
}
