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

public final class ReinforcedBootsRecipe extends CustomRecipe {
    public static final RecipeSerializer<ReinforcedBootsRecipe> SERIALIZER =
        new SimpleCraftingRecipeSerializer<>(ReinforcedBootsRecipe::new);

    private ReinforcedBootsRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !mechanicalBoots(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack boots = mechanicalBoots(input);
        return boots.isEmpty() ? ItemStack.EMPTY
            : ProgressionBootsItem.convert(boots, BuiltInRegistries.ITEM.get(StepEquipment.REINFORCED_BOOTS));
    }

    private static ItemStack mechanicalBoots(CraftingInput input) {
        if (input.ingredientCount() != 3) {
            return ItemStack.EMPTY;
        }
        ItemStack boots = ItemStack.EMPTY;
        int iron = 0;
        for (ItemStack stack : input.items()) {
            if (ProgressionBootsItem.isMechanical(stack)) {
                boots = stack;
            } else if (stack.is(Items.IRON_INGOT)) {
                iron++;
            }
        }
        return iron == 2 ? boots : ItemStack.EMPTY;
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
