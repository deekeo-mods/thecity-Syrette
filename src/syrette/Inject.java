package syrette;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 주사 한 번 놓기(손에 든 주사기·케이스 휠 둘 다 여기로). 아이템을 줄이는 건 부르는 쪽 몫.
 * 순서: InjectEvent.Pre(취소 가능) → 내성 배율 계산 → 효과 → 내성 기록 → 소리 → InjectEvent.Post
 */
public final class Inject {
    private Inject() {}

    /** 주사 가능한 아이템인가 */
    public static boolean isInjector(ItemStack s) {
        return s.getItem() instanceof InjectorItem || s.getItem() instanceof PotionInjectorItem;
    }

    /** 이 주사기의 기본 사용 시간(틱, 속성 반영 전) */
    public static int baseUseTicks(ItemStack s) {
        if (s.getItem() instanceof InjectorItem i) return i.type.useTicks;
        return 16;
    }

    /** 속성 use_speed 반영한 사용 시간 */
    public static int useTicks(Player p, ItemStack s) {
        double speed = p == null ? 1.0 : p.getAttributeValue(ModAttributes.USE_SPEED);
        return Math.max(4, (int) Math.round(baseUseTicks(s) / Math.max(0.1, speed)));
    }

    /** 실제로 놓음. false = 다른 모드가 막음 */
    public static boolean perform(ServerPlayer p, ItemStack stack, boolean fromCase) {
        ItemStack one = stack.copyWithCount(1);
        Pre pre = new Pre(p, one, fromCase);
        if (NeoForge.EVENT_BUS.post(pre).isCanceled()) return false;
        double mult = 1.0;
        boolean overdose = false;
        if (one.getItem() instanceof InjectorItem i && !i.type.available()) return false; // 0.9.1: 필요한 모드 없음
        if (one.getItem() instanceof PotionInjectorItem && !PotionInjectorItem.allowed(one.get(DataComponents.POTION_CONTENTS))) return false; // 0.9.1: 해로운 포션
        if (one.getItem() instanceof InjectorItem i) {
            mult = 1.0; // 0.9.1(D 12-05): 내성 뺌 — 항상 그대로
            i.type.apply(p, mult);
        } else if (one.getItem() instanceof PotionInjectorItem) {
            PotionContents pc = one.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            pc.forEachEffect(inst -> {
                if (inst.getEffect().value().isInstantenous())
                    inst.getEffect().value().applyInstantenousEffect(p, p, p, inst.getAmplifier(), 1.0);
                else p.addEffect(new MobEffectInstance(inst));
            });
        }
        // 0.9.3: 놓는 사람은 1인칭 애니메이션에 맞춰 이미 들었으므로(client/PenPlayer) 주위 사람에게만
        p.level().playSound(p, p.getX(), p.getY(), p.getZ(), Syrette.INJECT_SOUND.get(), SoundSource.PLAYERS, 0.15f, 0.95f + p.getRandom().nextFloat() * 0.1f);
        Litter.later(p);
        Log.debug("주사 " + p.getName().getString() + " " + one.getItem() + (fromCase ? " (케이스)" : "") + " 배율 " + String.format("%.2f", mult) + (overdose ? " 과다" : ""));
        NeoForge.EVENT_BUS.post(new Post(p, one, fromCase, mult, overdose));
        return true;
    }

    /** 주사 직전. 취소하면 안 놓아짐(아이템도 안 줆) */
    public static class Pre extends PlayerEvent implements ICancellableEvent {
        public final ItemStack injector;
        public final boolean fromCase;
        public Pre(Player p, ItemStack s, boolean c) { super(p); injector = s; fromCase = c; }
    }

    /** 주사 뒤. mult = 내성 때문에 줄어든 배율, overdose = 과다 증상 났는지 */
    public static class Post extends PlayerEvent {
        public final ItemStack injector;
        public final boolean fromCase;
        public final double multiplier;
        public final boolean overdose;
        public Post(Player p, ItemStack s, boolean c, double m, boolean o) { super(p); injector = s; fromCase = c; multiplier = m; overdose = o; }
    }
}
