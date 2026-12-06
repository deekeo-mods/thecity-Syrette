package syrette;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.9.1(D 12-05): 주사기 설명칸 — 효과를 숫자로 자세히("반동 감소"가 아니라 "총 반동 -25%").
 * 숫자는 InjectorType·ModEffects·Effects·설정 파일과 같은 값을 씀. More Potion Effects 효과는 그 모드 설정값을 읽음(없으면 기본값).
 */
public final class InjectorInfo {
    private InjectorInfo() {}

    public static List<Component> lines(InjectorType t) {
        List<Component> l = new ArrayList<>();
        switch (t) {
            case FIRST_AID -> { l.add(fx("heal_now", n(InjectorType.FIRST_AID_HEAL), hearts(InjectorType.FIRST_AID_HEAL))); l.add(fx("remove_bleed")); }
            case ANTIDOTE -> { l.add(fx("remove_poison")); l.add(fx("remove_poison_like")); }
            case VACCINE -> {
                l.add(fx("vaccine", time(InjectorType.VACCINE_T)));
                if (ModList.get().isLoaded("hordes")) l.add(fx("hordes_immunity"));
            }
            case ENDURANCE -> {
                if (t.satietyMode()) l.add(fx("satiety"));
                else { l.add(fx("no_hunger", time(InjectorType.ENDURANCE_T))); l.add(sub("with_nourishment")); }
                if (ModList.get().isLoaded("thirst") && Cfg.bool("endurance_thirst")) l.add(fx("no_thirst"));
            }
            case PAINKILLER -> { l.add(fx("dmg_taken", time(InjectorType.PAINKILLER_T), "-20")); l.add(fx("knockback_res", "+100")); l.add(fx("no_shake_hurt")); }
            case STIMULANT -> { l.add(fx("move_speed", time(InjectorType.STIMULANT_T), "+20")); l.add(fx("attack_speed", "+15")); }
            case CLEANSE -> { l.add(fx("remove_infection")); l.add(fx("remove_harmful")); }
            case MANA -> l.add(fx("mana_regen", time(InjectorType.MANA_T), "+300"));
            case COMBAT -> {
                l.add(fx("heal_now", n(InjectorType.COMBAT_HEAL), hearts(InjectorType.COMBAT_HEAL)));
                l.add(fx("remove_bleed"));
                l.add(fx("resistance", time(InjectorType.COMBAT_RES_T), "I", "-20"));
            }
            case STRONG_STIMULANT -> {
                l.add(fx("move_speed", time(InjectorType.STRONG_STIM_T), "+40"));
                l.add(fx("attack_speed", "+30"));
                l.add(gun("reload_speed", pct(Cfg.num("advanced_stimulant_reload_bonus"), true)));
            }
            case BERSERK -> { l.add(fx("melee_dmg", time(InjectorType.BERSERK_T), "+40")); l.add(bad("armor_pct", "-50")); }
            case FOCUS -> {
                l.add(fx("projectile_dmg", time(InjectorType.FOCUS_T), "+20"));
                l.add(gun("recoil", pct(-Math.abs(Cfg.num("focus_recoil_reduction")), true)));
                l.add(bad("fov", "15"));
            }
            case REGEN -> { l.add(fx("heal_now", n(InjectorType.REGEN_HEAL), hearts(InjectorType.REGEN_HEAL))); l.add(fx("regen2", time(InjectorType.REGEN_T))); }
            // ---- 포션 통합 14종 (More Potion Effects·Cold Sweat 효과를 그 모드 규칙대로 설명)
            case HEMOSTATIC -> l.add(fx("bleed_immunity", time(t.externalTicks)));
            case LIGHT_LOAD -> { l.add(fx("move_speed", time(t.externalTicks), "+20")); l.add(bad("armor_flat", "-2", "-2")); }
            case CLIMBING -> l.add(fx("climbing", time(t.externalTicks)));
            case WARMING -> { l.add(fx("warming", time(t.externalTicks), n((t.externalAmp + 1) * 10f), roman(t.externalAmp))); l.add(fx("body_warm", n(Effects.BODY_PULL * 100))); }
            case COOLING -> { l.add(fx("cooling", time(t.externalTicks), n((t.externalAmp + 1) * 10f), roman(t.externalAmp))); l.add(fx("body_cool", n(Effects.BODY_PULL * 100))); }
            case HEART_TONIC -> l.add(fx("heal_received", time(InjectorType.HEART_TONIC_T), "+" + n(Effects.HEART_TONIC_BONUS * 100)));
            case SHIELD -> l.add(fx("asylum", time(InjectorType.SHIELD_T), n(Effects.BARRIER_INTERVAL / 20f), n(Effects.BARRIER_AMOUNT / 2)));
            case CONDUIT -> l.add(fx("conduit", time(InjectorType.WATER_T)));
            case DOLPHIN -> l.add(fx("dolphin", time(InjectorType.WATER_T)));
            case MINING -> l.add(fx("haste", time(InjectorType.MINING_T), "I"));
            case STRONG_MINING -> l.add(fx("haste", time(InjectorType.MINING_T), "II"));
            case RESISTANCE -> l.add(fx("resistance", time(InjectorType.RESISTANCE_T), "II", "-40"));
            case XP_BOOST -> l.add(fx("xp_boost", time(InjectorType.XP_T), "+" + n(Effects.XP_BONUS * 100)));
            case STRONG_XP_BOOST -> l.add(fx("xp_boost", time(InjectorType.XP_T), "+" + n(Effects.XP_BONUS * 200)));
            case EVASION -> l.add(fx("evasion", time(t.externalTicks), n(mpe("EVASION_PROBABILITY", 4.0))));
            case CALMING -> l.add(fx("calming", time(t.externalTicks)));
            case STEALTH -> l.add(fx("stealth", time(t.externalTicks)));
            case BRUTE_FORCE -> l.add(fx("melee_dmg", time(t.externalTicks), "+" + n(mpe("HUGE_FORCE_DAMAGE", 0.25) * 100)));
            case MARKSMAN -> l.add(fx("projectile_dmg", time(t.externalTicks), "+" + n(mpe("ACCURATE_DAMAGE", 0.25) * 100)));
            case HEAVY_ARMOR -> { l.add(fx("armor_flat_up", time(t.externalTicks), "+3", "+3")); l.add(bad("move_speed_down", "-20")); }
        }
        if (t.requiredMod != null && !t.available())
            l.add(Component.translatable("tooltip.syrette.needs_mod", t.requiredMod).withStyle(ChatFormatting.RED));
        return l;
    }

