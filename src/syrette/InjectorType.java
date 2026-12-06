package syrette;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * 주사기 종류 정의. 효과는 apply(...) 한 곳에 모음. 설명칸 숫자는 InjectorInfo가 같은 값으로 만듦.
 * 수치는 전부 임시(5단계 밸런스에서 정함). mult = 내성 때문에 줄어든 효과 배율(1.0 = 그대로).
 *
 * 0.9.1(D 12-05): 팩의 옛 More Potion Effects 포션 14종을 정식 주사기로 통합(효과 = 그 모드의 효과 id를 가리킴).
 * 필요한 모드(requiredMod)가 없으면 그 주사기는 창작 탭·JEI에 안 보이고, 제작법도 안 생기고, 써도 안 놓아짐.
 */
public enum InjectorType {
    //  id                    티어 계열      사용  색(액체)  위험   필요 모드             바깥 효과 id                              시간(틱)  단계
    FIRST_AID("first_aid",          2, "heal",   6, 0xD83A3A, false, null, null, 0, 0),
    ANTIDOTE("antidote",            2, "detox",  16, 0x5BC85B, false, null, null, 0, 0),
    VACCINE("vaccine",              2, "detox",  16, 0xE8E070, false, "hordes", null, 0, 0),
    ENDURANCE("endurance",          2, "stim",   16, 0xE0A040, false, null, null, 0, 0),
    PAINKILLER("painkiller",        3, "pain",   20, 0xB0B0D8, false, null, null, 0, 0),
    STIMULANT("stimulant",          3, "stim",   20, 0x40B8F0, false, null, null, 0, 0),
    CLEANSE("cleanse",              3, "detox",  20, 0x70F0D8, false, null, null, 0, 0),
    MANA("mana",                    3, "mana",   20, 0x6A5CF0, false, "irons_spellbooks", null, 0, 0),
    COMBAT("combat",                4, "heal",   24, 0xB01C2C, false, null, null, 0, 0),
    STRONG_STIMULANT("strong_stimulant", 4, "stim", 24, 0x2060F0, false, null, null, 0, 0),
    BERSERK("berserk",              4, "risk",   24, 0xF05020, true, null, null, 0, 0),
    FOCUS("focus",                  4, "risk",   24, 0xC040E0, true, null, null, 0, 0),
    REGEN("regen",                  5, "heal",   28, 0xF070B0, false, null, null, 0, 0),
    // ---- 0.9.1: 포션 통합 14종 (색 = 옛 포션 색, 너무 옅거나 다른 주사기와 겹치는 7개는 같은 계통으로 진하게)
    HEMOSTATIC("hemostatic",        2, "heal",   16, 0xC2185B, false, "more_potion_effects", "more_potion_effects:bleeding_immunity", 20 * 180, 0),
    LIGHT_LOAD("light_load",        2, "boost",  16, 0xF5B041, false, "more_potion_effects", "more_potion_effects:lightly_loaded", 20 * 180, 0),
    CLIMBING("climbing",            2, "special", 16, 0x229954, false, "more_potion_effects", "more_potion_effects:climbing", 20 * 120, 0),
    WARMING("warming",              2, null,     16, 0xE67E22, false, "cold_sweat", "cold_sweat:warmth", 20 * 300, 9),
    COOLING("cooling",              2, null,     16, 0x3498DB, false, "cold_sweat", "cold_sweat:frigidness", 20 * 300, 9),
    HEART_TONIC("heart_tonic",      3, "heal",   20, 0xE74C3C, false, null, null, 0, 0), // 0.9.1(D 12-06): 자체 효과, 12분
    SHIELD("shield",                3, "heal",   20, 0xF4D03F, false, null, null, 0, 0),  // 0.9.1(D 12-06): 자체 효과(바닐라 흡수)
    EVASION("evasion",              3, "boost",  20, 0x5CF0A0, false, "more_potion_effects", "more_potion_effects:evasion", 20 * 90, 0),
    CALMING("calming",              3, "pain",   20, 0x6FB7FF, false, "more_potion_effects", "more_potion_effects:calming", 20 * 180, 0),
    STEALTH("stealth",              3, "special", 20, 0x34495E, false, "more_potion_effects", "more_potion_effects:veiled_presence", 20 * 60, 0),
    BRUTE_FORCE("brute_force",      3, "boost",  20, 0xA04000, false, "more_potion_effects", "more_potion_effects:huge_force", 20 * 180, 0),
    MARKSMAN("marksman",            3, "boost",  20, 0xA569BD, false, "more_potion_effects", "more_potion_effects:accurate", 20 * 180, 0),
    HEAVY_ARMOR("heavy_armor",      4, "boost",  24, 0x5D6D7E, false, "more_potion_effects", "more_potion_effects:heavy_armor", 20 * 180, 0),
    // 0.9.1(D 12-06): 바닐라·자체 효과 새 주사기 (다른 모드 필요 없음)
    MINING("mining",                2, "boost",  16, 0xE6C229, false, null, null, 0, 0),
    STRONG_MINING("strong_mining",  3, "boost",  20, 0xF0A500, false, null, null, 0, 0),
    RESISTANCE("resistance",        4, "boost",  24, 0x8E44AD, false, null, null, 0, 0),
    XP_BOOST("xp_boost",            3, "special", 20, 0x7ED957, false, null, null, 0, 0),
    STRONG_XP_BOOST("strong_xp_boost", 4, "special", 24, 0x3CC46E, false, null, null, 0, 0),
    CONDUIT("conduit",              3, "special", 20, 0x1DA1A8, false, null, null, 0, 0),
    DOLPHIN("dolphin",              2, "special", 16, 0x5DADE2, false, null, null, 0, 0),
    LUCK("luck",                    3, "special", 20, 0x59C135, false, null, null, 0, 0); // D 12-06: 바닐라 행운(포션은 크리에이티브 전용이라 정식 주사기로)

