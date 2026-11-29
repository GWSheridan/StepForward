package io.github.gwsheridan.stepforward.minecraft.client.emi;

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import io.github.gwsheridan.stepforward.minecraft.client.StationRecipeViews;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchUpgradeRecipe;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

public class StepForwardEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        var assembly = registerStation(registry, StepEquipment.ASSEMBLY_RECIPE, StepEquipment.ASSEMBLY);
        var workbench = registerStation(registry, StepEquipment.WORKBENCH_RECIPE, StepEquipment.WORKBENCH);
        var recipes = registry.getRecipeManager();
        for (var holder : recipes.getAllRecipesFor(AssemblyRecipe.TYPE)) {
            if (StationRecipeViews.showsAssembly(holder.value(), level)) {
                registry.addRecipe(new StationRecipe(assembly, holder, level.registryAccess(), List.of()));
            }
        }
        for (var holder : recipes.getAllRecipesFor(WorkbenchUpgradeRecipe.TYPE)) {
            if (StationRecipeViews.showsUpgrade(holder)) {
                var recipe = holder.value();
                registry.addRecipe(new StationRecipe(workbench, holder, level.registryAccess(),
                    List.of(StationRecipeViews.installationCost(recipe), recipe.upgrade().description(recipe.strength()))));
            }
        }
    }

    private static EmiRecipeCategory registerStation(EmiRegistry registry, ResourceLocation id, ResourceLocation stationId) {
        var workstation = EmiStack.of(BuiltInRegistries.ITEM.get(stationId));
        var category = new EmiRecipeCategory(id, workstation);
        registry.addCategory(category);
        registry.addWorkstation(category, workstation);
        return category;
    }

    static final class StationRecipe extends BasicEmiRecipe {
        final List<Component> details;

        StationRecipe(EmiRecipeCategory category, RecipeHolder<?> holder, HolderLookup.Provider registries, List<Component> details) {
            super(category, holder.id(), details.isEmpty() ? 134 : 160, details.isEmpty() ? 28 : 66);
            this.details = details;
            inputs = holder.value().getIngredients().stream().map(EmiIngredient::of).toList();
            outputs = List.of(EmiStack.of(holder.value().getResultItem(registries).copy()));
        }

        @Override
        public boolean supportsRecipeTree() {
            return details.isEmpty() && super.supportsRecipeTree();
        }

        @Override
        public boolean hideCraftable() {
            return !details.isEmpty();
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            int inputX = (widgets.getWidth() - (inputs.size() * 20 + 58)) / 2;
            for (int index = 0; index < inputs.size(); index++) {
                widgets.addSlot(inputs.get(index), inputX + index * 20, 5);
            }
            int arrowX = inputX + inputs.size() * 20 + 3;
            widgets.addTexture(EmiTexture.EMPTY_ARROW, arrowX, 6);
            widgets.addSlot(outputs.getFirst(), arrowX + 30, 1).large(true).recipeContext(this);
            if (!details.isEmpty()) {
                widgets.addDrawable(4, 30, widgets.getWidth() - 8, 36, (graphics, mouseX, mouseY, delta) -> {
                    var font = Minecraft.getInstance().font;
                    int width = widgets.getWidth() - 8;
                    graphics.drawWordWrap(font, details.get(0), 0, 0, width, 0xFF404040);
                    graphics.drawWordWrap(font, details.get(1), 0, 18, width, 0xFF404040);
                });
            }
        }
    }
}
