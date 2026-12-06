package syrette;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Syrette 상태 효과. 속성(이동 속도 등)으로 되는 것은 효과에 속성 수정치를 붙이고,
 * 나머지(받는 피해 ↓, 감염 막기, 배고픔 ↓, 마나, 조준)는 Effects의 이벤트에서 처리.
 * 효과 단계(amplifier)가 오르면 속성 수정치는 (단계+1)배.
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> REG = DeferredRegister.create(Registries.MOB_EFFECT, Syrette.ID);

    public static final DeferredHolder<MobEffect, MobEffect> PAINKILLER = REG.register("painkiller", () ->
            new Simple(MobEffectCategory.BENEFICIAL, 0xF0F0F0)
                    .addAttributeModifier(Attributes.KNOCKBACK_RESISTANCE, rl("painkiller_knockback"), 1.0, Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> STIMULANT = REG.register("stimulant", () ->
            new Simple(MobEffectCategory.BENEFICIAL, 0x40B8F0)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, rl("stimulant_speed"), 0.20, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, rl("stimulant_attack_speed"), 0.15, Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> BERSERK = REG.register("berserk", () ->
            new Simple(MobEffectCategory.NEUTRAL, 0xF05020)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, rl("berserk_damage"), 0.40, Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.ARMOR, rl("berserk_armor"), -0.50, Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> FOCUS = REG.register("focus", () -> new Simple(MobEffectCategory.NEUTRAL, 0xC040E0));
    public static final DeferredHolder<MobEffect, MobEffect> ENDURANCE = REG.register("endurance", () -> new Simple(MobEffectCategory.BENEFICIAL, 0xE0A040));
    public static final DeferredHolder<MobEffect, MobEffect> IMMUNIZED = REG.register("immunized", () -> new Simple(MobEffectCategory.BENEFICIAL, 0xE8E070));
    public static final DeferredHolder<MobEffect, MobEffect> MANA_SURGE = REG.register("mana_surge", () -> new Simple(MobEffectCategory.BENEFICIAL, 0x6A5CF0));

    // 0.9.1(D 12-06): More Potion Effects 없이 Syrette 자체 효과로
    /** 강심: 받는 회복량 +25% (Effects.onHeal) */
    public static final DeferredHolder<MobEffect, MobEffect> HEART_TONIC = REG.register("heart_tonic", () -> new Simple(MobEffectCategory.BENEFICIAL, 0xE74C3C));
    /** 보호막: 5초마다 노란 하트(흡수)를 2개까지 다시 채움 (Effects.onTick). 흡수 한도는 속성으로 4 올림 */
    public static final DeferredHolder<MobEffect, MobEffect> BARRIER = REG.register("barrier", () ->
            new Simple(MobEffectCategory.BENEFICIAL, 0xF4D03F)
                    .addAttributeModifier(Attributes.MAX_ABSORPTION, rl("barrier_max_absorption"), Effects.BARRIER_AMOUNT, Operation.ADD_VALUE));
    /** 경험치 증폭: 얻는 경험치 +50% × (단계+1) (Effects.onXp) */
    public static final DeferredHolder<MobEffect, MobEffect> XP_BOOST = REG.register("xp_boost", () -> new Simple(MobEffectCategory.BENEFICIAL, 0x7ED957));

    private ModEffects() {}

    static ResourceLocation rl(String p) { return ResourceLocation.fromNamespaceAndPath(Syrette.ID, p); }

    /** 생성자가 protected라 열어 주는 클래스 */
    public static class Simple extends MobEffect {
        public Simple(MobEffectCategory c, int color) { super(c, color); }
    }
}