    public final String id;
    public final int tier;
    /** 내성 계열(같은 계열끼리 내성이 쌓임). null = 내성 없음(내한·내열) */
    public final String family;
    public final int useTicks;
    public final int color;
    public final boolean highRisk;
    /** 이 모드가 있어야 켜짐(null = 항상) */
    public final String requiredMod;
    /** 다른 모드의 효과 id(포션 통합 주사기), 시간(틱), 단계(0 = I) */
    public final String externalEffect;
    public final int externalTicks;
    public final int externalAmp;

    InjectorType(String id, int tier, String family, int useTicks, int color, boolean highRisk,
                 String requiredMod, String externalEffect, int externalTicks, int externalAmp) {
        this.id = id; this.tier = tier; this.family = family; this.useTicks = useTicks; this.color = color; this.highRisk = highRisk;
        this.requiredMod = requiredMod; this.externalEffect = externalEffect; this.externalTicks = externalTicks; this.externalAmp = externalAmp;
    }

    public String itemId() { return id + "_injector"; }

    /** D 12-06: 지구력은 Farmer's Delight가 없으면 '포만 주사'로 바뀜 */
    public boolean satietyMode() { return this == ENDURANCE && !net.neoforged.fml.ModList.get().isLoaded("farmersdelight"); }

    /** 옛 포션에서 온 주사기(약 색 = 포션 색 그대로, 덜 바꿈) */
    public boolean fromPotion() { return externalEffect != null; }

    /** 필요한 모드가 있고, 바깥 효과도 실제로 있으면 true */
    public boolean available() {
        if (requiredMod != null && !ModList.get().isLoaded(requiredMod)) return false;
        return externalEffect == null || external() != null;
    }

