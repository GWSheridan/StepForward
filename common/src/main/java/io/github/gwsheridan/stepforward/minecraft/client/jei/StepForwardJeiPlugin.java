package io.github.gwsheridan.stepforward.minecraft.client.jei;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchUpgradeRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class StepForwardJeiPlugin implements IModPlugin {
    static final RecipeType<RecipeHolder<AssemblyRecipe>> ASSEMBLY = RecipeType.createRecipeHolderType(StepEquipment.ASSEMBLY_RECIPE);
    static final RecipeType<RecipeHolder<WorkbenchUpgradeRecipe>> WORKBENCH = RecipeType.createRecipeHolderType(StepEquipment.WORKBENCH_RECIPE);

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new StationRecipeCategory<>(ASSEMBLY, StepEquipment.ASSEMBLY, gui, AssemblyMenu.INGREDIENTS),
            new WorkbenchRecipeCategory(gui));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(ASSEMBLY, BuiltInRegistries.ITEM.get(StepEquipment.ASSEMBLY));
        registration.addRecipeCatalysts(WORKBENCH, BuiltInRegistries.ITEM.get(StepEquipment.WORKBENCH));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        var recipes = level.getRecipeManager();
        registration.addRecipes(ASSEMBLY, recipes.getAllRecipesFor(AssemblyRecipe.TYPE).stream()
            .filter(holder -> holder.value().getIngredients().size() <= AssemblyMenu.INGREDIENTS)
            .filter(holder -> holder.value().getResultItem(level.registryAccess()).isItemEnabled(level.enabledFeatures()))
            .toList());
        registration.addRecipes(WORKBENCH, recipes.getAllRecipesFor(WorkbenchUpgradeRecipe.TYPE).stream()
            .filter(holder -> {
                var upgrade = holder.value();
                // The Workbench resolves each module by its canonical recipe ID.
                return upgrade.enabled() && upgrade == upgrade.upgrade().recipe(recipes);
            })
            .toList());
    }
}
