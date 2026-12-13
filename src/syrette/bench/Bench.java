package syrette.bench;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import syrette.CaseMenu;
import syrette.ModItems;
import syrette.Syrette;

/**
 * 0.9.2(D 12-13): 주사기 조제대(syrette:injector_bench). 약 주사기·포션 주사기는 여기서만 만듦
 * (빈 주사기·케이스·조제대 자체는 보통 작업대). 블록 엔티티 없음 — 바닐라 작업대처럼 창을 닫으면 재료를 돌려줌.
 */
public final class Bench {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Syrette.ID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Syrette.ID);

    public static final DeferredBlock<BenchBlock> BENCH = BLOCKS.register("injector_bench", () -> new BenchBlock(
            BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.5f).sound(SoundType.METAL).noOcclusion()));
    public static final DeferredItem<BlockItem> BENCH_ITEM = ModItems.ITEMS.registerSimpleBlockItem(BENCH);

    public static final DeferredHolder<RecipeType<?>, RecipeType<Recipe<InjectingInput>>> INJECTING = RECIPE_TYPES.register("injecting",
            () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(Syrette.ID, "injecting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<InjectingRecipe>> INJECTING_SERIALIZER =
            ModItems.SERIALIZERS.register("injecting", InjectingRecipe.Serializer::new);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PotionInjectingRecipe>> POTION_SERIALIZER =
            ModItems.SERIALIZERS.register("potion_injecting", PotionInjectingRecipe.Serializer::new);

    public static final DeferredHolder<MenuType<?>, MenuType<BenchMenu>> MENU = CaseMenu.REG.register("injector_bench",
            () -> new MenuType<>(BenchMenu::new, FeatureFlags.VANILLA_SET));

    private Bench() {}

    /** ModItems.init·CaseMenu.REG.register보다 먼저 불러야 함(같은 등록부에 넣으므로) */
    public static void init(IEventBus modBus) {
        BLOCKS.register(modBus);
        RECIPE_TYPES.register(modBus);
    }
}
