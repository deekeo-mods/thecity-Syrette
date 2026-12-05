package syrette.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * 0.9.1(D 12-05): 포션 주사기 칸 그림 왼쪽 위에 그 포션의 원래 버프 아이콘(마시면 화면에 뜨는 효과 아이콘) +
 * 그 아래에 살짝 겹쳐서 같은 포션 병 → "힘 포션 주사기구나"가 한눈에 보이게.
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
        // 1) 버프 아이콘(9×9) — 뒤에 어두운 바탕을 살짝
        pose.pushPose();
        pose.translate(0, 0, 220);
        g.fill(x - 1, y - 1, x + 9, y + 9, 0x70000000);
        TextureAtlasSprite sp = mc.getMobEffectTextures().get(effect);
        g.blit(x - 1, y - 1, 0, 10, 10, sp);
        pose.popPose();
        // 2) 같은 포션 병(약 8×8), 버프 아이콘 아래쪽에 살짝 겹치게
        ItemStack bottle = new ItemStack(Items.POTION);
        bottle.set(DataComponents.POTION_CONTENTS, pc);
        pose.pushPose();
        pose.translate(x + 2, y + 5, 230);
        pose.scale(0.5f, 0.5f, 0.5f);
        g.renderItem(bottle, 0, 0);
        pose.popPose();
    }
}
