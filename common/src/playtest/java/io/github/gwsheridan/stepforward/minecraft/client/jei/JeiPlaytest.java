package io.github.gwsheridan.stepforward.minecraft.client.jei;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

@JeiPlugin
public final class JeiPlaytest implements IModPlugin {
    private static final KineticUpgrade STEP = KineticUpgrade.STEP_HEIGHT;
    private static final KineticUpgrade IMPACT = KineticUpgrade.IMPACT_ABSORPTION;
    private static final KineticUpgrade EFFICIENCY = KineticUpgrade.ENERGY_EFFICIENCY;
    private static IJeiRuntime runtime;
    private static boolean sawDefaultImpact;
    private static int openedCost;
    private static long openedAt;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "jei_playtest");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime available) {
        runtime = available;
        sawDefaultImpact |= available.getRecipeManager().createRecipeLookup(StepForwardJeiPlugin.WORKBENCH).get()
            .anyMatch(holder -> holder.value().upgrade() == IMPACT && holder.value().strength() == 20);
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }

    public static boolean check(Minecraft game, int expectedCost, int expectedStrength) {
        if (runtime == null) {
            return false;
        }
        var manager = runtime.getRecipeManager();
        var workbenchType = StepForwardJeiPlugin.WORKBENCH;
        var upgrades = manager.createRecipeLookup(workbenchType).includeHidden().get().toList();
        var step = upgrades.stream().filter(holder -> holder.value().upgrade() == STEP).findFirst().orElse(null);
        if (step == null || step.value().installationKe() != expectedCost || step.value().strength() != expectedStrength) {
            return false;
        }
        if (openedCost != expectedCost) {
            require(Boolean.getBoolean("stepforward.craftTweakerTest") || !game.hasSingleplayerServer() || sawDefaultImpact,
                "default Impact Absorption was visible before the override");
            require(upgrades.size() == 2 && upgrades.stream().noneMatch(holder -> holder.value().upgrade() == IMPACT),
                "disabled Impact Absorption was absent from JEI");
            var efficiency = upgrades.stream().filter(holder -> holder.value().upgrade() == EFFICIENCY).findFirst().orElseThrow();
            require(efficiency.value().installationKe() == 3 && efficiency.value().strength() == 40, "efficiency override");
            require(output(slots(workbenchType, efficiency)).mapToInt(EFFICIENCY::installedStrength).findFirst().orElse(-1) == 40,
                "Efficiency output boots carried the configured effect");
            var upgradeSlots = slots(workbenchType, step);
            require(upgradeSlots.getSlotViews(RecipeIngredientRole.INPUT).size() == 2
                && output(upgradeSlots).mapToInt(KineticUpgrade::stepHeightBonus).findFirst().orElse(-1) == expectedStrength,
                "Step Height output boots carried the configured effect");
            var assemblyType = StepForwardJeiPlugin.ASSEMBLY;
            var assembly = manager.createRecipeLookup(assemblyType).get().toList();
            var matrix = assembly.stream().filter(holder -> holder.id().equals(StepEquipment.MATRIX)).findFirst().orElseThrow();
            require(assembly.stream().anyMatch(holder -> holder.id().equals(StepEquipment.CHESTPLATE)), "chestplate recipe listed");
            var assemblySlots = slots(assemblyType, matrix);
            var inputs = assemblySlots.getSlotViews(RecipeIngredientRole.INPUT);
            require(inputs.size() == 1 && inputs.getFirst().getItemStacks().map(ItemStack::getItem).collect(Collectors.toSet())
                .equals(Set.of(Items.QUARTZ, Items.RAW_GOLD)), "Assembly Station reflected both datapack tag alternatives");
            require(output(assemblySlots).anyMatch(stack -> stack.is(BuiltInRegistries.ITEM.get(StepEquipment.MATRIX))), "assembly output");
            require(catalyst(assemblyType, StepEquipment.ASSEMBLY) && catalyst(workbenchType, StepEquipment.WORKBENCH), "station catalysts");
            if (expectedCost == 7) {
                runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(assemblyType), List.of(matrix), List.of());
            } else {
                runtime.getRecipesGui().showRecipes(manager.getRecipeCategory(workbenchType), List.of(step), List.of());
            }
            openedCost = expectedCost;
            openedAt = System.nanoTime();
        }
        require(game.screen == runtime.getRecipesGui(), "JEI recipe screen opened");
        if (System.nanoTime() - openedAt < 1_000_000_000L) {
            return false;
        }
        if (Boolean.getBoolean("stepforward.captureProof")) {
            String file = expectedCost == 7 ? "jei-assembly.png" : "jei-workbench.png";
            Screenshot.grab(game.gameDirectory, file, game.getMainRenderTarget(), message -> System.out.println(message.getString()));
        }
        game.setScreen(null);
        System.out.println("STEP_FORWARD_TEST PASS jei_recipes assembly_tag=quartz/raw_gold impact=hidden efficiency=3/40 step="
            + expectedCost + "/" + expectedStrength);
        return true;
    }

    private static <R> IRecipeSlotsView slots(RecipeType<R> type, R recipe) {
        var manager = runtime.getRecipeManager();
        var focuses = runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup();
        return manager.createRecipeLayoutDrawable(manager.getRecipeCategory(type), recipe, focuses).orElseThrow().getRecipeSlotsView();
    }

    private static Stream<ItemStack> output(IRecipeSlotsView slots) {
        return slots.getSlotViews(RecipeIngredientRole.OUTPUT).stream().flatMap(IRecipeSlotView::getItemStacks);
    }

    private static boolean catalyst(RecipeType<?> type, ResourceLocation station) {
        return runtime.getRecipeManager().createRecipeCatalystLookup(type).getItemStack()
            .anyMatch(stack -> stack.is(BuiltInRegistries.ITEM.get(station)));
    }

    private static void require(boolean condition, String label) {
        if (!condition) {
            throw new IllegalStateException("JEI test: " + label);
        }
    }
}
