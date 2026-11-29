package io.github.gwsheridan.stepforward.minecraft.client.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipeManager;
import dev.emi.emi.api.stack.EmiStack;
import io.github.gwsheridan.stepforward.minecraft.ModpackPlaytest;
import io.github.gwsheridan.stepforward.minecraft.client.emi.StepForwardEmiPlugin.StationRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class EmiPlaytest implements ModpackPlaytest.ViewerPlaytest {
    private static final KineticUpgrade STEP = KineticUpgrade.STEP_HEIGHT;
    private static final KineticUpgrade IMPACT = KineticUpgrade.IMPACT_ABSORPTION;
    private static final KineticUpgrade EFFICIENCY = KineticUpgrade.ENERGY_EFFICIENCY;
    private long openedAt;

    @Override
    public boolean checkDefaults() {
        var recipes = EmiApi.getRecipeManager();
        var matrix = recipe(recipes, StepEquipment.MATRIX);
        var impact = recipe(recipes, IMPACT.recipeId());
        if (matrix == null || impact == null) {
            return false;
        }
        require(recipes.getRecipes(impact.getCategory()).size() == 3 && hasUpgrade(impact, 3, IMPACT, 20)
            && hasUpgrade(recipe(recipes, STEP.recipeId()), 4, STEP, 25), "default Workbench upgrades appeared");
        require(recipes.getRecipes(matrix.getCategory()).size() == 2 && matrix.getInputs().size() == 3,
            "default Assembly recipes appeared");
        require(matrix.getCategory().getName().getString().equals("Ascendant Assembly")
            && impact.getCategory().getName().getString().equals("Kinetic Workbench"), "EMI category names were translated");
        System.out.println("STEP_FORWARD_TEST PASS emi_default_recipes assembly=2 workbench=3");
        return true;
    }

    @Override
    public boolean check(Minecraft game, int stage, int expectedCost, int expectedStrength) {
        var recipes = EmiApi.getRecipeManager();
        var matrix = recipe(recipes, StepEquipment.MATRIX);
        var step = recipe(recipes, STEP.recipeId());
        var expectedIngredients = stage == 0 ? Set.of(Items.QUARTZ, Items.RAW_GOLD) : Set.of(Items.ECHO_SHARD);
        if (!hasUpgrade(step, expectedCost, STEP, expectedStrength) || matrix == null || matrix.getInputs().size() != 1
            || !matrix.getInputs().getFirst().getEmiStacks().stream().map(EmiStack::getItemStack).map(ItemStack::getItem)
                .collect(Collectors.toSet()).equals(expectedIngredients)) {
            return false;
        }
        if (openedAt == 0) {
            require(recipes.getRecipe(IMPACT.recipeId()) == null && recipes.getRecipes(step.getCategory()).size() == 2,
                "disabled Impact Absorption disappeared from EMI");
            require(hasUpgrade(recipe(recipes, EFFICIENCY.recipeId()), 3, EFFICIENCY, 40), "Efficiency override appeared");
            require(recipes.getRecipes(matrix.getCategory()).size() == 2 && recipe(recipes, StepEquipment.CHESTPLATE) != null
                && output(matrix).is(BuiltInRegistries.ITEM.get(StepEquipment.MATRIX)), "Assembly outputs");
            var displayed = stage == 0 ? matrix : step;
            var station = BuiltInRegistries.ITEM.get(stage == 0 ? StepEquipment.ASSEMBLY : StepEquipment.WORKBENCH);
            require(recipes.getWorkstations(displayed.getCategory()).stream().flatMap(entry -> entry.getEmiStacks().stream())
                .anyMatch(stack -> stack.getItemStack().is(station)), "station registered as a workstation");
            EmiApi.displayUses(EmiStack.of(station));
            EmiApi.focusRecipe(displayed);
            openedAt = System.nanoTime();
            return false;
        }
        require(game.screen != null && game.screen.getClass().getName().equals("dev.emi.emi.screen.RecipeScreen"),
            "station uses opened the EMI recipe screen");
        if (System.nanoTime() - openedAt < 1_000_000_000L) {
            return false;
        }
        if (Boolean.getBoolean("stepforward.captureProof")) {
            String name = stage == 0 ? "emi-assembly.png" : "emi-workbench.png";
            Screenshot.grab(game.gameDirectory, name, game.getMainRenderTarget(), message -> System.out.println(message.getString()));
        }
        game.setScreen(null);
        openedAt = 0;
        String ingredients = stage == 0 ? "quartz/raw_gold" : "echo_shard";
        System.out.println("STEP_FORWARD_TEST PASS emi_recipes assembly_tag=" + ingredients
            + " impact=hidden efficiency=3/40 step=" + expectedCost + "/" + expectedStrength);
        return true;
    }

    private static StationRecipe recipe(EmiRecipeManager manager, ResourceLocation id) {
        return manager.getRecipe(id) instanceof StationRecipe recipe ? recipe : null;
    }

    private static boolean hasUpgrade(StationRecipe recipe, int cost, KineticUpgrade upgrade, int strength) {
        return recipe != null && recipe.getInputs().size() == 2
            && recipe.details.get(0).getString().startsWith(cost + " KE ")
            && recipe.details.get(1).equals(upgrade.description(strength))
            && upgrade.installedStrength(output(recipe)) == strength;
    }

    private static ItemStack output(StationRecipe recipe) {
        return recipe.getOutputs().getFirst().getItemStack();
    }

    private static void require(boolean condition, String description) {
        if (!condition) {
            throw new IllegalStateException("EMI test: " + description);
        }
    }
}
