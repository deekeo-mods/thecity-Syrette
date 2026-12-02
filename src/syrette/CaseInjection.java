package syrette;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 케이스 휠로 고른 주사: 서버가 사용 시간만큼 기다렸다가 케이스에서 하나 빼서 놓음.
 * 그동안 화면 가운데 아래에 진행 막대(client.ClientSetup). 휠을 다시 열고 가운데에서 떼면 취소.
 * 기다리는 동안 그 칸 내용이 바뀌면(뺐거나 다른 걸 넣음) 취소.
 */
public final class CaseInjection {
    private record Pending(int slot, ItemStack what, int total, int[] left) {}
    private static final Map<UUID, Pending> PENDING = new HashMap<>();
    /** 클라이언트: 진행 중이면 남은 틱(손 주사기 사용 막기용) */
    public static volatile int clientLeft;

    private CaseInjection() {}

    static void init(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, e -> {
            var r = e.registrar("1");
            r.playToServer(UseSlot.TYPE, UseSlot.CODEC, (p, ctx) -> ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer sp) request(sp, p.slot());
            }));
            r.playToClient(Progress.TYPE, Progress.CODEC, (p, ctx) -> ctx.enqueueWork(() -> ClientBridge.progress(p.icon(), p.total())));
        });
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> { if (e.getEntity() instanceof ServerPlayer sp) tick(sp); });
        NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, e -> { if (e.getEntity() instanceof ServerPlayer sp) cancel(sp); });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class, e -> PENDING.remove(e.getEntity().getUUID()));
    }

    public static boolean busy(Player p) {
        if (p.level().isClientSide) return clientLeft > 0;
        return PENDING.containsKey(p.getUUID());
    }

    /** 휠에서 고름. slot < 0 = 취소 */
    static void request(ServerPlayer p, int slot) {
        if (slot < 0) { cancel(p); return; }
        if (p.isUsingItem() || PENDING.containsKey(p.getUUID())) return;
        ItemStack c = CaseFinder.find(p);
        if (c.isEmpty()) return;
        var l = CaseItem.read(c);
        if (slot >= l.size() || l.get(slot).isEmpty() || !Inject.isInjector(l.get(slot))) return;
        ItemStack what = l.get(slot).copyWithCount(1);
        if (p.getCooldowns().isOnCooldown(what.getItem())) return;
        int t = Inject.useTicks(p, what);
        PENDING.put(p.getUUID(), new Pending(slot, what, t, new int[]{t}));
        PacketDistributor.sendToPlayer(p, new Progress(what, t));
        Log.debug("케이스 주사 시작 " + p.getName().getString() + " 칸 " + slot + " " + what.getItem() + " " + t + "틱");
    }

    static void cancel(ServerPlayer p) {
        if (PENDING.remove(p.getUUID()) != null) PacketDistributor.sendToPlayer(p, new Progress(ItemStack.EMPTY, 0));
    }

    private static void tick(ServerPlayer p) {
        Pending pd = PENDING.get(p.getUUID());
        if (pd == null) return;
        if (--pd.left()[0] > 0) return;
        PENDING.remove(p.getUUID());
        PacketDistributor.sendToPlayer(p, new Progress(ItemStack.EMPTY, 0));
        ItemStack c = CaseFinder.find(p);
        var l = CaseItem.read(c);
        if (pd.slot() >= l.size() || !ItemStack.isSameItemSameComponents(l.get(pd.slot()), pd.what())) {
            Log.debug("케이스 주사 취소(칸이 바뀜) " + p.getName().getString());
            return;
        }
        if (Inject.perform(p, pd.what(), true)) {
            if (!p.getAbilities().instabuild) CaseItem.takeOne(c, pd.slot());
            InjectorType ct = InjectorType.byItemId(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(pd.what().getItem()).getPath());
            p.getCooldowns().addCooldown(pd.what().getItem(), ct != null ? ct.cooldown : 10);
        }
    }

    // ------------------------------------------------------------ 패킷

    public record UseSlot(int slot) implements CustomPacketPayload {
        public static final Type<UseSlot> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Syrette.ID, "use_slot"));
        public static final StreamCodec<RegistryFriendlyByteBuf, UseSlot> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, UseSlot::slot, UseSlot::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record Progress(ItemStack icon, int total) implements CustomPacketPayload {
        public static final Type<Progress> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Syrette.ID, "progress"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Progress> CODEC = StreamCodec.composite(
                ItemStack.OPTIONAL_STREAM_CODEC, Progress::icon, ByteBufCodecs.VAR_INT, Progress::total, Progress::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    /** 클라이언트 쪽 처리(서버에서 클라이언트 클래스를 안 읽게 한 번 감쌈) */
    static final class ClientBridge {
        static void progress(ItemStack icon, int total) {
            clientLeft = total;
            syrette.client.ClientSetup.onProgress(icon, total);
        }
    }
}
