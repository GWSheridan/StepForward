package io.github.gwsheridan.stepforward.minecraft.equipment;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.WritableRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class StepEquipment {
    public static final ResourceLocation MECHANICAL_BOOTS =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "mechanical_boots");
    public static final ResourceLocation PADDED_SOLES =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "padded_soles");
    public static final ResourceLocation APPLY_PADDED_SOLES =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "apply_padded_soles");
    public static final ResourceLocation REINFORCED_BOOTS =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "reinforced_boots");
    public static final ResourceLocation JUMP_SPRING =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "jump_spring");
    public static final ResourceLocation APPLY_JUMP_SPRING =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "apply_jump_spring");
    public static final ResourceLocation BOOTS = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_boots");
    public static final ResourceLocation KINETIC_BOOTS_CONVERSION =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_boots_conversion");
    public static final ResourceLocation QUANTUM_BOOTS =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "quantum_boots");
    public static final ResourceLocation ASCENDANT_BOOTS =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_boots");
    public static final ResourceLocation CORE = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_core");
    public static final ResourceLocation WORKBENCH = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_workbench");
    public static final ResourceLocation CHARGER = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_charger");
    public static final ResourceLocation ANALYSER = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "momentum_analyser");
    public static final ResourceLocation CALIBRATION =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic_calibration_station");
    public static final ResourceLocation ASSEMBLY =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_assembly_station");
    public static final ResourceLocation ASSEMBLY_RECIPE =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_assembly");
    public static final ResourceLocation ASCENDANT_BOOTS_UPGRADE =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_boots_upgrade");
    public static final ResourceLocation WORKBENCH_RECIPE =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "workbench_upgrade");
    public static final ResourceLocation MATRIX = ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_matrix");
    public static final ResourceLocation CHESTPLATE =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_chestplate");
    public static final ResourceLocation ASCENDANT_LEGGINGS =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_leggings");
    public static final ResourceLocation ASCENDANT_HELMET =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant_helmet");
    public static final ResourceLocation GRAPPLING_MODULE =
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "grappling_module");
    public static final ResourceKey<ArmorMaterial> MATERIAL = ResourceKey.create(Registries.ARMOR_MATERIAL,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "kinetic"));
    public static final ResourceKey<ArmorMaterial> QUANTUM_MATERIAL = ResourceKey.create(Registries.ARMOR_MATERIAL,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "quantum"));
    public static final ResourceKey<ArmorMaterial> MECHANICAL_MATERIAL = ResourceKey.create(Registries.ARMOR_MATERIAL,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "mechanical"));
    public static final ResourceKey<ArmorMaterial> REINFORCED_MATERIAL = ResourceKey.create(Registries.ARMOR_MATERIAL,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "reinforced"));
    public static final ResourceKey<ArmorMaterial> ASCENDANT_MATERIAL = ResourceKey.create(Registries.ARMOR_MATERIAL,
        ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, "ascendant"));
    public static final ResourceKey<ArmorMaterial> ASCENDANT_BOOTS_MATERIAL =
        ResourceKey.create(Registries.ARMOR_MATERIAL, ASCENDANT_BOOTS);
    public static final ResourceKey<ArmorMaterial> ASCENDANT_HELMET_MATERIAL =
        ResourceKey.create(Registries.ARMOR_MATERIAL, ASCENDANT_HELMET);

    private StepEquipment() {}

    public static ArmorMaterial mechanicalMaterial() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 1), 12, SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(Items.COPPER_INGOT), List.of(new ArmorMaterial.Layer(MECHANICAL_MATERIAL.location())),
            0.0F, 0.0F);
    }

    public static Item mechanicalBoots() {
        return new ProgressionBootsItem(materialHolder(MECHANICAL_MATERIAL), 12);
    }

    public static ArmorMaterial reinforcedMaterial() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 2), 12, SoundEvents.ARMOR_EQUIP_IRON,
            () -> Ingredient.of(Items.IRON_INGOT), List.of(new ArmorMaterial.Layer(REINFORCED_MATERIAL.location())),
            0.0F, 0.0F);
    }

    public static Item reinforcedBoots() {
        return new ProgressionBootsItem(materialHolder(REINFORCED_MATERIAL), 16);
    }

    public static Item jumpSpring() {
        return new Item(new Item.Properties().component(DataComponents.LORE,
            new ItemLore(List.of(Component.translatable("item.stepforward.jump_spring.use")))));
    }

    public static Item paddedSoles() {
        return new Item(new Item.Properties().component(DataComponents.LORE,
            new ItemLore(List.of(Component.translatable("item.stepforward.padded_soles.use")))));
    }

    public static ArmorMaterial material() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 2), 13, SoundEvents.ARMOR_EQUIP_IRON,
            () -> Ingredient.of(Items.COPPER_INGOT), List.of(new ArmorMaterial.Layer(MATERIAL.location())),
            0.0F, 0.0F);
    }

    public static Item boots() {
        return new KineticBootsItem(materialHolder(MATERIAL), 21);
    }

    public static ArmorMaterial quantumMaterial() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 2), 15, SoundEvents.ARMOR_EQUIP_IRON,
            () -> Ingredient.of(Items.AMETHYST_SHARD), List.of(new ArmorMaterial.Layer(QUANTUM_MATERIAL.location())),
            0.0F, 0.0F);
    }

    public static Item quantumBoots() {
        return new KineticBootsItem(materialHolder(QUANTUM_MATERIAL), 28);
    }

    public static ArmorMaterial ascendantBootsMaterial() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS, 3), 13, SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Ingredient.of(Items.NETHERITE_SCRAP), List.of(new ArmorMaterial.Layer(ASCENDANT_BOOTS)),
            2.0F, 0.0F);
    }

    public static Item ascendantBoots() {
        return new KineticBootsItem(materialHolder(ASCENDANT_BOOTS_MATERIAL), 34);
    }

    private static net.minecraft.core.Holder<ArmorMaterial> materialHolder(ResourceKey<ArmorMaterial> material) {
        var registry = BuiltInRegistries.ARMOR_MATERIAL;
        return registry.getHolder(material).orElseGet(() ->
            ((WritableRegistry<ArmorMaterial>) registry).createRegistrationLookup().getOrThrow(material));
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

    public static BlockEntityType<KineticChargerEntity> chargerEntityType() {
        return chargerEntityType(KineticChargerEntity::new);
    }

    public static BlockEntityType<KineticChargerEntity> chargerEntityType(BiFunction<BlockPos, BlockState, KineticChargerEntity> factory) {
        return BlockEntityType.Builder.of(factory::apply, BuiltInRegistries.BLOCK.get(CHARGER)).build(null);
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

    public static Block assembly() {
        return new AssemblyStationBlock(BlockBehaviour.Properties.of()
            .strength(5.0F).sound(SoundType.METAL).requiresCorrectToolForDrops());
    }

    public static Item assemblyItem() {
        return new BlockItem(BuiltInRegistries.BLOCK.get(ASSEMBLY), new Item.Properties());
    }

    public static Item matrix() {
        return new Item(new Item.Properties());
    }

    public static ArmorMaterial ascendantMaterial() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6), 13,
            SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Ingredient.of(Items.NETHERITE_SCRAP), List.of(new ArmorMaterial.Layer(ASCENDANT_MATERIAL.location())),
            2.0F, 0.0F);
    }

    public static Item chestplate() {
        return new AscendantChestplateItem(materialHolder(ASCENDANT_MATERIAL));
    }

    public static Item ascendantLeggings() {
        return new AscendantLeggingsItem(materialHolder(ASCENDANT_MATERIAL));
    }

    public static ArmorMaterial ascendantHelmetMaterial() {
        return new ArmorMaterial(Map.of(ArmorItem.Type.HELMET, 3), 13, SoundEvents.ARMOR_EQUIP_NETHERITE,
            () -> Ingredient.of(Items.NETHERITE_SCRAP), List.of(new ArmorMaterial.Layer(ASCENDANT_HELMET)),
            2.0F, 0.0F);
    }

    public static Item ascendantHelmet() {
        return new AscendantHelmetItem(materialHolder(ASCENDANT_HELMET_MATERIAL));
    }

    public static Item grapplingModule() {
        return new GrapplingModuleItem(new Item.Properties().stacksTo(1));
    }
}
