package syrette;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.alchemy.PotionContents;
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

    public static final DeferredItem<Item> EMPTY_SYRINGE = ITEMS.register("empty_syringe", () -> new Item(new Item.Properties().stacksTo(64))); // 0.9.2(D 12-13): 64개
    public static final Map<InjectorType, DeferredItem<InjectorItem>> INJECTORS = new EnumMap<>(InjectorType.class);
    static {
        for (InjectorType t : InjectorType.values())
            INJECTORS.put(t, ITEMS.register(t.itemId(), () -> new InjectorItem(t, new Item.Properties().stacksTo(16))));
    }
    public static final DeferredItem<PotionInjectorItem> POTION_INJECTOR = ITEMS.register("potion_injector", () -> new PotionInjectorItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<CaseItem> INJECTOR_CASE = ITEMS.register("injector_case", () -> new CaseItem(6, new Item.Properties()));
    public static final DeferredItem<CaseItem> LARGE_INJECTOR_CASE = ITEMS.register("large_injector_case", () -> new CaseItem(8, new Item.Properties()));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PotionInjectorRecipe>> POTION_INJECTOR_RECIPE =
            SERIALIZERS.register("potion_injector", () -> new SimpleCraftingRecipeSerializer<>(PotionInjectorRecipe::new));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.syrette"))
            .icon(() -> new ItemStack(INJECTORS.get(InjectorType.FIRST_AID).get()))
            .displayItems((params, out) -> {
                out.accept(syrette.bench.Bench.BENCH_ITEM.get()); // 0.9.2 조제대
                out.accept(EMPTY_SYRINGE.get());
                for (InjectorType t : InjectorType.values()) {
                    if (!t.available()) continue; // 필요한 모드가 없으면 안 보임(마나 = Iron's Spells, Cold Sweat·The Hordes·Frayed 등)
                    out.accept(INJECTORS.get(t).get());
                }
                // 포션 주사기: 효과가 있는 마시는 포션마다 한 개씩(바닐라·다른 모드 포션 전부, 아이템은 하나 + 포션 성분)
                params.holders().lookup(Registries.POTION).ifPresent(l -> l.listElements().forEach(h -> {
                    PotionContents pc = new PotionContents(h);
                    if (!PotionInjectorItem.allowed(pc)) return; // 0.9.1: 해로운 포션 제외
                    ItemStack st = new ItemStack(POTION_INJECTOR.get());
                    st.set(DataComponents.POTION_CONTENTS, pc);
                    out.accept(st);
                }));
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
