package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.util.List;
import java.util.Map;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public final class StepEquipment {
    public static final ResourceLocation BOOTS = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_boots");
    public static final ResourceLocation CORE = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_core");
    public static final ResourceLocation WORKBENCH = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_workbench");
    public static final ResourceLocation CHARGER = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_charger");
    public static final ResourceLocation ANALYSER = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "momentum_analyser");
    public static final ResourceLocation CALIBRATION =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_calibration_station");
    public static final ResourceKey<ArmorMaterial> MATERIAL = ResourceKey.create(Registries.ARMOR_MATERIAL,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic"));

    private StepEquipment() {}

    public static ArmorMaterial material() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 2), 13, SoundEvents.ARMOR_EQUIP_IRON,
            () -> Ingredient.of(Items.COPPER_INGOT), List.of(new ArmorMaterial.Layer(MATERIAL.location())),
            0.0F, 0.0F);
    }

    public static Item boots() {
        var registry = BuiltInRegistries.ARMOR_MATERIAL;
        var holder = registry.getHolder(MATERIAL).orElseGet(() ->
            ((WritableRegistry<ArmorMaterial>) registry).createRegistrationLookup().getOrThrow(MATERIAL));
        return new KineticBootsItem(holder);
    }

    public static Item core() {
        return new KineticCoreItem(new Item.Properties().stacksTo(1));
    }

    public static Block workbench() {
        return new KineticWorkbenchBlock(BlockBehaviour.Properties.of()
            .strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    public static Item workbenchItem() {
        return new BlockItem(BuiltInRegistries.BLOCK.get(WORKBENCH), new Item.Properties());
    }

    public static Block charger() {
        return new KineticChargerBlock(BlockBehaviour.Properties.of()
            .strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    public static Item chargerItem() {
        return new BlockItem(BuiltInRegistries.BLOCK.get(CHARGER), new Item.Properties());
    }

    public static Block analyser() {
        return new MomentumAnalyserBlock(BlockBehaviour.Properties.of()
            .strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    public static Item analyserItem() {
        return new BlockItem(BuiltInRegistries.BLOCK.get(ANALYSER), new Item.Properties());
    }

    public static Block calibration() {
        return new CalibrationStationBlock(BlockBehaviour.Properties.of()
            .strength(3.5F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    public static Item calibrationItem() {
        return new BlockItem(BuiltInRegistries.BLOCK.get(CALIBRATION), new Item.Properties());
    }
}
