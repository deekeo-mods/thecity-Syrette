package syrette.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import syrette.CaseItem;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

/** Curios가 있을 때만 불리는 클래스(없으면 로드 안 됨). 전용 칸 injector_case에서 케이스 찾기 */
public final class CuriosHook {
    private CuriosHook() {}

    public static ItemStack find(Player p) {
        try {
            return CuriosApi.getCuriosInventory(p)
                    .flatMap(h -> h.findFirstCurio(s -> s.getItem() instanceof CaseItem))
                    .map(SlotResult::stack)
                    .orElse(ItemStack.EMPTY);
        } catch (Throwable t) {
            return ItemStack.EMPTY;
        }
    }
}
