package io.github.gwsheridan.stepforward.minecraft.client.rei;

import io.github.gwsheridan.stepforward.minecraft.client.StationRecipeViews;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchUpgradeRecipe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.REIRuntime;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;

public class StepForwardReiPlugin implements REIClientPlugin {
    static final CategoryIdentifier<StationDisplay> ASSEMBLY = CategoryIdentifier.of(StepEquipment.ASSEMBLY_RECIPE);
    static final CategoryIdentifier<StationDisplay> WORKBENCH = CategoryIdentifier.of(StepEquipment.WORKBENCH_RECIPE);

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new StationCategory(ASSEMBLY, StepEquipment.ASSEMBLY, AssemblyMenu.INGREDIENTS, 32));
        registry.add(new StationCategory(WORKBENCH, StepEquipment.WORKBENCH, 2, 72));
        registry.addWorkstations(ASSEMBLY, EntryStacks.of(BuiltInRegistries.ITEM.get(StepEquipment.ASSEMBLY)));
        registry.addWorkstations(WORKBENCH, EntryStacks.of(BuiltInRegistries.ITEM.get(StepEquipment.WORKBENCH)));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        registry.registerRecipeFiller(AssemblyRecipe.class, AssemblyRecipe.TYPE, holder -> {
            var level = Minecraft.getInstance().level;
            return level != null && StationRecipeViews.showsAssembly(holder.value(), level)
                ? new StationDisplay(ASSEMBLY, holder, level.registryAccess(), List.of()) : null;
        });
        registry.registerRecipeFiller(WorkbenchUpgradeRecipe.class, WorkbenchUpgradeRecipe.TYPE, holder -> {
            var level = Minecraft.getInstance().level;
            var recipe = holder.value();
            return level != null && StationRecipeViews.showsUpgrade(holder)
                ? new StationDisplay(WORKBENCH, holder, level.registryAccess(),
                    List.of(StationRecipeViews.installationCost(recipe), recipe.upgrade().description(recipe.strength()))) : null;
        });
    }

    static final class StationDisplay extends BasicDisplay {
        private final CategoryIdentifier<StationDisplay> category;
        final List<Component> details;

        StationDisplay(CategoryIdentifier<StationDisplay> category, RecipeHolder<?> holder,
                       HolderLookup.Provider registries, List<Component> details) {
            super(EntryIngredients.ofIngredients(holder.value().getIngredients()),
                List.of(EntryIngredients.of(holder.value().getResultItem(registries).copy())), Optional.of(holder.id()));
            this.category = category;
            this.details = details;
        }

        @Override
        public CategoryIdentifier<StationDisplay> getCategoryIdentifier() {
            return category;
        }
    }

    private record StationCategory(CategoryIdentifier<StationDisplay> category, ResourceLocation station,
                                   int inputSlots, int height) implements DisplayCategory<StationDisplay> {
        @Override
        public CategoryIdentifier<StationDisplay> getCategoryIdentifier() {
            return category;
        }

        @Override
        public Component getTitle() {
            return BuiltInRegistries.ITEM.get(station).getDescription();
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(BuiltInRegistries.ITEM.get(station));
        }

        @Override
        public int getDisplayHeight() {
            return height;
        }

        @Override
        public int getDisplayWidth(StationDisplay display) {
            return 170;
        }

        @Override
        public List<Widget> setupDisplay(StationDisplay display, Rectangle bounds) {
            var widgets = new ArrayList<Widget>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int inputX = bounds.getCenterX() - (20 * inputSlots + 53) / 2;
            int slotY = bounds.y + 8;
            for (int index = 0; index < display.getInputEntries().size(); index++) {
                widgets.add(Widgets.createSlot(new Point(inputX + 20 * index, slotY))
                    .entries(display.getInputEntries().get(index)).markInput());
            }
            int arrowX = inputX + 20 * inputSlots + 3;
            var output = new Point(arrowX + 34, slotY);
            widgets.add(Widgets.createArrow(new Point(arrowX, slotY)));
            widgets.add(Widgets.createResultSlotBackground(output));
            widgets.add(Widgets.createSlot(output).entries(display.getOutputEntries().getFirst()).disableBackground().markOutput());
            if (!display.details.isEmpty()) {
                widgets.add(Widgets.createDrawableWidget((graphics, mouseX, mouseY, delta) -> {
                    var font = Minecraft.getInstance().font;
                    int color = REIRuntime.getInstance().isDarkThemeEnabled() ? 0xFFE0E0E0 : 0xFF404040;
                    graphics.drawWordWrap(font, display.details.get(0), bounds.x + 6, bounds.y + 32, bounds.width - 12, color);
                    graphics.drawWordWrap(font, display.details.get(1), bounds.x + 6, bounds.y + 51, bounds.width - 12, color);
                }));
            }
            return widgets;
        }
    }
}