    // ---- 줄 만들기
    private static Component fx(String k, Object... a) { return Component.translatable("tooltip.syrette.fx." + k, a).withStyle(ChatFormatting.BLUE); }
    private static Component bad(String k, Object... a) { return Component.translatable("tooltip.syrette.fx." + k, a).withStyle(ChatFormatting.RED); }
    private static Component sub(String k, Object... a) { return Component.translatable("tooltip.syrette.fx." + k, a).withStyle(ChatFormatting.DARK_GRAY); }

    /** TaCZ + Gunsmith Lib가 있어야 되는 줄: 없으면 회색 + "(필요: ...)" */
    private static Component gun(String k, Object... a) {
        boolean ok = ModList.get().isLoaded("gunsmithlib");
        Component c = Component.translatable("tooltip.syrette.fx." + k, a);
        return ok ? c.copy().withStyle(ChatFormatting.BLUE)
                : Component.translatable("tooltip.syrette.fx.needs_gunsmith", c).withStyle(ChatFormatting.DARK_GRAY);
    }

    static Component time(int ticks) {
        int s = Math.round(ticks / 20f);
        if (s < 60) return Component.translatable("tooltip.syrette.time.s", s);
        if (s % 60 == 0) return Component.translatable("tooltip.syrette.time.m", s / 60);
        return Component.translatable("tooltip.syrette.time.ms", s / 60, s % 60);
    }

    static String n(double v) {
        return Math.abs(v - Math.rint(v)) < 1e-6 ? String.valueOf((long) Math.rint(v)) : String.format("%.1f", v);
    }

    static String hearts(float hp) { return n(hp / 2f); }

    static String pct(double frac, boolean sign) { String s = n(frac * 100); return sign && frac > 0 ? "+" + s : s; }

    static String roman(int amp) { String[] r = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"}; return amp >= 0 && amp < r.length ? r[amp] : String.valueOf(amp + 1); }

    /** More Potion Effects 설정값(없거나 못 읽으면 기본값) */
    static double mpe(String field, double def) {
        try {
            Class<?> c = Class.forName("com.yixi_xun.more_potion_effects.MPEConfig");
            Object v = c.getField(field).get(null);
            Object d = v.getClass().getMethod("get").invoke(v);
            return ((Number) d).doubleValue();
        } catch (Throwable e) {
            return def;
        }
    }
}
