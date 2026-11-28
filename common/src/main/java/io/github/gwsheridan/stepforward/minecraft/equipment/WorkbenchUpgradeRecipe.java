package io.github.gwsheridan.stepforward.minecraft.equipment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public record WorkbenchUpgradeRecipe(KineticUpgrade upgrade, int installationKe, int strength, boolean enabled)
    implements Recipe<CraftingInput> {
    public static final RecipeType<WorkbenchUpgradeRecipe> TYPE = new RecipeType<>() {
        @Override
        public String toString() {
            return StepEquipment.WORKBENCH_RECIPE.toString();
        }
    };

    public static final RecipeSerializer<WorkbenchUpgradeRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<WorkbenchUpgradeRecipe> codec = RecordCodecBuilder.<WorkbenchUpgradeRecipe>mapCodec(instance ->
            instance.group(
                StringRepresentable.fromEnum(KineticUpgrade::values).fieldOf("upgrade").forGetter(WorkbenchUpgradeRecipe::upgrade),
                Codec.intRange(0, 10_000).fieldOf("installation_ke").forGetter(WorkbenchUpgradeRecipe::installationKe),
                Codec.intRange(0, 100).fieldOf("strength").forGetter(WorkbenchUpgradeRecipe::strength),
                Codec.BOOL.optionalFieldOf("enabled", true).forGetter(WorkbenchUpgradeRecipe::enabled)
            ).apply(instance, WorkbenchUpgradeRecipe::new)).validate(recipe -> recipe.upgrade.validStrength(recipe.strength)
                ? DataResult.success(recipe) : DataResult.error(() -> "Step Height strength must be a multiple of 5 from 5 to 100"));
        private final StreamCodec<RegistryFriendlyByteBuf, WorkbenchUpgradeRecipe> stream = StreamCodec.of(
            (buffer, recipe) -> {
                buffer.writeEnum(recipe.upgrade);
                buffer.writeVarInt(recipe.installationKe);
                buffer.writeVarInt(recipe.strength);
                buffer.writeBoolean(recipe.enabled);
            },
            buffer -> new WorkbenchUpgradeRecipe(buffer.readEnum(KineticUpgrade.class), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readBoolean())
        );

        @Override
        public MapCodec<WorkbenchUpgradeRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WorkbenchUpgradeRecipe> streamCodec() {
            return stream;
        }
    };

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (!enabled || input.size() != 2 || upgrade != KineticUpgrade.fromModule(input.getItem(1))) {
            return false;
        }
        ItemStack boots = input.getItem(0);
        return KineticUpgrade.supports(boots) && !upgrade.isInstalled(boots);
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return upgrade.install(input.getItem(0), strength);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 2 && height >= 1;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return enabled ? upgrade.install(new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS)), strength) : ItemStack.EMPTY;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.of(Ingredient.EMPTY, Ingredient.of(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS)),
            Ingredient.of(upgrade.moduleStack()));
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
