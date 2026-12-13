package syrette.bench;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** 조제대 입력: 0 = 바탕 칸(빈 주사기 등), 1~3 = 재료 칸 */
public record InjectingInput(ItemStack base, ItemStack a, ItemStack b, ItemStack c) implements RecipeInput {
    @Override public ItemStack getItem(int i) {
        return switch (i) { case 0 -> base; case 1 -> a; case 2 -> b; case 3 -> c; default -> ItemStack.EMPTY; };
    }
    @Override public int size() { return 4; }
}
