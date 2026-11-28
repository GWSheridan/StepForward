package io.github.gwsheridan.stepforward.minecraft.equipment;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

public record AssemblyRecipe(ShapelessRecipe recipe) implements Recipe<CraftingInput> {
    public static final RecipeType<AssemblyRecipe> TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return StepEquipment.ASSEMBLY_RECIPE.toString();
        }
    };

    public static final RecipeSerializer<AssemblyRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<AssemblyRecipe> codec =
            RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(AssemblyRecipe::new, AssemblyRecipe::recipe);
        private final StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> stream =
            RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(AssemblyRecipe::new, AssemblyRecipe::recipe);

        @Override
        public MapCodec<AssemblyRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AssemblyRecipe> streamCodec() {
            return stream;
        }
    };

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return recipe.matches(input, level);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return recipe.assemble(input, registries);
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return recipe.getRemainingItems(input);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return recipe.canCraftInDimensions(width, height);
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return recipe.getResultItem(registries);
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return recipe.getIngredients();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<?> getType() {
        return TYPE;
    }
}
