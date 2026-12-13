package syrette.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import syrette.bench.Bench;
import syrette.bench.BenchMenu;
import syrette.bench.InjectingRecipe;
import syrette.bench.PotionInjectingRecipe;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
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

    // 0.9.2(D 12-13): 주사기 제작은 조제대에서만 → JEI도 "주사기 조제대" 탭 하나에 (포션 주사기는 포션마다 보기용 제작법)
    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new JeiBenchCategory(reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        reg.addRecipeCatalyst(Bench.BENCH_ITEM.get(), JeiBenchCategory.TYPE);
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration reg) {
        reg.addRecipeTransferHandler(BenchMenu.class, Bench.MENU.get(), JeiBenchCategory.TYPE, 0, 4, 5, 36);
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        List<InjectingRecipe> list = new ArrayList<>();
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level != null)
            for (var h : level.getRecipeManager().getAllRecipesFor(Bench.INJECTING.get()))
                if (h.value() instanceof InjectingRecipe r) list.add(r);
        boolean potions = level != null && level.getRecipeManager().getAllRecipesFor(Bench.INJECTING.get()).stream()
                .anyMatch(h -> h.value() instanceof PotionInjectingRecipe);
        if (potions) BuiltInRegistries.POTION.holders().forEach(h -> {
            PotionContents pc = new PotionContents(h);
            if (!PotionInjectorItem.allowed(pc)) return; // 0.9.1: 해로운 포션·막은 포션 제외
            ItemStack out = new ItemStack(ModItems.POTION_INJECTOR.get());
            out.set(DataComponents.POTION_CONTENTS, pc);
            list.add(new InjectingRecipe(Ingredient.of(ModItems.EMPTY_SYRINGE.get()),
                    List.of(DataComponentIngredient.of(false, DataComponents.POTION_CONTENTS, pc, Items.POTION)), out));
        });
        reg.addRecipes(JeiBenchCategory.TYPE, list);
    }

    private static String key(ItemStack s) {
        PotionContents pc = s.get(DataComponents.POTION_CONTENTS);
        if (pc == null) return "";
        String base = pc.potion().flatMap(h -> h.unwrapKey()).map(k -> k.location().toString()).orElse("none");
        return pc.customEffects().isEmpty() ? base : base + "+" + pc.customEffects().hashCode();
    }
}
