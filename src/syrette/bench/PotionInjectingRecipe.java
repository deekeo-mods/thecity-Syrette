package syrette.bench;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import syrette.ModItems;
import syrette.PotionInjectorItem;

/**
 * 0.9.2: 조제대에서 빈 주사기(바탕) + 마시는 포션 병(재료 칸 하나) → 포션 주사기, 빈 병은 그 칸에 돌려줌.
 * 허용 포션은 0.9.1과 같음(PotionInjectorItem.allowed — 설정 potion_injector_allowed_mods·blocked_effects).
 * 데이터 {"type":"syrette:potion_injecting"} 하나로 켜짐(지우면 꺼짐).
 */
public class PotionInjectingRecipe implements Recipe<InjectingInput> {
    public static final PotionInjectingRecipe INSTANCE = new PotionInjectingRecipe();

    /** 포션이 든 재료 칸 번호(1~3), 없으면 -1 */
    static int potionSlot(InjectingInput in) {
        if (!in.base().is(ModItems.EMPTY_SYRINGE.get())) return -1;
        int found = -1;
        for (int i = 1; i <= 3; i++) {
            ItemStack s = in.getItem(i);
            if (s.isEmpty()) continue;
            if (found >= 0 || !s.is(Items.POTION) || !PotionInjectorItem.allowed(s.get(DataComponents.POTION_CONTENTS))) return -1;
            found = i;
        }
        return found;
    }

    @Override public boolean matches(InjectingInput in, Level level) { return potionSlot(in) > 0; }

    @Override
    public ItemStack assemble(InjectingInput in, HolderLookup.Provider reg) {
        int i = potionSlot(in);
        if (i < 0) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(ModItems.POTION_INJECTOR.get());
        PotionContents pc = in.getItem(i).get(DataComponents.POTION_CONTENTS);
        if (pc != null) out.set(DataComponents.POTION_CONTENTS, pc);
        return out;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InjectingInput in) {
        NonNullList<ItemStack> l = NonNullList.withSize(in.size(), ItemStack.EMPTY);
        int i = potionSlot(in);
        if (i > 0) l.set(i, new ItemStack(Items.GLASS_BOTTLE));
        return l;
    }

    @Override public boolean isSpecial() { return true; }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider reg) { return new ItemStack(ModItems.POTION_INJECTOR.get()); }
    @Override public RecipeSerializer<?> getSerializer() { return Bench.POTION_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return Bench.INJECTING.get(); }

    public static class Serializer implements RecipeSerializer<PotionInjectingRecipe> {
        static final MapCodec<PotionInjectingRecipe> CODEC = MapCodec.unit(INSTANCE);
        static final StreamCodec<RegistryFriendlyByteBuf, PotionInjectingRecipe> STREAM = StreamCodec.unit(INSTANCE);
        @Override public MapCodec<PotionInjectingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, PotionInjectingRecipe> streamCodec() { return STREAM; }
    }
}
