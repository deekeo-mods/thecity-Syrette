package syrette;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 약 주사기(1회용). 우클릭 꾹 → 사용 시간이 끝나면 자기 자신에게 주사.
 * 1인칭 꽂는 모션은 client.ClientSetup의 손 변형(applyForgeHandTransform)이 그림.
 */
public class InjectorItem extends Item {
    public final InjectorType type;

    public InjectorItem(InjectorType type, Properties props) {
        super(props);
        this.type = type;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
        if (!type.available()) { // 0.9.1: 필요한 모드가 없으면 못 씀
            if (!level.isClientSide) p.displayClientMessage(Component.translatable("tooltip.syrette.needs_mod", type.requiredMod).withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(p.getItemInHand(hand));
        }
        return startUse(level, p, hand);
    }

    static InteractionResultHolder<ItemStack> startUse(Level level, Player p, InteractionHand hand) {
        if (CaseInjection.busy(p)) return InteractionResultHolder.fail(p.getItemInHand(hand));
        p.startUsingItem(hand);
        return InteractionResultHolder.consume(p.getItemInHand(hand));
    }

    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return Inject.useTicks(e instanceof Player p ? p : null, s); }
    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.NONE; }

    @Override
    public ItemStack finishUsingItem(ItemStack s, Level level, LivingEntity e) {
        return finish(s, level, e);
    }

    static ItemStack finish(ItemStack s, Level level, LivingEntity e) {
        if (!level.isClientSide && e instanceof ServerPlayer p) {
            if (Inject.perform(p, s, false)) {
                if (!p.getAbilities().instabuild) s.shrink(1);
                // 0.9.0: 남은 게 있으면 '주머니에서 하나 더 꺼내는' 시간 — 그동안 손에서 안 보이고(클라이언트) 못 씀
                int refill = (int) Math.round(Cfg.num("refill_seconds") * 20);
                p.getCooldowns().addCooldown(s.getItem(), !s.isEmpty() && refill > 0 ? refill : 10);
            }
        }
        return s;
    }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        tip.add(Component.translatable("tooltip.syrette.injector." + type.id).withStyle(ChatFormatting.GRAY));
        tip.addAll(InjectorInfo.lines(type)); // 0.9.1: 효과를 숫자로 자세히
        tip.add(Component.translatable("tooltip.syrette.tier", type.tier,
                        Component.translatable("tooltip.syrette.family." + (type.family == null ? "none" : type.family)))
                .withStyle(ChatFormatting.DARK_GRAY));
        tip.add(Component.translatable("tooltip.syrette.use_time", String.format("%.1f", type.useTicks / 20.0)).withStyle(ChatFormatting.DARK_GRAY));
        if (type.highRisk) tip.add(Component.translatable("tooltip.syrette.high_risk").withStyle(ChatFormatting.RED));
    }
}
