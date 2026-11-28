package io.github.gwsheridan.stepforward.minecraft.client.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

class StationRecipeCategory<R extends Recipe<CraftingInput>> implements IRecipeCategory<RecipeHolder<R>> {
    private static final int SLOT_SPACING = 20;
    private static final int INPUT_START = 2;
    private static final int SLOT_Y = 3;
    private final RecipeType<RecipeHolder<R>> type;
    private final Component title;
    private final IDrawable icon;
    private final IDrawable arrow;
    private final int arrowX;

    StationRecipeCategory(RecipeType<RecipeHolder<R>> type, ResourceLocation stationId, IGuiHelper gui, int inputSlots) {
        this.type = type;
        var station = BuiltInRegistries.ITEM.get(stationId);
        title = station.getDescription();
        icon = gui.createDrawableItemLike(station);
        arrow = gui.getRecipeArrow();
        arrowX = INPUT_START + inputSlots * SLOT_SPACING + 4;
    }

    @Override
    public RecipeType<RecipeHolder<R>> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return outputX() + SLOT_SPACING;
    }

    @Override
    public int getHeight() {
        return 24;
    }

    @Override
    public ResourceLocation getRegistryName(RecipeHolder<R> holder) {
        return holder.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<R> holder, IFocusGroup focuses) {
        R recipe = holder.value();
        var ingredients = recipe.getIngredients();
        for (int index = 0; index < ingredients.size(); index++) {
            builder.addInputSlot(INPUT_START + index * SLOT_SPACING, SLOT_Y).setStandardSlotBackground()
                .addIngredients(ingredients.get(index));
        }
        var level = Minecraft.getInstance().level;
        if (level != null) {
            builder.addOutputSlot(outputX(), SLOT_Y).setOutputSlotBackground()
                .addItemStack(recipe.getResultItem(level.registryAccess()));
        }
    }

    @Override
    public void draw(RecipeHolder<R> holder, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, arrowX, SLOT_Y + 1);
    }

    private int outputX() {
        return arrowX + arrow.getWidth() + 6;
    }
}
