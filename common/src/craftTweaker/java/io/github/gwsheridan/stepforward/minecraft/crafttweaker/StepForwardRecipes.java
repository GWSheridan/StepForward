package io.github.gwsheridan.stepforward.minecraft.crafttweaker;

import com.blamejared.crafttweaker.api.CraftTweakerAPI;
import com.blamejared.crafttweaker.api.action.base.IRuntimeAction;
import com.blamejared.crafttweaker.api.annotation.ZenRegister;
import com.blamejared.crafttweaker.api.bracket.custom.RecipeTypeBracketHandler;
import com.blamejared.crafttweaker.api.data.MapData;
import com.blamejared.crafttweaker.api.data.op.IDataOps;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchUpgradeRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.apache.logging.log4j.Logger;
import org.openzen.zencode.java.ZenCodeType;

@ZenRegister
@ZenCodeType.Name("mods.stepforward.StepForwardRecipes")
public final class StepForwardRecipes {
    private StepForwardRecipes() {}

    @ZenCodeType.Method
    public static void setAssemblyRecipe(String id, MapData definition) {
        var recipe = AssemblyRecipe.SERIALIZER.codec().codec()
            .parse(IDataOps.INSTANCE.withTagAddingRegistryAccess(), definition)
            .getOrThrow(IllegalArgumentException::new);
        if (recipe.getIngredients().size() > AssemblyMenu.INGREDIENTS) {
            throw new IllegalArgumentException("An Assembly Station recipe accepts at most " + AssemblyMenu.INGREDIENTS + " ingredients");
        }
        setRecipe(ResourceLocation.parse(id), recipe);
    }

    @ZenCodeType.Method
    public static void setWorkbenchUpgrade(MapData definition) {
        var recipe = WorkbenchUpgradeRecipe.SERIALIZER.codec().codec()
            .parse(IDataOps.INSTANCE.withTagAddingRegistryAccess(), definition)
            .getOrThrow(IllegalArgumentException::new);
        setRecipe(recipe.upgrade().recipeId(), recipe);
    }

    private static void setRecipe(ResourceLocation id, Recipe<?> recipe) {
        var manager = RecipeTypeBracketHandler.getOrDefault(recipe.getType());
        CraftTweakerAPI.apply(new IRuntimeAction() {
            @Override
            public boolean validate(Logger logger) {
                var existing = manager.getRecipeList().get(id);
                if (existing != null && existing.value().getType() != recipe.getType()) {
                    logger.error("Cannot set Step Forward recipe '{}': the ID belongs to another recipe type", id);
                    return false;
                }
                return true;
            }

            @Override
            public void apply() {
                var recipes = manager.getRecipeList();
                // RecipeManager keeps separate indexes by type and name.
                recipes.remove(id);
                recipes.add(id, new RecipeHolder<>(id, recipe));
            }

            @Override
            public String describe() {
                return "Setting " + recipe.getType() + " recipe " + id;
            }

            @Override
            public String systemName() {
                return "Step Forward";
            }
        });
    }
}
