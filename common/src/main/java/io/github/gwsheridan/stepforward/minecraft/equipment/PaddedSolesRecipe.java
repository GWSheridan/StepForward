package io.github.gwsheridan.stepforward.minecraft.equipment;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

public final class PaddedSolesRecipe extends CustomRecipe {
    public static final RecipeSerializer<PaddedSolesRecipe> SERIALIZER =
        new SimpleCraftingRecipeSerializer<>(PaddedSolesRecipe::new);

    private PaddedSolesRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !unpaddedBoots(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack boots = unpaddedBoots(input);
        return boots.isEmpty() ? ItemStack.EMPTY : ProgressionBootsItem.addPaddedSoles(boots);
    }

    private static ItemStack unpaddedBoots(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return ItemStack.EMPTY;
        }
        var soles = BuiltInRegistries.ITEM.get(StepEquipment.PADDED_SOLES);
        ItemStack boots = ItemStack.EMPTY;
        boolean hasSoles = false;
        for (ItemStack stack : input.items()) {
            if (stack.getItem() instanceof ProgressionBootsItem && !ProgressionBootsItem.hasPaddedSoles(stack)) {
                boots = stack;
            } else if (stack.is(soles)) {
                hasSoles = true;
            }
        }
        return hasSoles ? boots : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
