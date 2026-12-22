package syrette;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/**
 * 0.9.0: 주사가 끝나면 빈 주사기를 손에서 버림 — 손 쪽에서 앞·옆으로 튕겨 나가 떨어지고 잠깐 뒤 연기처럼 사라짐.
 * 보기용: 주울 수 없고(합쳐지지도 않음) 정해진 시간 뒤 없어짐. 설정 drop_empty_syringe / drop_empty_syringe_seconds.
 */
public final class Litter {
    private Litter() {}
    private static final String TAG = "syrette_litter";

    public static void init() {
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post.class, e -> { if (e.getEntity() instanceof ServerPlayer sp) tick(sp); });
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent.class, e -> WAIT.remove(e.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener(EntityLeaveLevelEvent.class, e -> {
            if (!(e.getEntity() instanceof ItemEntity it) || !(e.getLevel() instanceof ServerLevel sl)) return;
            if (!it.getTags().contains(TAG) || it.getRemovalReason() == null || !it.getRemovalReason().shouldDestroy()) return;
            sl.sendParticles(ParticleTypes.POOF, it.getX(), it.getY() + 0.1, it.getZ(), 4, 0.05, 0.05, 0.05, 0.01);
        });
    }

    /** 0.9.3: 빼는 동작(0.45초)에서 손이 내려간 뒤에 떨어지게 6틱 늦춤 */
    private static final java.util.Map<java.util.UUID, Integer> WAIT = new java.util.HashMap<>();
    static void later(ServerPlayer p) { WAIT.put(p.getUUID(), 6); }
    private static void tick(ServerPlayer p) {
        Integer n = WAIT.get(p.getUUID());
        if (n == null) return;
        if (n > 1) { WAIT.put(p.getUUID(), n - 1); return; }
        WAIT.remove(p.getUUID());
        if (p.isAlive()) drop(p);
    }

    public static void drop(ServerPlayer p) {
        if (!Cfg.bool("drop_empty_syringe")) return;
        ServerLevel l = p.serverLevel();
        float yaw = p.getYRot() * ((float) Math.PI / 180f);
        Vec3 look = p.getLookAngle();
        double side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)).scale(side);
        Vec3 pos = p.getEyePosition().add(look.scale(0.35)).add(right.scale(0.35)).add(0, -0.45, 0);
        Vec3 vel = right.scale(0.12).add(look.x * 0.08, 0.15, look.z * 0.08)
                .add((p.getRandom().nextDouble() - 0.5) * 0.04, 0, (p.getRandom().nextDouble() - 0.5) * 0.04);
        ItemEntity it = new ItemEntity(l, pos.x, pos.y, pos.z, new ItemStack(ModItems.EMPTY_SYRINGE.get()), vel.x, vel.y, vel.z);
        it.setNeverPickUp();
        it.lifespan = Math.max(5, (int) Math.round(Cfg.num("drop_empty_syringe_seconds") * 20));
        it.addTag(TAG);
        l.addFreshEntity(it);
    }
}
