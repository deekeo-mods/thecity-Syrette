package syrette;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * 쓸 케이스 찾기: Curios 전용 칸(injector_case) → 왼손 → 인벤토리 앞쪽부터.
 * 돌려주는 ItemStack은 실제 칸의 것(고치면 그 칸이 바뀜).
 */
public final class CaseFinder {
    private static Boolean curios;
    private CaseFinder() {}

    public static boolean curiosLoaded() {
        if (curios == null) curios = ModList.get().isLoaded("curios");
        return curios;
    }

    public static ItemStack find(Player p) {
        if (p == null) return ItemStack.EMPTY;
        if (curiosLoaded()) {
            ItemStack c = syrette.compat.CuriosHook.find(p);
            if (!c.isEmpty()) return c;
        }
        if (p.getOffhandItem().getItem() instanceof CaseItem) return p.getOffhandItem();
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            ItemStack s = inv.items.get(i);
            if (s.getItem() instanceof CaseItem) return s;
        }
        return ItemStack.EMPTY;
    }
}
