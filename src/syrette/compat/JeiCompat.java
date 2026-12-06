package syrette.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import syrette.ModItems;
import syrette.PotionInjectorItem;
import syrette.Syrette;

/** JEI가 있을 때만 읽힘: 포션 주사기를 포션 종류마다 따로 보이게(같은 아이템 + 다른 포션 성분) */
@JeiPlugin
public class JeiCompat implements IModPlugin {
    @Override public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath(Syrette.ID, "jei"); }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration reg) {
        reg.registerSubtypeInterpreter(ModItems.POTION_INJECTOR.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack s, UidContext ctx) { return key(s); }
            @Override public String getLegacyStringSubtypeInfo(ItemStack s, UidContext ctx) { return key(s); }
        });
    }

    /** 0.6.6: 특수 제작법(빈 주사기 + 마시는 포션 → 포션 주사기)을 JEI에 포션마다 보여 줌(보기용 — 실제 제작은 PotionInjectorRecipe) */
    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        List<RecipeHolder<CraftingRecipe>> list = new ArrayList<>();
        BuiltInRegistries.POTION.holders().forEach(h -> {
            PotionContents pc = new PotionContents(h);
            if (!PotionInjectorItem.allowed(pc)) return; // 0.9.1: 해로운 포션 제외
            ItemStack out = new ItemStack(ModItems.POTION_INJECTOR.get());
            out.set(DataComponents.POTION_CONTENTS, pc);
            NonNullList<Ingredient> in = NonNullList.of(Ingredient.EMPTY,
                    Ingredient.of(ModItems.EMPTY_SYRINGE.get()),
                    DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, pc, Items.POTION));
            ResourceLocation pid = h.key().location();
            list.add(new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath(Syrette.ID,
                    "jei/potion_injector/" + pid.getNamespace() + "/" + pid.getPath()),
                    new ShapelessRecipe("syrette_potion_injector", CraftingBookCategory.MISC, out, in)));
        });
        reg.addRecipes(RecipeTypes.CRAFTING, list);
    }

    private static String key(ItemStack s) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc == null) return "";
        String base = pc.potion().flatMap(h -> h.unwrapKey()).map(k -> k.location().toString()).orElse("none");
        return pc.customEffects().isEmpty() ? base : base + "+" + pc.customEffects().hashCode();
    }
}
