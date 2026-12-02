package syrette;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/** 아이템·제작법 종류·창작 탭 등록 */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Syrette.ID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Syrette.ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Syrette.ID);

    public static final DeferredItem<Item> EMPTY_SYRINGE = ITEMS.register("empty_syringe", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final Map<InjectorType, DeferredItem<InjectorItem>> INJECTORS = new EnumMap<>(InjectorType.class);
    static {
        for (InjectorType t : InjectorType.values())
            INJECTORS.put(t, ITEMS.register(t.itemId(), () -> new InjectorItem(t, new Item.Properties().stacksTo(16))));
    }
    public static final DeferredItem<PotionInjectorItem> POTION_INJECTOR = ITEMS.register("potion_injector", () -> new PotionInjectorItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<CaseItem> INJECTOR_CASE = ITEMS.register("injector_case", () -> new CaseItem(6, new Item.Properties()));
    public static final DeferredItem<CaseItem> LARGE_INJECTOR_CASE = ITEMS.register("large_injector_case", () -> new CaseItem(9, new Item.Properties()));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PotionInjectorRecipe>> POTION_INJECTOR_RECIPE =
            SERIALIZERS.register("potion_injector", () -> new SimpleCraftingRecipeSerializer<>(PotionInjectorRecipe::new));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.syrette"))
            .icon(() -> new ItemStack(INJECTORS.get(InjectorType.FIRST_AID).get()))
            .displayItems((params, out) -> {
                out.accept(EMPTY_SYRINGE.get());
                for (InjectorType t : InjectorType.values()) {
                    if (t == InjectorType.MANA && !ModList.get().isLoaded("irons_spellbooks")) continue; // 마나 주사: Iron's Spells 있을 때만 보임
                    out.accept(INJECTORS.get(t).get());
                }
                out.accept(INJECTOR_CASE.get());
                out.accept(LARGE_INJECTOR_CASE.get());
            })
            .build());

    private ModItems() {}

    static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        SERIALIZERS.register(modBus);
        TABS.register(modBus);
    }
}
