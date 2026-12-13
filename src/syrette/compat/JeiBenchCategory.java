package syrette.compat;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import syrette.Syrette;
import syrette.bench.Bench;
import syrette.bench.InjectingRecipe;

/** 0.9.2: JEI "주사기 조제대" 탭 — [바탕] + [재료 3] → [결과] */
public class JeiBenchCategory implements IRecipeCategory<InjectingRecipe> {
    public static final RecipeType<InjectingRecipe> TYPE = RecipeType.create(Syrette.ID, "injecting", InjectingRecipe.class);
    private final IDrawable icon;
    private final IDrawableStatic arrow;

    public JeiBenchCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemLike(Bench.BENCH_ITEM.get());
        arrow = gui.getRecipeArrow();
    }

    @Override public RecipeType<InjectingRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("container.syrette.injector_bench"); }
    @Override public IDrawable getIcon() { return icon; }
    @Override public int getWidth() { return 140; }
    @Override public int getHeight() { return 26; }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, InjectingRecipe r, IFocusGroup focus) {
        b.addSlot(RecipeIngredientRole.INPUT, 1, 5).setStandardSlotBackground().addIngredients(r.base());
        for (int i = 0; i < 3; i++) {
            var s = b.addSlot(RecipeIngredientRole.INPUT, 29 + i * 18, 5).setStandardSlotBackground();
            if (i < r.reagents().size()) s.addIngredients(r.reagents().get(i));
        }
        b.addSlot(RecipeIngredientRole.OUTPUT, 119, 5).setOutputSlotBackground().addItemStack(r.result());
    }

    @Override
    public void draw(InjectingRecipe r, IRecipeSlotsView v, GuiGraphics g, double mx, double my) {
        g.fill(18, 12, 25, 14, 0xFF555555);
        g.fill(20, 10, 22, 17, 0xFF555555);
        arrow.draw(g, 87, 4);
    }
}
