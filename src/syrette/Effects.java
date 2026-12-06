package syrette;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.*;

/**
 * 효과 중 속성만으로 안 되는 것들(이벤트로 처리) + 효과 지우기 도우미.
 * 진통제: 받는 피해 ×0.8 / 집중: 내가 쏜 투사체(총알 포함) 피해 ×1.2 / 면역(백신): 감염 계열 효과가 안 걸림
 * 지구력: 배고픔 소모(exhaustion) 절반 / 마나 주사: Iron's Spells 마나 회복 속성 +300% (그 모드가 있을 때만)
 */
public final class Effects {
    private static final Map<UUID, Float> LAST_EXHAUSTION = new HashMap<>();
    private static final ResourceLocation MANA_MOD = ResourceLocation.fromNamespaceAndPath(Syrette.ID, "mana_surge");
    private static final ResourceLocation MANA_REGEN = ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "mana_regen");

    private Effects() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, Effects::onDamage);
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Applicable.class, Effects::onApplicable);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, Effects::onTick);
        NeoForge.EVENT_BUS.addListener(LivingHealEvent.class, Effects::onHeal);
        NeoForge.EVENT_BUS.addListener(PlayerXpEvent.XpChange.class, Effects::onXp);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> LAST_EXHAUSTION.remove(e.getEntity().getUUID()));
    }

    static String keyOf(Holder<MobEffect> h) {
        ResourceLocation k = BuiltInRegistries.MOB_EFFECT.getKey(h.value());
        return k == null ? "" : k.toString().toLowerCase(Locale.ROOT);
    }

    static boolean matches(Holder<MobEffect> h, List<String> keywords) {
        String k = keyOf(h);
        for (String w : keywords) if (k.contains(w)) return true;
        return false;
    }

    /** 이름에 키워드가 들어간 효과 지우기. 지운 개수 */
    public static int removeMatching(LivingEntity e, List<String> keywords, boolean anyCategory) {
        int n = 0;
        for (MobEffectInstance i : new ArrayList<>(e.getActiveEffects())) {
            if (!matches(i.getEffect(), keywords)) continue;
            if (!anyCategory && i.getEffect().value().getCategory() == MobEffectCategory.BENEFICIAL) continue;
            if (e.removeEffect(i.getEffect())) { n++; Log.debug("효과 지움 " + keyOf(i.getEffect())); }
        }
        return n;
    }

    public static int removeAllHarmful(LivingEntity e) {
        int n = 0;
        for (MobEffectInstance i : new ArrayList<>(e.getActiveEffects())) {
            if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && e.removeEffect(i.getEffect())) n++;
        }
        return n;
    }

    private static void onDamage(LivingIncomingDamageEvent e) {
        LivingEntity t = e.getEntity();
        float before = e.getAmount();
        if (t.hasEffect(ModEffects.PAINKILLER)) e.setAmount(e.getAmount() * 0.8f);
        if (e.getSource().getEntity() instanceof LivingEntity a && a.hasEffect(ModEffects.FOCUS)
                && e.getSource().getDirectEntity() != null && e.getSource().getDirectEntity() != a) {
            e.setAmount(e.getAmount() * 1.2f);
        }
        if (before != e.getAmount()) Log.debug("피해 " + before + " → " + e.getAmount() + " (" + t.getName().getString() + ")");
    }

    // ---- 0.9.1(D 12-06): 강심·보호막·경험치 증폭 (More Potion Effects·Apothic 없이 직접)
    public static final float HEART_TONIC_BONUS = 0.25f;   // 받는 회복량 +25%
    public static final float BARRIER_AMOUNT = 4f;         // 노란 하트 2개
    public static final int BARRIER_INTERVAL = 100;        // 5초
    public static final float XP_BONUS = 0.5f;             // 단계마다 +50%

    private static void onHeal(LivingHealEvent e) {
        if (e.getEntity().hasEffect(ModEffects.HEART_TONIC)) e.setAmount(e.getAmount() * (1f + HEART_TONIC_BONUS));
    }

    private static void onXp(PlayerXpEvent.XpChange e) {
        if (e.getAmount() <= 0) return;
        MobEffectInstance i = e.getEntity().getEffect(ModEffects.XP_BOOST);
        if (i == null) return;
        double v = e.getAmount() * (1.0 + XP_BONUS * (i.getAmplifier() + 1));
        int n = (int) Math.floor(v);
        if (e.getEntity().getRandom().nextDouble() < v - n) n++; // 작은 구슬(1)도 기대값대로 늘게
        e.setAmount(n);
    }

    /** 보호막: 흡수가 덜 차 있으면 채움 */
    public static void barrierFill(Player p) {
        if (p.getAbsorptionAmount() < BARRIER_AMOUNT) p.setAbsorptionAmount(BARRIER_AMOUNT);
    }

    private static void onApplicable(MobEffectEvent.Applicable e) {
        if (!e.getEntity().hasEffect(ModEffects.IMMUNIZED)) return;
        Holder<MobEffect> h = e.getEffectInstance().getEffect();
        if (matches(h, Cfg.infectionKeywords())) {
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            Log.debug("면역: " + keyOf(h) + " 막음");
        }
    }

    private static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        // 0.9.1 지구력: 배고픔 안 닳음. Farmer's Delight가 있으면 그 '영양 만점'(nourishment) 버프가 맡고(주사 때 같이 줌),
        // 없으면 여기서 같은 규칙으로 막음 — 이번 틱에 늘어난 exhaustion을 되돌림(포화로 체력이 차는 중이면 그건 그대로 닳음)
        FoodData fd = p.getFoodData();
        float cur = fd.getExhaustionLevel();
        Float last = LAST_EXHAUSTION.get(p.getUUID());
        if (p.hasEffect(ModEffects.ENDURANCE) && last != null && cur > last && nourishment() == null
                && !(p.getHealth() < p.getMaxHealth() && fd.getSaturationLevel() > 0f)) {
            cur = last;
            fd.setExhaustion(cur);
        }
        LAST_EXHAUSTION.put(p.getUUID(), cur);
        thirst(p);
        if (p.tickCount % 10 == 0) { manaSurge(p); gunsmith(p); }
        if (p.tickCount % 20 == 0) bodyTemp(p);
        if (p.tickCount % BARRIER_INTERVAL == 0 && p.hasEffect(ModEffects.BARRIER)) barrierFill(p);
    }

    // ---- 0.9.1(D 12-06: 내한 주사를 맞아도 체온이 안 오름): Cold Sweat 따뜻함/시원함은 '바깥 온도'만 편하게 당겨서
    // 몸 온도(CORE)가 늦게·약하게 바뀜 → 우리 주사기(단계 X = amp 9 이상)로 걸린 동안은 1초마다 몸 온도를 정상(0) 쪽으로 직접 당김.
    // Cold Sweat를 컴파일에 안 넣으려고 리플렉션. 실패하면 끔.
    public static final double BODY_PULL = 0.25; // 1초마다 정상과의 차이의 25%
    private static Object csTemp; // Boolean.FALSE = 못 씀
    private static java.lang.reflect.Method csGet, csSet;
    private static Object csCore;

    private static void bodyTemp(ServerPlayer p) {
        if (csTemp == Boolean.FALSE) return;
        boolean warm = strong(p, "warmth"), cool = strong(p, "frigidness");
        if (!warm && !cool) return;
        try {
            if (csTemp == null) {
                csTemp = Boolean.FALSE;
                Class<?> t = Class.forName("com.momosoftworks.coldsweat.api.util.Temperature");
                Class<?> tr = Class.forName("com.momosoftworks.coldsweat.api.util.Temperature$Trait");
                csCore = tr.getField("CORE").get(null);
                csGet = t.getMethod("get", net.minecraft.world.entity.LivingEntity.class, tr);
                csSet = t.getMethod("set", net.minecraft.world.entity.LivingEntity.class, tr, double.class);
                csTemp = t;
            }
            double core = (Double) csGet.invoke(null, p, csCore);
            if ((warm && core < 0) || (cool && core > 0)) csSet.invoke(null, p, csCore, core * (1 - BODY_PULL));
        } catch (Throwable e) {
            csTemp = Boolean.FALSE;
            Log.error("Cold Sweat 몸 온도 연동 실패 → 끔: " + e);
        }
    }

    private static boolean strong(ServerPlayer p, String path) {
        var h = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, ResourceLocation.fromNamespaceAndPath("cold_sweat", path)));
        if (h.isEmpty()) return false;
        MobEffectInstance i = p.getEffect(h.get());
        return i != null && i.getAmplifier() >= 9;
    }

    /** 효과 id로 찾기(없으면 null) */
    public static Holder<MobEffect> byId(String id) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, ResourceLocation.parse(id)))
                .map(h -> (Holder<MobEffect>) h).orElse(null);
    }

    /** Farmer's Delight '영양 만점'(farmersdelight:nourishment) — 없으면 null */
    public static Holder<MobEffect> nourishment() {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT,
                ResourceLocation.fromNamespaceAndPath("farmersdelight", "nourishment"))).map(h -> (Holder<MobEffect>) h).orElse(null);
    }

    // ---- 0.9.1: 지구력 → 갈증(Thirst Was Reclaimed)도 절반. 그 모드를 컴파일에 안 넣으려고 리플렉션으로 씀
    private static final Map<java.util.UUID, Float> LAST_THIRST = new HashMap<>();
    private static Object thirstType; // AttachmentType (없으면 Boolean.FALSE)
    private static java.lang.reflect.Method getEx, setEx;

    private static void thirst(ServerPlayer p) {
        if (thirstType == Boolean.FALSE || !Cfg.bool("endurance_thirst")) return;
        try {
            if (thirstType == null) {
                thirstType = Boolean.FALSE;
                if (!net.neoforged.fml.ModList.get().isLoaded("thirst")) return;
                Object t = net.neoforged.neoforge.registries.NeoForgeRegistries.ATTACHMENT_TYPES.get(ResourceLocation.fromNamespaceAndPath("thirst", "player_thirst"));
                if (t == null) { Log.info("갈증 연동: thirst:player_thirst 없음 → 끔"); return; }
                thirstType = t;
                Log.info("갈증 연동 켬(지구력 = 갈증 안 닳음)");
            }
            @SuppressWarnings("unchecked")
            Object data = p.getData((net.neoforged.neoforge.attachment.AttachmentType<Object>) thirstType);
            if (data == null) return;
            if (getEx == null) {
                getEx = data.getClass().getMethod("getExhaustion");
                setEx = data.getClass().getMethod("setExhaustion", float.class);
            }
            float cur = (Float) getEx.invoke(data);
            Float last = LAST_THIRST.get(p.getUUID());
            if (p.hasEffect(ModEffects.ENDURANCE) && last != null && cur > last) {
                cur = last; // 0.9.1: 갈증도 안 닳음
                setEx.invoke(data, cur);
            }
            LAST_THIRST.put(p.getUUID(), cur);
        } catch (Throwable t) {
            thirstType = Boolean.FALSE;
            Log.error("갈증 연동 실패 → 끔: " + t);
        }
    }

    // ---- 0.9.1: TaCZ 총 — Gunsmith Lib 속성으로(그 모드가 없으면 아무것도 안 함)
    private static final ResourceLocation FOCUS_V = ResourceLocation.fromNamespaceAndPath(Syrette.ID, "focus_vert_recoil");
    private static final ResourceLocation FOCUS_H = ResourceLocation.fromNamespaceAndPath(Syrette.ID, "focus_horz_recoil");
    private static final ResourceLocation STIM_RELOAD = ResourceLocation.fromNamespaceAndPath(Syrette.ID, "advanced_stimulant_reload");

    private static void gunsmith(Player p) {
        boolean focus = p.hasEffect(ModEffects.FOCUS);
        MobEffectInstance st = p.getEffect(ModEffects.STIMULANT);
        boolean fast = st != null && st.getAmplifier() >= 1; // 고급 자극제 = 자극 2단계
        double r = -Math.abs(Cfg.num("focus_recoil_reduction"));
        attr(p, "vert_recoil", FOCUS_V, r, focus);
        attr(p, "horz_recoil", FOCUS_H, r, focus);
        attr(p, "reload_speed", STIM_RELOAD, Cfg.num("advanced_stimulant_reload_bonus"), fast);
    }

    private static void attr(Player p, String path, ResourceLocation id, double amount, boolean want) {
        Optional<Holder.Reference<Attribute>> h = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceKey.create(Registries.ATTRIBUTE, ResourceLocation.fromNamespaceAndPath("gunsmithlib", path)));
        if (h.isEmpty()) return;
        AttributeInstance ai = p.getAttribute(h.get());
        if (ai == null) return;
        AttributeModifier cur = ai.getModifier(id);
        if (want && amount != 0) {
            if (cur == null || cur.amount() != amount) {
                ai.removeModifier(id);
                ai.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        } else if (cur != null) ai.removeModifier(id);
    }

    /** 마나 주사: 효과가 있는 동안 irons_spellbooks:mana_regen 에 +300% 수정치 */
    private static void manaSurge(Player p) {
        Optional<Holder.Reference<Attribute>> h = BuiltInRegistries.ATTRIBUTE.getHolder(ResourceKey.create(Registries.ATTRIBUTE, MANA_REGEN));
        if (h.isEmpty()) return;
        AttributeInstance ai = p.getAttribute(h.get());
        if (ai == null) return;
        boolean want = p.hasEffect(ModEffects.MANA_SURGE);
        boolean has = ai.hasModifier(MANA_MOD);
        if (want && !has) ai.addTransientModifier(new AttributeModifier(MANA_MOD, 3.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        else if (!want && has) ai.removeModifier(MANA_MOD);
    }
}
