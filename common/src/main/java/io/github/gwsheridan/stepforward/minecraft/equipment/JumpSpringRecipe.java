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

public final class JumpSpringRecipe extends CustomRecipe {
    public static final RecipeSerializer<JumpSpringRecipe> SERIALIZER =
        new SimpleCraftingRecipeSerializer<>(JumpSpringRecipe::new);

    private JumpSpringRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !bootsWithoutSpring(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack boots = bootsWithoutSpring(input);
        return boots.isEmpty() ? ItemStack.EMPTY : ProgressionBootsItem.addJumpSpring(boots);
    }

    private static ItemStack bootsWithoutSpring(CraftingInput input) {
        if (input.ingredientCount() != 2) {
            return ItemStack.EMPTY;
        }
        var spring = BuiltInRegistries.ITEM.get(StepEquipment.JUMP_SPRING);
        ItemStack boots = ItemStack.EMPTY;
        boolean hasSpring = false;
        for (ItemStack stack : input.items()) {
            if (ProgressionBootsItem.isReinforced(stack) && !ProgressionBootsItem.hasJumpSpring(stack)) {
                boots = stack;
            } else if (stack.is(spring)) {
                hasSpring = true;
            }
        }
        return hasSpring ? boots : ItemStack.EMPTY;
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
