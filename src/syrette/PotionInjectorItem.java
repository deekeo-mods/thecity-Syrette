package syrette;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 포션 주사기: 빈 주사기 + 마시는 포션 병으로 만듦(PotionInjectorRecipe).
 * 바닐라 포션 성분(minecraft:potion_contents)을 그대로 담아서 효과 종류·시간이 병과 같음 → 어떤 포션 모드든 손볼 것 없음.
 * 내성은 쌓이지 않음(병을 마신 것과 같게).
 */
public class PotionInjectorItem extends Item {
    public PotionInjectorItem(Properties props) { super(props); }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        return InjectorItem.startUse(level, p, hand);
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return Inject.useTicks(e instanceof Player p ? p : null, s); }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.NONE; }
    @Override public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) { return InjectorItem.finish(s, level, e); }

    @Override
    public Component getName(ItemStack s) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc == null) return super.getName(s);
        return Component.translatable("item.syrette.potion_injector.of",
                Component.translatable(Potion.getName(pc.potion(), "item.minecraft.potion.effect.")));
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc != null) pc.addPotionTooltip(tip::add, 1.0f, ctx.tickRate());
    }

    /** 액체 색(그림 1번 층) */
    public static int liquidColor(ItemStack s) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        return pc == null ? 0xFF3F76E4 : (0xFF000000 | pc.getColor());
    }
}
