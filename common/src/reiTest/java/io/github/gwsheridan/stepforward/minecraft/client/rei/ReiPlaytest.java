package io.github.gwsheridan.stepforward.minecraft.client.rei;

import io.github.gwsheridan.stepforward.minecraft.ModpackPlaytest;
import io.github.gwsheridan.stepforward.minecraft.client.rei.StepForwardReiPlugin.StationDisplay;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import me.shedaniel.rei.api.client.gui.screen.DisplayScreen;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.view.ViewSearchBuilder;
import me.shedaniel.rei.api.common.plugins.PluginManager;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ReiPlaytest implements ModpackPlaytest.ViewerPlaytest {
    private static final KineticUpgrade STEP = KineticUpgrade.STEP_HEIGHT;
    private static final KineticUpgrade IMPACT = KineticUpgrade.IMPACT_ABSORPTION;
    private static final KineticUpgrade EFFICIENCY = KineticUpgrade.ENERGY_EFFICIENCY;
    private long openedAt;

    @Override
    public boolean checkDefaults() {
        var registry = DisplayRegistry.getInstance();
        var workbench = registry.get(StepForwardReiPlugin.WORKBENCH);
        var assembly = registry.get(StepForwardReiPlugin.ASSEMBLY);
        var matrix = display(assembly, StepEquipment.MATRIX);
        var impact = display(workbench, IMPACT.recipeId());
        if (PluginManager.areAnyReloading() || impact == null || matrix == null) {
            return false;
        }
        require(workbench.size() == 3 && hasUpgrade(impact, 3, IMPACT, 20)
            && hasUpgrade(display(workbench, STEP.recipeId()), 4, STEP, 25), "default Workbench displayed all three upgrades");
        require(assembly.size() == 2 && matrix.getInputEntries().size() == 3, "default Assembly recipes displayed");
        System.out.println("STEP_FORWARD_TEST PASS rei_default_recipes assembly=2 workbench=3");
        return true;
    }

    @Override
    public boolean check(Minecraft game, int stage, int expectedCost, int expectedStrength) {
        var registry = DisplayRegistry.getInstance();
        var workbench = registry.get(StepForwardReiPlugin.WORKBENCH);
        var assembly = registry.get(StepForwardReiPlugin.ASSEMBLY);
        var step = display(workbench, STEP.recipeId());
        var matrix = display(assembly, StepEquipment.MATRIX);
        var expectedIngredients = stage == 0 ? Set.of(Items.QUARTZ, Items.RAW_GOLD) : Set.of(Items.ECHO_SHARD);
        if (PluginManager.areAnyReloading() || !hasUpgrade(step, expectedCost, STEP, expectedStrength)
            || matrix == null || matrix.getInputEntries().size() != 1
            || !matrix.getInputEntries().getFirst().stream().map(entry -> ((ItemStack) entry.getValue()).getItem())
                .collect(Collectors.toSet()).equals(expectedIngredients)) {
            return false;
        }
        var category = stage == 0 ? StepForwardReiPlugin.ASSEMBLY : StepForwardReiPlugin.WORKBENCH;
        if (openedAt == 0) {
            require(workbench.size() == 2 && display(workbench, IMPACT.recipeId()) == null,
                "disabled Impact Absorption was removed from REI");
            require(hasUpgrade(display(workbench, EFFICIENCY.recipeId()), 3, EFFICIENCY, 40), "REI displayed the Efficiency override");
            require(assembly.size() == 2 && display(assembly, StepEquipment.CHESTPLATE) != null
                && output(matrix).is(BuiltInRegistries.ITEM.get(StepEquipment.MATRIX)), "Assembly outputs");
            var station = stage == 0 ? StepEquipment.ASSEMBLY : StepEquipment.WORKBENCH;
            require(ViewSearchBuilder.builder().addUsagesFor(EntryStacks.of(BuiltInRegistries.ITEM.get(station)))
                .filterCategory(category).open(), "station uses opened the REI category");
            openedAt = System.nanoTime();
            return false;
        }
        require(game.screen instanceof DisplayScreen screen && screen.getCurrentCategoryId().equals(category), "REI recipe screen opened");
        if (System.nanoTime() - openedAt < 1_000_000_000L) {
            return false;
        }
        if (Boolean.getBoolean("stepforward.captureProof")) {
            String name = stage == 0 ? "rei-assembly.png" : "rei-workbench.png";
            Screenshot.grab(game.gameDirectory, name, game.getMainRenderTarget(), message -> System.out.println(message.getString()));
        }
        game.setScreen(null);
        openedAt = 0;
        String ingredients = stage == 0 ? "quartz/raw_gold" : "echo_shard";
        System.out.println("STEP_FORWARD_TEST PASS rei_recipes assembly_tag=" + ingredients
            + " impact=hidden efficiency=3/40 step=" + expectedCost + "/" + expectedStrength);
        return true;
    }

    private static boolean hasUpgrade(StationDisplay display, int cost, KineticUpgrade upgrade, int strength) {
        return display != null && display.getInputEntries().size() == 2
            && display.details.get(0).getString().startsWith(cost + " KE ")
            && display.details.get(1).equals(upgrade.description(strength))
            && upgrade.installedStrength(output(display)) == strength;
    }

    private static StationDisplay display(List<StationDisplay> displays, ResourceLocation id) {
        return displays.stream().filter(entry -> entry.getDisplayLocation().orElseThrow().equals(id)).findFirst().orElse(null);
    }

    private static ItemStack output(StationDisplay display) {
        return (ItemStack) display.getOutputEntries().getFirst().getFirst().getValue();
    }

    private static void require(boolean condition, String description) {
        if (!condition) {
            throw new IllegalStateException("REI test: " + description);
        }
    }
}
