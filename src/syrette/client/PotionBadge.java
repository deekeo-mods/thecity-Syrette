package syrette.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * 0.9.1(D 12-05): 포션 주사기 칸 그림 왼쪽 위에 그 포션의 원래 버프 아이콘(마시면 화면에 뜨는 효과 아이콘) +
 * 그 아래에 살짝 겹쳐서 우리 그림체 포션 병(포션 색) → "힘 포션 주사기구나"가 한눈에 보이게.
 * 그림은 게임(바닐라·그 효과를 만든 모드)이 가진 아이콘을 그 자리에서 그려 쓰는 것(파일을 복사하지 않음).
 */
public final class PotionBadge {
    private PotionBadge() {}
    private static final net.minecraft.resources.ResourceLocation LIQUID = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("syrette", "textures/item/mini_bottle_liquid.png");
    private static final net.minecraft.resources.ResourceLocation GLASS = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("syrette", "textures/item/mini_bottle_glass.png");

    public static void draw(GuiGraphics g, ItemStack s, int x, int y) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc == null || !pc.hasEffects()) return;
        Holder<MobEffect> effect = null;
        for (MobEffectInstance i : pc.getAllEffects()) { effect = i.getEffect(); break; }
        if (effect == null) return;
        Minecraft mc = Minecraft.getInstance();
        var pose = g.pose();
        pose.pushPose();
        pose.translate(0, 0, 200); // 개수 글자와 같은 높이 — 설명칸(툴팁, 400)보다 아래
        // 1) 버프 아이콘 8×8, 바탕 없이
        TextureAtlasSprite sp = mc.getMobEffectTextures().get(effect);
        g.blit(x - 1, y - 1, 0, 8, 8, sp);
        // 2) 우리 그림체 작은 포션 병 7×7(포션 색으로 칠한 약 + 유리·마개), 아이콘 오른쪽 아래에 살짝 겹치게
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        int c = pc.getColor();
        g.setColor(((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f, 1f);
        g.blit(LIQUID, x + 3, y + 3, 7, 7, 0, 0, 64, 64, 64, 64);
        g.setColor(1f, 1f, 1f, 1f);
        g.blit(GLASS, x + 3, y + 3, 7, 7, 0, 0, 64, 64, 64, 64);
        pose.popPose();
    }
}
