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

public final class KineticBootsConversionRecipe extends CustomRecipe {
    public static final RecipeSerializer<KineticBootsConversionRecipe> SERIALIZER =
        new SimpleCraftingRecipeSerializer<>(KineticBootsConversionRecipe::new);

    private KineticBootsConversionRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !reinforcedBoots(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack boots = reinforcedBoots(input);
        return boots.isEmpty() ? ItemStack.EMPTY
            : ProgressionBootsItem.convert(boots, BuiltInRegistries.ITEM.get(StepEquipment.BOOTS));
    }

    private static ItemStack reinforcedBoots(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return ItemStack.EMPTY;
        }
        ItemStack boots = ItemStack.EMPTY;
        boolean emptyCore = false;
        for (ItemStack stack : input.items()) {
            if (ProgressionBootsItem.isReinforced(stack)) {
                boots = stack;
            } else if (stack.getItem() instanceof KineticCoreItem && KineticCoreItem.charge(stack) == 0) {
                emptyCore = true;
            }
        }
        return emptyCore ? boots : ItemStack.EMPTY;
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
