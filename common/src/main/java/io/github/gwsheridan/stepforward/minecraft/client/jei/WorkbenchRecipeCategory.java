package io.github.gwsheridan.stepforward.minecraft.client.jei;

import io.github.gwsheridan.stepforward.minecraft.client.StationRecipeViews;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchUpgradeRecipe;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.crafting.RecipeHolder;

final class WorkbenchRecipeCategory extends StationRecipeCategory<WorkbenchUpgradeRecipe> {
    private static final int WIDTH = 170;
    private static final int TEXT_MARGIN = 2;

    WorkbenchRecipeCategory(IGuiHelper gui) {
        super(StepForwardJeiPlugin.WORKBENCH, StepEquipment.WORKBENCH, gui, 2);
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return 66;
    }

    @Override
    public void draw(RecipeHolder<WorkbenchUpgradeRecipe> holder, IRecipeSlotsView slots, GuiGraphics graphics,
                     double mouseX, double mouseY) {
        super.draw(holder, slots, graphics, mouseX, mouseY);
        var recipe = holder.value();
        var font = Minecraft.getInstance().font;
        var cost = StationRecipeViews.installationCost(recipe);
        graphics.drawWordWrap(font, cost, TEXT_MARGIN, 26, WIDTH - 2 * TEXT_MARGIN, 0xFF404040);
        graphics.drawWordWrap(font, recipe.upgrade().description(recipe.strength()), TEXT_MARGIN, 45,
            WIDTH - 2 * TEXT_MARGIN, 0xFF404040);
    }
}
