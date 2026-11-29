package io.github.gwsheridan.stepforward.minecraft.client;

import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchUpgradeRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

public final class StationRecipeViews {
    private StationRecipeViews() {}

    public static boolean showsAssembly(AssemblyRecipe recipe, Level level) {
        return recipe.getIngredients().size() <= AssemblyMenu.INGREDIENTS
            && recipe.getResultItem(level.registryAccess()).isItemEnabled(level.enabledFeatures());
    }

    public static boolean showsUpgrade(RecipeHolder<WorkbenchUpgradeRecipe> holder) {
        var recipe = holder.value();
        // The Workbench resolves each module by its canonical recipe ID.
        return recipe.enabled() && holder.id().equals(recipe.upgrade().recipeId());
    }

    public static Component installationCost(WorkbenchUpgradeRecipe recipe) {
        return Component.translatable("jei.stepforward.workbench.installation_cost", recipe.installationKe());
    }
}
