package syrette;

import com.mojang.serialization.Codec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * 0.9.1(D 12-05): **내성 기능은 뺌**(불편하기만 하고 신경 쓸 게 많아서). 아래 설명은 예전(0.9.0) 기능 기록 — 코드는 남겨 두지만 부르지 않음.
 * 약물 내성. 계열(heal·detox·stim·pain·risk·mana)마다 0 ~ 한도(tolerance_cap 속성, 기본 100).
 * 같은 계열을 쓰면 오르고(고위험 계열은 더 많이), 1초마다 tolerance_decay_per_second × tolerance_decay 속성만큼 내려감.
 * 효과 배율 = 1 - (1 - tolerance_min_effect) × 내성/한도 → 한도에서 기본 50%.
 * 쓰기 직전 내성이 한도 × overdose_ratio 이상이면 과다 증상(멀미 5초). 더 센 부작용은 애드온(Frayed)이 InjectEvent로 붙임.
 * 죽으면 0으로 돌아감(복사 안 함).
 */
public final class Tolerance {
    public static final DeferredRegister<AttachmentType<?>> REG = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Syrette.ID);
    public static final Supplier<AttachmentType<HashMap<String, Float>>> DATA = REG.register("tolerance", () ->
            AttachmentType.<HashMap<String, Float>>builder(() -> new HashMap<>())
                    .serialize(Codec.unboundedMap(Codec.STRING, Codec.FLOAT).xmap(HashMap::new, m -> m))
                    .build());

    private Tolerance() {}

    static void init(IEventBus modBus) {
        REG.register(modBus); // 0.9.1(D 12-05): 내성은 뺌 — 예전 세이브의 데이터를 읽을 수 있게 저장 칸만 남기고, 줄어드는 틱·사용은 안 함
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 200 == 0 && !p.getData(DATA).isEmpty()) p.setData(DATA, new HashMap<>());
        });
    }

    public static Map<String, Float> of(Player p) { return p.getData(DATA); }

    public static double cap(Player p) { return p.getAttributeValue(ModAttributes.TOLERANCE_CAP); }

    public static float get(Player p, String family) { return of(p).getOrDefault(family, 0f); }

    /** 지금 내성으로 줄어든 효과 배율 */
    public static double multiplier(Player p, String family) {
        double cap = cap(p);
        double r = Math.min(1.0, get(p, family) / cap);
        double min = Cfg.num("tolerance_min_effect");
        return 1.0 - (1.0 - min) * r;
    }

    /** 사용 기록. 과다 증상이 났으면 true */
    public static boolean onUse(ServerPlayer p, InjectorType t) {
        if (t.family == null) return false; // 0.9.1: 내성 없는 종류(내한·내열)
        double cap = cap(p);
        float before = get(p, t.family);
        boolean overdose = before >= cap * Cfg.num("overdose_ratio");
        double gain = t.highRisk ? Cfg.num("tolerance_gain_high_risk") : Cfg.num("tolerance_gain");
        float after = (float) Math.min(cap, before + gain);
        HashMap<String, Float> m = p.getData(DATA);
        m.put(t.family, after);
        p.setData(DATA, m);
        if (overdose) p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
        Log.debug("내성 " + p.getName().getString() + " " + t.family + " " + before + " → " + after + " (한도 " + cap + ", 과다 " + overdose + ")");
        return overdose;
    }

    private static void decay(ServerPlayer p) {
        HashMap<String, Float> m = p.getData(DATA);
        if (m.isEmpty()) return;
        double d = Cfg.num("tolerance_decay_per_second") * p.getAttributeValue(ModAttributes.TOLERANCE_DECAY);
        double cap = cap(p);
        boolean changed = false;
        for (var it = m.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            float v = (float) Math.min(cap, en.getValue() - d);
            if (v <= 0) { it.remove(); changed = true; }
            else if (v != en.getValue()) { en.setValue(v); changed = true; }
        }
        if (changed) p.setData(DATA, m);
    }

    public static void reset(Player p) { p.setData(DATA, new HashMap<>()); }
}
