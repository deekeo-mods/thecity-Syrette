package syrette.bench;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * 0.9.2(D 12-13): 주사기 조제대 제작법 — 바탕 1칸 + 재료 0~3개(순서 상관없음) → 결과.
 * 데이터 data/&lt;ns&gt;/recipe/*.json:
 * {"type":"syrette:injecting","base":{"item":"syrette:empty_syringe"},"reagents":[{"item":"..."},…],"result":{"id":"...","count":1}}
 * 다른 모드(Frayed)·모드팩(KubeJS·데이터팩)도 이 형식으로 제작법을 더할 수 있음. 각 칸은 1개씩 씀.
 */
public class InjectingRecipe implements Recipe<InjectingInput> {
    final Ingredient base;
    final List<Ingredient> reagents;
    final ItemStack result;

    public InjectingRecipe(Ingredient base, List<Ingredient> reagents, ItemStack result) {
        this.base = base; this.reagents = List.copyOf(reagents); this.result = result;
    }

    public Ingredient base() { return base; }
    public List<Ingredient> reagents() { return reagents; }
    public ItemStack result() { return result; }

    @Override
    public boolean matches(InjectingInput in, Level level) {
        if (!base.test(in.base())) return false;
        List<ItemStack> have = new ArrayList<>();
        for (int i = 1; i <= 3; i++) if (!in.getItem(i).isEmpty()) have.add(in.getItem(i));
        if (have.size() != reagents.size()) return false;
        return assign(have, new boolean[have.size()], 0);
    }

    /** 재료 칸 순서 상관없이 맞추기(최대 3개라 전부 시도) */
    private boolean assign(List<ItemStack> have, boolean[] used, int k) {
        if (k == reagents.size()) return true;
        for (int i = 0; i < have.size(); i++) {
            if (used[i] || !reagents.get(k).test(have.get(i))) continue;
            used[i] = true;
            if (assign(have, used, k + 1)) return true;
            used[i] = false;
        }
        return false;
    }

    @Override public ItemStack assemble(InjectingInput in, HolderLookup.Provider reg) { return result.copy(); }
    @Override public boolean canCraftInDimensions(int w, int h) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider reg) { return result; }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> l = NonNullList.create();
        l.add(base);
        l.addAll(reagents);
        return l;
    }

    @Override public RecipeSerializer<?> getSerializer() { return Bench.INJECTING_SERIALIZER.get(); }
    @Override public RecipeType<?> getType() { return Bench.INJECTING.get(); }
    @Override public ItemStack getToastSymbol() { return new ItemStack(Bench.BENCH_ITEM.get()); }

    public static class Serializer implements RecipeSerializer<InjectingRecipe> {
        static final Codec<List<Ingredient>> REAGENTS = Ingredient.CODEC_NONEMPTY.listOf().validate(l ->
                l.size() <= 3 ? DataResult.success(l) : DataResult.error(() -> "재료는 3개까지 (" + l.size() + "개)"));
        static final MapCodec<InjectingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(r -> r.base),
                REAGENTS.optionalFieldOf("reagents", List.of()).forGetter(r -> r.reagents),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.result)
        ).apply(i, InjectingRecipe::new));
        static final StreamCodec<RegistryFriendlyByteBuf, InjectingRecipe> STREAM = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, r -> r.base,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(3)), r -> r.reagents,
                ItemStack.STREAM_CODEC, r -> r.result,
                InjectingRecipe::new);

        @Override public MapCodec<InjectingRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, InjectingRecipe> streamCodec() { return STREAM; }
    }
}
