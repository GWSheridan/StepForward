package io.github.gwsheridan.stepforward.minecraft.equipment;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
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
        if (boots.isEmpty()) {
            return ItemStack.EMPTY;
        }

        var reinforced = BuiltInRegistries.ITEM.get(StepEquipment.REINFORCED_BOOTS);
        ItemStack result = boots.transmuteCopy(reinforced, 1);
        var carried = result.get(DataComponents.ATTRIBUTE_MODIFIERS);
        // Padding can materialize the original base armor in the stack's component.
        if (carried != null && carried.modifiers().contains(baseArmor(boots.getItem()))) {
            var upgraded = baseArmor(reinforced);
            result.set(DataComponents.ATTRIBUTE_MODIFIERS,
                carried.withModifierAdded(upgraded.attribute(), upgraded.modifier(), upgraded.slot()));
        }
        return result;
    }

    private static ItemAttributeModifiers.Entry baseArmor(Item boots) {
        return boots.getDefaultAttributeModifiers().modifiers().stream()
            .filter(entry -> entry.attribute().equals(Attributes.ARMOR)).findFirst().orElseThrow();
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