    /** 바깥 효과(없으면 null) */
    public Holder<MobEffect> external() {
        if (externalEffect == null) return null;
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, ResourceLocation.parse(externalEffect)))
                .map(h -> (Holder<MobEffect>) h).orElse(null);
    }

    public static InjectorType byItemId(String path) {
        for (InjectorType t : values()) if (t.itemId().equals(path)) return t;
        return null;
    }

    // ---- 숫자(설명칸과 같이 씀)
    static final float FIRST_AID_HEAL = 6, COMBAT_HEAL = 10, REGEN_HEAL = 8;
    static final int VACCINE_T = 20 * 60 * 5, ENDURANCE_T = 20 * 60 * 3, PAINKILLER_T = 20 * 45, STIMULANT_T = 20 * 30,
            MANA_T = 20 * 20, COMBAT_RES_T = 20 * 10, STRONG_STIM_T = 20 * 40, BERSERK_T = 20 * 20, FOCUS_T = 20 * 30, REGEN_T = 20 * 60,
            HEART_TONIC_T = 20 * 60 * 12, SHIELD_T = 20 * 120, MINING_T = 20 * 60 * 8, RESISTANCE_T = 20 * 60 * 5, XP_T = 20 * 60 * 8,
            WATER_T = 20 * 60 * 8, SATIETY_T = 20; // 포화 I 20틱 = 배고픔 20칸 꽉

    /** 효과 적용. 서버에서만 부름 */
    public void apply(ServerPlayer p, double mult) {
        if (externalEffect != null) {
            Holder<MobEffect> h = external();
            if (h != null) add(p, h, externalTicks, externalAmp, mult);
            return;
        }
        switch (this) {
            case FIRST_AID -> {
                p.heal((float) (FIRST_AID_HEAL * mult));
                Effects.removeMatching(p, Cfg.bleedKeywords(), false);
            }
            case ANTIDOTE -> {
                p.removeEffect(MobEffects.POISON);
                p.removeEffect(MobEffects.HUNGER);
                Effects.removeMatching(p, Cfg.poisonKeywords(), false);
            }
            case VACCINE -> {
                // D 12-06: 우리 '면역' 효과는 안 줌(The Hordes 면역만). 바이러스 등은 정화 주사로
                Holder<MobEffect> hi = Effects.byId("hordes:immunity"); // 0.9.1(D 12-06): 팩 백신(LR 소모품)을 Syrette로 — The Hordes 감염 면역도 같이
                if (hi != null) add(p, hi, VACCINE_T, 0, mult);
            }
            case ENDURANCE -> {
                Holder<MobEffect> n = Effects.nourishment();
                if (n != null) add(p, n, ENDURANCE_T, 0, mult);   // 0.9.1: 배고픔은 Farmer's Delight 영양 만점 버프로
                else p.addEffect(new MobEffectInstance(MobEffects.SATURATION, SATIETY_T, 0)); // D 12-06: 없으면 '포만 주사' — 배고픔을 바로 채움
                if (Effects.thirstOn()) add(p, ModEffects.ENDURANCE, ENDURANCE_T, 0, mult); // D 12-06: 이 효과 = 갈증 억제(Thirst Was Reclaimed 있을 때만)
            }
            case PAINKILLER -> add(p, ModEffects.PAINKILLER, PAINKILLER_T, 0, mult);
            case STIMULANT -> add(p, ModEffects.STIMULANT, STIMULANT_T, 0, mult);
            case CLEANSE -> {
                Effects.removeMatching(p, Cfg.infectionKeywords(), true);
                Effects.removeAllHarmful(p);
            }
            case MANA -> add(p, ModEffects.MANA_SURGE, MANA_T, 0, mult);
            case COMBAT -> {
                p.heal((float) (COMBAT_HEAL * mult));
                Effects.removeMatching(p, Cfg.bleedKeywords(), false);
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, scaled(COMBAT_RES_T, mult), 0));
            }
            case STRONG_STIMULANT -> add(p, ModEffects.STIMULANT, STRONG_STIM_T, 1, mult);
            case BERSERK -> add(p, ModEffects.BERSERK, BERSERK_T, 0, mult);
            case FOCUS -> add(p, ModEffects.FOCUS, FOCUS_T, 0, mult);
            case REGEN -> {
                p.heal((float) (REGEN_HEAL * mult));
                p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, scaled(REGEN_T, mult), 1));
            }
            case HEART_TONIC -> add(p, ModEffects.HEART_TONIC, HEART_TONIC_T, 0, mult);
            case SHIELD -> { add(p, ModEffects.BARRIER, SHIELD_T, 0, mult); Effects.barrierFill(p); }
            case CONDUIT -> p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, scaled(WATER_T, mult), 0));
            case LUCK -> p.addEffect(new MobEffectInstance(MobEffects.LUCK, scaled(WATER_T, mult), 0));
            case DOLPHIN -> p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, scaled(WATER_T, mult), 0));
            case MINING -> p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, scaled(MINING_T, mult), 0));
            case STRONG_MINING -> p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, scaled(MINING_T, mult), 1));
            case RESISTANCE -> p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, scaled(RESISTANCE_T, mult), 1));
            case XP_BOOST -> add(p, ModEffects.XP_BOOST, XP_T, 0, mult);
            case STRONG_XP_BOOST -> add(p, ModEffects.XP_BOOST, XP_T, 1, mult);
            default -> {}
        }
    }

    static int scaled(int ticks, double mult) { return Math.max(20, (int) Math.round(ticks * mult)); }

    private static void add(ServerPlayer p, Holder<MobEffect> e, int ticks, int amp, double mult) {
        p.addEffect(new MobEffectInstance(e, scaled(ticks, mult), amp));
    }

    /** 이 티어인 종류들 (태그 만들 때 씀) */
    public static List<InjectorType> ofTier(int tier) {
        List<InjectorType> l = new ArrayList<>();
        for (InjectorType t : values()) if (t.tier == tier) l.add(t);
        return l;
    }
}
