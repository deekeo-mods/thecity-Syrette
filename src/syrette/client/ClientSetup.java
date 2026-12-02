package syrette.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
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
        modBus.addListener(RegisterColorHandlersEvent.Item.class, e ->
                e.register((stack, layer) -> layer == 1 ? PotionInjectorItem.liquidColor(stack) : -1, ModItems.POTION_INJECTOR.get()));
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

    /**
     * 1인칭 꽂기 모션: 쓰기 시작하면 주사기를 몸(화면 가운데 아래) 쪽으로 돌려 가져오고(앞 60%),
     * 마지막 40%에 한 번 찌르는 움직임. 안 쓸 때는 바닐라 들기 자세.
     */
    static final class InjectMotion implements IClientItemExtensions {
        @Override
        public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack, float pt, float equip, float swing) {
            if (!player.isUsingItem() || player.getUseItem() != stack) return false; // 안 쓸 때는 바닐라(휘두르기 포함)
            int side = arm == HumanoidArm.RIGHT ? 1 : -1;
            pose.translate(side * 0.56f, -0.52f + equip * -0.6f, -0.72f);
            int dur = stack.getUseDuration(player);
            float used = dur - (player.getUseItemRemainingTicks() - pt + 1.0f);
            float prog = Mth.clamp(used / Math.max(1, dur), 0f, 1f);
            float a = ease(Math.min(1f, prog / 0.6f));
            pose.translate(-side * 0.30f * a, 0.10f * a, 0.15f * a);
            pose.mulPose(Axis.YP.rotationDegrees(side * 50f * a));
            pose.mulPose(Axis.ZP.rotationDegrees(side * -25f * a));
            if (prog > 0.6f) {
                float j = (prog - 0.6f) / 0.4f;
                float push = j < 0.35f ? j / 0.35f : 1f;
                pose.translate(side * -0.10f * push, -0.06f * push, 0.10f * push);
            }
            return true;
        }

        private static float ease(float t) { return t * t * (3 - 2 * t); }
    }
}
