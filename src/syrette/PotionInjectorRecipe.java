package syrette;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * 빈 주사기 1 + 마시는 포션 병 1 (모양 없음) → 포션 주사기 1, 빈 유리병은 돌려줌.
 * 투척·잔류 포션은 안 됨(minecraft:potion 아이템만). 효과가 없는 병(물·어색한 물약 등)도 안 됨.
 */
public class PotionInjectorRecipe extends CustomRecipe {
    public PotionInjectorRecipe(CraftingBookCategory c) { super(c); }

    private static boolean isDrinkable(ItemStack s) {
        if (!s.is(Items.POTION)) return false;
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        return PotionInjectorItem.allowed(pc); // 0.9.1: 해로운 포션은 안 됨
    }

    /** [주사기 칸, 포션 칸] 또는 null */
    private static int[] find(CraftingInput in) {
        int syr = -1, pot = -1;
        for (int i = 0; i < in.size(); i++) {
            ItemStack s = in.getItem(i);
            if (s.isEmpty()) continue;
            if (s.is(ModItems.EMPTY_SYRINGE.get()) && syr < 0) syr = i;
            else if (isDrinkable(s) && pot < 0) pot = i;
            else return null;
        }
        return syr >= 0 && pot >= 0 ? new int[]{syr, pot} : null;
    }

    @Override public boolean matches(CraftingInput in, Level level) { return find(in) != null; }

    @Override
    public ItemStack assemble(CraftingInput in, HolderLookup.Provider reg) {
        int[] f = find(in);
        if (f == null) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(ModItems.POTION_INJECTOR.get());
        out.set(DataComponents.POTION_CONTENTS, in.getItem(f[1]).get(DataComponents.POTION_CONTENTS));
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput in) {
        NonNullList<ItemStack> l = NonNullList.withSize(in.size(), ItemStack.EMPTY);
        int[] f = find(in);
        if (f != null) l.set(f[1], new ItemStack(Items.GLASS_BOTTLE));
        return l;
    }

    @Override public boolean canCraftInDimensions(int w, int h) { return w * h >= 2; }
    @Override public RecipeSerializer<?> getSerializer() { return ModItems.POTION_INJECTOR_RECIPE.get(); }
}
