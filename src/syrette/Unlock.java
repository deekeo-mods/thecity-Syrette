package syrette;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * 제작 해금 표. 데이터 data/&lt;네임스페이스&gt;/syrette_unlock/*.json = {"1":[아이템 id…], "2":[…]} (숫자 = 필요한 랭크).
 * 설정 unlock_tag_prefix가 비어 있으면(기본) 아무것도 안 막음 → 다른 모드팩에서는 전부 만들 수 있음.
 * 접두사를 켜면(예: perk_pharma_) 플레이어 태그 접두사+숫자 중 가장 높은 것이 랭크.
 * 막는 방법: 제작대·인벤토리 제작칸의 결과칸에 랭크가 모자란 결과가 뜨면 서버가 비움(믹스인 없음). 크리에이티브는 안 막음.
 */
public final class Unlock {
    private static volatile Map<ResourceLocation, Integer> table = Map.of();
    private static final Map<java.util.UUID, Long> LAST_MSG = new HashMap<>();

    private Unlock() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener(AddReloadListenerEvent.class, e -> e.addListener((ResourceManagerReloadListener) Unlock::reload));
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> { if (e.getEntity() instanceof ServerPlayer sp) check(sp); });
    }

    private static void reload(ResourceManager rm) {
        Map<ResourceLocation, Integer> t = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> en : rm.listResources("syrette_unlock", p -> p.getPath().endsWith(".json")).entrySet()) {
            try (Reader r = en.getValue().openAsReader()) {
                StringBuilder b = new StringBuilder();
                char[] buf = new char[4096];
                int n;
                while ((n = r.read(buf)) > 0) b.append(buf, 0, n);
                if (!(JsonLite.parse(b.toString()) instanceof Map<?, ?> o)) throw new IllegalArgumentException("객체가 아님");
                for (Map.Entry<?, ?> me : o.entrySet()) {
                    int rank = Integer.parseInt(String.valueOf(me.getKey()).trim());
                    if (!(me.getValue() instanceof java.util.List<?> l)) continue;
                    for (Object id : l) {
                        ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(String.valueOf(id));
                        if (rl != null) t.merge(rl, rank, Math::min);
                    }
                }
            } catch (Exception ex) {
                Log.error("해금 표 읽기 실패 " + en.getKey() + ": " + ex);
            }
        }
        table = t;
        Log.info("제작 해금 표: " + t.size() + "개, 태그 접두사 '" + Cfg.str("unlock_tag_prefix") + "'" + (Cfg.str("unlock_tag_prefix").isEmpty() ? " (꺼짐 = 전부 열림)" : ""));
    }

    public static int rankOf(Player p) {
        String pre = Cfg.str("unlock_tag_prefix");
        if (pre.isEmpty() || p.isCreative()) return 99;
        Set<String> tags = p.getTags();
        for (int r = 9; r >= 1; r--) if (tags.contains(pre + r)) return r;
        return 0;
    }

    /** 이 아이템에 필요한 랭크(표에 없으면 0) */
    public static int need(ItemStack s) {
        if (s.isEmpty()) return 0;
        return table.getOrDefault(BuiltInRegistries.ITEM.getKey(s.getItem()), 0);
    }

    private static void check(ServerPlayer p) {
        if (Cfg.str("unlock_tag_prefix").isEmpty() || p.isCreative() || table.isEmpty()) return;
        AbstractContainerMenu m = p.containerMenu;
        if (!(m instanceof CraftingMenu) && !(m instanceof InventoryMenu)) return;
        Slot res = m.getSlot(0);
        ItemStack out = res.getItem();
        int need = need(out);
        if (need == 0) return;
        int rank = rankOf(p);
        if (rank >= need) return;
        res.set(ItemStack.EMPTY);
        m.broadcastChanges();
        long now = p.level().getGameTime();
        Long last = LAST_MSG.get(p.getUUID());
        if (last == null || now - last > 60) {
            LAST_MSG.put(p.getUUID(), now);
            p.displayClientMessage(Component.translatable("message.syrette.locked", out.getHoverName(), need), true);
            Log.debug("제작 막음 " + p.getName().getString() + " " + out.getItem() + " 필요 " + need + " / 지금 " + rank);
        }
    }
}
