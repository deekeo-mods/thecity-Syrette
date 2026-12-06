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
 * (D 14:56: 겹치던 포션 병은 뺌, 버프 아이콘만) → "힘 포션 주사기구나"가 한눈에 보이게.
 * 그림은 게임(바닐라·그 효과를 만든 모드)이 가진 아이콘을 그 자리에서 그려 쓰는 것(파일을 복사하지 않음).
 */
public final class PotionBadge {
    private PotionBadge() {}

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
        // 효과 그림이 없는 모드 효과(예: Antivenom)는 보라·검정 깨진 그림이 나옴 → 그땐 안 그림(D 12-06)
        if (!sp.contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()))
            g.blit(x - 1, y - 1, 0, 8, 8, sp);
        pose.popPose();
    }
}
