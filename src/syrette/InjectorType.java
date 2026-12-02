package syrette;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.List;

/**
 * 주사기 13종의 정의. 효과는 apply(...) 한 곳에 모음.
 * 수치는 전부 임시(5단계 밸런스에서 정함). mult = 내성 때문에 줄어든 효과 배율(1.0 = 그대로).
 */
public enum InjectorType {
    //          id                 티어 계열     사용(틱) 색(액체)     위험
    FIRST_AID("first_aid",          2, "heal",   16, 0xD83A3A, false),
    ANTIDOTE("antidote",            2, "detox",  16, 0x5BC85B, false),
    VACCINE("vaccine",              2, "detox",  16, 0xE8E070, false),
    ENDURANCE("endurance",          2, "stim",   16, 0xE0A040, false),
    PAINKILLER("painkiller",        3, "pain",   20, 0xB0B0D8, false),
    STIMULANT("stimulant",          3, "stim",   20, 0x40B8F0, false),
    CLEANSE("cleanse",              3, "detox",  20, 0x70F0D8, false),
    MANA("mana",                    3, "mana",   20, 0x6A5CF0, false),
    COMBAT("combat",                4, "heal",   24, 0xB01C2C, false),
    STRONG_STIMULANT("strong_stimulant", 4, "stim", 24, 0x2060F0, false),
    BERSERK("berserk",              4, "risk",   24, 0xF05020, true),
    FOCUS("focus",                  4, "risk",   24, 0xC040E0, true),
    REGEN("regen",                  5, "heal",   28, 0xF070B0, false),
    // 0.6.7: D 요청 — 모드팩의 'Med Injector'(TaCZ 장비팩 cap:medkit) 수치 그대로: 사용 31틱, 쿨타임 50틱
    MED("med",                      3, "heal",   31, 0xE04848, false, 50);

    public final String id;
    public final int tier;
    /** 내성 계열(같은 계열끼리 내성이 쌓임) */
    public final String family;
    public final int useTicks;
    public final int color;
    public final boolean highRisk;
    /** 다 쓴 뒤 다시 쓸 수 있을 때까지(틱) */
    public final int cooldown;

    InjectorType(String id, int tier, String family, int useTicks, int color, boolean highRisk) {
        this(id, tier, family, useTicks, color, highRisk, 10);
    }

    InjectorType(String id, int tier, String family, int useTicks, int color, boolean highRisk, int cooldown) {
        this.id = id; this.tier = tier; this.family = family; this.useTicks = useTicks; this.color = color; this.highRisk = highRisk;
        this.cooldown = cooldown;
    }

    public String itemId() { return id + "_injector"; }

    public static InjectorType byItemId(String path) {
        for (InjectorType t : values()) if (t.itemId().equals(path)) return t;
        return null;
    }

    /** 효과 적용. 서버에서만 부름 */
    public void apply(ServerPlayer p, double mult) {
        switch (this) {
            case FIRST_AID -> {
                p.heal((float) (4 * mult));
                Effects.removeMatching(p, Cfg.bleedKeywords(), false);
            }
            case ANTIDOTE -> {
                p.removeEffect(MobEffects.POISON);
                p.removeEffect(MobEffects.HUNGER);
                Effects.removeMatching(p, Cfg.poisonKeywords(), false);
            }
            case VACCINE -> add(p, ModEffects.IMMUNIZED, 20 * 60 * 5, 0, mult);
            case ENDURANCE -> add(p, ModEffects.ENDURANCE, 20 * 60 * 3, 0, mult);
            case PAINKILLER -> add(p, ModEffects.PAINKILLER, 20 * 45, 0, mult);
            case STIMULANT -> add(p, ModEffects.STIMULANT, 20 * 30, 0, mult);
            case CLEANSE -> {
                Effects.removeMatching(p, Cfg.infectionKeywords(), true);
                Effects.removeAllHarmful(p);
            }
            case MANA -> add(p, ModEffects.MANA_SURGE, 20 * 20, 0, mult);
            case COMBAT -> {
                p.heal((float) (10 * mult));
                Effects.removeMatching(p, Cfg.bleedKeywords(), false);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, scaled(20 * 10, mult), 0));
            }
            case STRONG_STIMULANT -> add(p, ModEffects.STIMULANT, 20 * 40, 1, mult);
            case BERSERK -> add(p, ModEffects.BERSERK, 20 * 20, 0, mult);
            case FOCUS -> add(p, ModEffects.FOCUS, 20 * 30, 0, mult);
            case MED -> {   // 회복 10, 재생 I 5초, 저항 I 4초, 신속 II 9초
                p.heal((float) (10 * mult));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, scaled(100, mult), 0));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, scaled(80, mult), 0));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, scaled(180, mult), 1));
            }
            case REGEN -> {
                p.heal((float) (8 * mult));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, scaled(20 * 60, mult), 1));
            }
        }
    }

    private static int scaled(int ticks, double mult) { return Math.max(20, (int) Math.round(ticks * mult)); }

    private static void add(ServerPlayer p, Holder<MobEffect> e, int ticks, int amp, double mult) {
        p.addEffect(new MobEffectInstance(e, scaled(ticks, mult), amp));
    }

    /** 이 티어 이상인 종류들 (태그 만들 때 씀) */
    public static List<InjectorType> ofTier(int tier) {
        List<InjectorType> l = new ArrayList<>();
        for (InjectorType t : values()) if (t.tier == tier) l.add(t);
        return l;
    }

    @SuppressWarnings("unused")
    private static ResourceLocation keyOf(Holder<MobEffect> h) { return BuiltInRegistries.MOB_EFFECT.getKey(h.value()); }
}
