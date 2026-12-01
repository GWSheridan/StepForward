package io.github.gwsheridan.stepforward.minecraft.equipment;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

public final class QuantumBootsRecipe extends CustomRecipe {
    public static final RecipeSerializer<QuantumBootsRecipe> SERIALIZER =
        new SimpleCraftingRecipeSerializer<>(QuantumBootsRecipe::new);

    private QuantumBootsRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !kineticBoots(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack boots = kineticBoots(input);
        return boots.isEmpty() ? ItemStack.EMPTY
            : ProgressionBootsItem.convert(boots, BuiltInRegistries.ITEM.get(StepEquipment.QUANTUM_BOOTS));
    }

    private static ItemStack kineticBoots(CraftingInput input) {
        if (input.ingredientCount() != 3) {
            return ItemStack.EMPTY;
        }
        var kinetic = BuiltInRegistries.ITEM.get(StepEquipment.BOOTS);
        ItemStack boots = ItemStack.EMPTY;
        boolean echoShard = false;
        boolean enderPearl = false;
        for (ItemStack stack : input.items()) {
            if (stack.is(kinetic)) {
                boots = stack;
            } else if (stack.is(Items.ECHO_SHARD)) {
                echoShard = true;
            } else if (stack.is(Items.ENDER_PEARL)) {
                enderPearl = true;
            }
        }
        return echoShard && enderPearl ? boots : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
