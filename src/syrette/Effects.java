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
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent.class, Effects::onTarget);
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Pre.class, e -> climb(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Added.class, Effects::onAdded);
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
        if (e.getSource().getEntity() instanceof LivingEntity a && a.hasEffect(ModEffects.MARKSMAN)
                && e.getSource().getDirectEntity() != null && e.getSource().getDirectEntity() != a) {
            e.setAmount(e.getAmount() * (1f + MARKSMAN_BONUS));
        }
        // 0.9.2: 회피 — 빈사·공허 같은 피할 수 없는 피해는 그대로
        if (t.hasEffect(ModEffects.EVASION) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && t.getRandom().nextFloat() < evasionChance()) {
            e.setCanceled(true);
            t.level().playSound(null, t.getX(), t.getY(), t.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.6f);
            if (t.level() instanceof net.minecraft.server.level.ServerLevel sl)
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, t.getX(), t.getY() + 1, t.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
            if (t instanceof ServerPlayer sp) sp.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.syrette.evaded"), true);
            Log.debug("회피 " + t.getName().getString() + " " + before);
            return;
        }
        if (before != e.getAmount()) Log.debug("피해 " + before + " → " + e.getAmount() + " (" + t.getName().getString() + ")");
    }

    // ---- 0.9.1(D 12-06): 강심·보호막·경험치 증폭 (More Potion Effects·Apothic 없이 직접)
    public static final float HEART_TONIC_BONUS = 0.25f;   // 받는 회복량 +25%
    public static final float BARRIER_AMOUNT = 4f;         // 노란 하트 2개
    public static final int BARRIER_INTERVAL = 100;        // 5초
    public static final float XP_BONUS = 0.5f;             // 단계마다 +50%

    // ---- 0.9.2(D 12-13): More Potion Effects 대신 자체 효과 (숫자는 임시, 5단계)
    public static final float BRUTE_BONUS = 0.25f;     // 괴력: 근접 +25%
    public static final float MARKSMAN_BONUS = 0.25f;  // 조준: 투사체 +25%
    public static final double CLIMB_SPEED = 0.2;      // 등반: 사다리와 같은 속도
    /** 회피 확률(설정 evasion_chance, 기본 0.15) */
    public static float evasionChance() { return (float) Math.max(0, Math.min(1, Cfg.num("evasion_chance"))); }
    /** 클라이언트가 채움: 이 플레이어가 지금 점프 키를 누르고 있나(내 화면 플레이어만) */
    public static java.util.function.Predicate<Player> jumpHeld = p -> false;

    /** 은신: 나를 목표로 잡으려 할 때, 그 몹을 내가 먼저 때린 게 아니면 막음 */
    private static void onTarget(net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent e) {
        if (!(e.getNewAboutToBeSetTarget() instanceof Player p) || !p.hasEffect(ModEffects.STEALTH)) return;
        LivingEntity mob = e.getEntity();
        if (mob.getLastHurtByMob() == p) return; // 내가 먼저 때린 몹은 알아챔
        e.setCanceled(true);
    }

    /** 은신이 걸리는 순간: 이미 나를 노리던 몹(내가 안 때린)은 목표를 놓음 / 지혈이 걸리는 순간: 걸려 있던 출혈 지움 */
    private static void onAdded(MobEffectEvent.Added e) {
        if (e.getEntity().level().isClientSide()) return;
        Holder<MobEffect> h = e.getEffectInstance().getEffect();
        if (h.is(ModEffects.BLEED_GUARD)) removeMatching(e.getEntity(), Cfg.bleedKeywords(), false);
        if (h.is(ModEffects.STEALTH) && e.getEntity() instanceof Player p) {
            for (net.minecraft.world.entity.Mob m : p.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(48)))
                if (m.getTarget() == p && m.getLastHurtByMob() != p) m.setTarget(null);
        }
    }

    /** 등반(0.9.2 D 12-13): 벽에 붙어서 점프 키를 누르고 있을 때만 올라감, 웅크리면 그 자리에 붙어 있음.
     *  플레이어 움직임은 클라이언트가 정하므로 움직임은 클라이언트에서만, 서버는 떨어짐 거리만 지움 */
    private static void climb(Player p) {
        if (!p.hasEffect(ModEffects.CLIMBING) || !p.horizontalCollision || p.getAbilities().flying || p.isSpectator()) return;
        if (!p.level().isClientSide()) { if (p.getDeltaMovement().y > -0.1 || p.isShiftKeyDown()) p.resetFallDistance(); return; }
        net.minecraft.world.phys.Vec3 v = p.getDeltaMovement();
        if (jumpHeld.test(p)) p.setDeltaMovement(v.x, Math.max(v.y, CLIMB_SPEED), v.z);
        else if (p.isShiftKeyDown()) p.setDeltaMovement(v.x, Math.max(v.y, 0), v.z);
        else return;
        p.resetFallDistance();
    }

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
        Holder<MobEffect> h = e.getEffectInstance().getEffect();
        if (e.getEntity().hasEffect(ModEffects.BLEED_GUARD) && h.value().getCategory() == MobEffectCategory.HARMFUL && matches(h, Cfg.bleedKeywords())) {
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            Log.debug("지혈: " + keyOf(h) + " 막음");
            return;
        }
        if (!e.getEntity().hasEffect(ModEffects.IMMUNIZED)) return;
        if (matches(h, Cfg.infectionKeywords())) {
            e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            Log.debug("면역: " + keyOf(h) + " 막음");
        }
    }

    private static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        // 0.9.1(D 12-06): 지구력의 배고픔은 Farmer's Delight 영양 만점이 맡음. 없으면 지구력 = 포만(바닐라 포화) 주사 → 여기서 막는 건 없앰
        thirst(p);
        if (p.tickCount % 10 == 0) { manaSurge(p); gunsmith(p); }
        if (p.tickCount % 20 == 0) bodyTemp(p);
        if (p.tickCount % BARRIER_INTERVAL == 0 && p.hasEffect(ModEffects.BARRIER)) barrierFill(p);
    }

    // ---- 0.9.2(D 12-13: 내한·내열이 애매함 — 경험치바 위 숫자만 조금 움직이고 온도계는 그대로)
    // 우리 주사기(단계 X = amp 9 이상)로 걸린 동안 1초마다:
    //  ① 몸이 느끼는 바깥 온도(WORLD)에 Cold Sweat SimpleTempModifier를 붙임 — 내한 = MAX(쾌적 온도), 내열 = MIN(쾌적 온도)
    //     → 추운(더운) 곳에서도 온도계가 쾌적 쪽에 머묾. 2초 뒤 저절로 사라지게(expires) 해서 효과가 끝나면 바로 원래대로
    //  ② 몸 온도(CORE)를 정상(0) 쪽으로 50%씩 당김(이미 얼었거나 더운 상태도 빨리 풀림)
    // Cold Sweat를 컴파일에 안 넣으려고 리플렉션. 실패하면 끔.
    public static final double BODY_PULL = 0.5; // 1초마다 정상과의 차이의 50%
    private static final String CS_TAG = "syrette_temp";
    private static Object csTemp; // Boolean.FALSE = 못 씀
    private static java.lang.reflect.Method csGet, csSet, csNeutral, csAdd, csRemove, csExpires, csNbt;
    private static Object csCore, csWorld, csLast, csMax, csMin;
    private static java.lang.reflect.Constructor<?> csSimple;

    private static void bodyTemp(ServerPlayer p) {
        if (csTemp == Boolean.FALSE) return;
        boolean warm = strong(p, "warmth"), cool = strong(p, "frigidness");
        if (!warm && !cool) return;
        try {
            if (csTemp == null) {
                csTemp = Boolean.FALSE;
                String api = "com.momosoftworks.coldsweat.api.";
                Class<?> t = Class.forName(api + "util.Temperature");
                Class<?> tr = Class.forName(api + "util.Temperature$Trait");
                Class<?> mod = Class.forName(api + "temperature.modifier.TempModifier");
                Class<?> simple = Class.forName(api + "temperature.modifier.SimpleTempModifier");
                Class<?> op = Class.forName(api + "temperature.modifier.SimpleTempModifier$Operation");
                Class<?> place = Class.forName(api + "util.placement.Placement");
                csCore = tr.getField("CORE").get(null);
                csWorld = tr.getField("WORLD").get(null);
                csLast = mod.getField("LAST").get(null);
                csMax = op.getField("MAX").get(null);
                csMin = op.getField("MIN").get(null);
                csGet = t.getMethod("get", LivingEntity.class, tr);
                csSet = t.getMethod("set", LivingEntity.class, tr, double.class);
                csNeutral = t.getMethod("getNeutralWorldTemp", LivingEntity.class);
                csAdd = t.getMethod("addModifier", LivingEntity.class, mod, tr, place);
                csRemove = t.getMethod("removeModifiers", LivingEntity.class, tr, java.util.function.Predicate.class);
                csExpires = mod.getMethod("expires", int.class);
                csNbt = mod.getMethod("getNBT");
                csSimple = simple.getConstructor(double.class, op);
                csTemp = t;
                Log.info("Cold Sweat 연동 켬(내한·내열 = 바깥 온도 쾌적 + 몸 온도 정상 쪽으로)");
            }
            // ① 바깥 온도
            double neutral = (Double) csNeutral.invoke(null, p);
            java.util.function.Predicate<Object> ours = m -> {
                try { return ((net.minecraft.nbt.CompoundTag) csNbt.invoke(m)).getBoolean(CS_TAG); } catch (Throwable e) { return false; }
            };
            csRemove.invoke(null, p, csWorld, ours);
            Object m = csSimple.newInstance(neutral, warm ? csMax : csMin);
            ((net.minecraft.nbt.CompoundTag) csNbt.invoke(m)).putBoolean(CS_TAG, true);
            csExpires.invoke(m, 40);
            csAdd.invoke(null, p, m, csWorld, csLast);
            // ② 몸 온도
            double core = (Double) csGet.invoke(null, p, csCore);
            if ((warm && core < 0) || (cool && core > 0)) csSet.invoke(null, p, csCore, core * (1 - BODY_PULL));
        } catch (Throwable e) {
            csTemp = Boolean.FALSE;
            Log.error("Cold Sweat 온도 연동 실패 → 끔: " + e);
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

    /** Thirst Was Reclaimed가 있고 설정이 켜져 있으면 true (지구력 = 갈증 안 닳음) */
    public static boolean thirstOn() { return net.neoforged.fml.ModList.get().isLoaded("thirst") && Cfg.bool("endurance_thirst"); }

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
