package io.github.gwsheridan.stepforward.fabric;

import io.github.gwsheridan.stepforward.minecraft.AbilityMovement;
import io.github.gwsheridan.stepforward.minecraft.HudSync;
import io.github.gwsheridan.stepforward.minecraft.KineticCues;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import io.github.gwsheridan.stepforward.minecraft.equipment.AccessoriesCore;
import io.github.gwsheridan.stepforward.minecraft.equipment.EquippedCore;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticUpgrade;
import io.github.gwsheridan.stepforward.minecraft.equipment.PaddedSolesRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.JumpSpringRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticBootsConversionRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.QuantumBootsRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.ReinforcedBootsRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.AnalyserMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchUpgradeRecipe;
import io.github.gwsheridan.stepforward.minecraft.equipment.CalibrationMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.ChargerMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchMenu;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;

public final class StepForwardFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        var loader = FabricLoader.getInstance();
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.MATERIAL, StepEquipment.material());
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.ASCENDANT_MATERIAL, StepEquipment.ascendantMaterial());
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.MECHANICAL_MATERIAL, StepEquipment.mechanicalMaterial());
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.REINFORCED_MATERIAL, StepEquipment.reinforcedMaterial());
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.QUANTUM_MATERIAL, StepEquipment.quantumMaterial());
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.ASCENDANT_BOOTS_MATERIAL, StepEquipment.ascendantBootsMaterial());
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.ASCENDANT_HELMET_MATERIAL, StepEquipment.ascendantHelmetMaterial());
        Registry.register(BuiltInRegistries.BLOCK, StepEquipment.WORKBENCH, StepEquipment.workbench());
        Registry.register(BuiltInRegistries.MENU, StepEquipment.WORKBENCH, WorkbenchMenu.TYPE);
        Registry.register(BuiltInRegistries.BLOCK, StepEquipment.CHARGER, StepEquipment.charger());
        boolean hasExternalEnergy = loader.isModLoaded("team_reborn_energy");
        var chargerType = hasExternalEnergy ? StepEquipment.chargerEntityType(FabricChargerEnergy::new) : StepEquipment.chargerEntityType();
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, StepEquipment.CHARGER, chargerType);
        if (hasExternalEnergy) {
            FabricChargerEnergy.register(chargerType);
        }
        Registry.register(BuiltInRegistries.MENU, StepEquipment.CHARGER, ChargerMenu.TYPE);
        Registry.register(BuiltInRegistries.BLOCK, StepEquipment.ANALYSER, StepEquipment.analyser());
        Registry.register(BuiltInRegistries.MENU, StepEquipment.ANALYSER, AnalyserMenu.TYPE);
        Registry.register(BuiltInRegistries.BLOCK, StepEquipment.CALIBRATION, StepEquipment.calibration());
        Registry.register(BuiltInRegistries.MENU, StepEquipment.CALIBRATION, CalibrationMenu.TYPE);
        Registry.register(BuiltInRegistries.BLOCK, StepEquipment.ASSEMBLY, StepEquipment.assembly());
        Registry.register(BuiltInRegistries.MENU, StepEquipment.ASSEMBLY, AssemblyMenu.TYPE);
        Registry.register(BuiltInRegistries.RECIPE_TYPE, StepEquipment.ASSEMBLY_RECIPE, AssemblyRecipe.TYPE);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.ASSEMBLY_RECIPE, AssemblyRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.ASCENDANT_BOOTS_UPGRADE, AssemblyRecipe.BOOT_UPGRADE_SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_TYPE, StepEquipment.WORKBENCH_RECIPE, WorkbenchUpgradeRecipe.TYPE);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.WORKBENCH_RECIPE, WorkbenchUpgradeRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.APPLY_PADDED_SOLES, PaddedSolesRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.REINFORCED_BOOTS, ReinforcedBootsRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.APPLY_JUMP_SPRING, JumpSpringRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.KINETIC_BOOTS_CONVERSION, KineticBootsConversionRecipe.SERIALIZER);
        Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, StepEquipment.QUANTUM_BOOTS, QuantumBootsRecipe.SERIALIZER);
        var mechanicalBoots = Registry.register(BuiltInRegistries.ITEM, StepEquipment.MECHANICAL_BOOTS, StepEquipment.mechanicalBoots());
        var paddedSoles = Registry.register(BuiltInRegistries.ITEM, StepEquipment.PADDED_SOLES, StepEquipment.paddedSoles());
        var reinforcedBoots = Registry.register(BuiltInRegistries.ITEM, StepEquipment.REINFORCED_BOOTS, StepEquipment.reinforcedBoots());
        var jumpSpring = Registry.register(BuiltInRegistries.ITEM, StepEquipment.JUMP_SPRING, StepEquipment.jumpSpring());
        var boots = Registry.register(BuiltInRegistries.ITEM, StepEquipment.BOOTS, StepEquipment.boots());
        var quantumBoots = Registry.register(BuiltInRegistries.ITEM, StepEquipment.QUANTUM_BOOTS, StepEquipment.quantumBoots());
        var ascendantBoots = Registry.register(BuiltInRegistries.ITEM, StepEquipment.ASCENDANT_BOOTS, StepEquipment.ascendantBoots());
        var core = Registry.register(BuiltInRegistries.ITEM, StepEquipment.CORE, StepEquipment.core());
        var workbench = Registry.register(BuiltInRegistries.ITEM, StepEquipment.WORKBENCH, StepEquipment.workbenchItem());
        var charger = Registry.register(BuiltInRegistries.ITEM, StepEquipment.CHARGER, StepEquipment.chargerItem());
        var analyser = Registry.register(BuiltInRegistries.ITEM, StepEquipment.ANALYSER, StepEquipment.analyserItem());
        var calibration = Registry.register(BuiltInRegistries.ITEM, StepEquipment.CALIBRATION, StepEquipment.calibrationItem());
        var assembly = Registry.register(BuiltInRegistries.ITEM, StepEquipment.ASSEMBLY, StepEquipment.assemblyItem());
        var matrix = Registry.register(BuiltInRegistries.ITEM, StepEquipment.MATRIX, StepEquipment.matrix());
        var chestplate = Registry.register(BuiltInRegistries.ITEM, StepEquipment.CHESTPLATE, StepEquipment.chestplate());
        var ascendantLeggings = Registry.register(BuiltInRegistries.ITEM, StepEquipment.ASCENDANT_LEGGINGS, StepEquipment.ascendantLeggings());
        var ascendantHelmet = Registry.register(BuiltInRegistries.ITEM, StepEquipment.ASCENDANT_HELMET, StepEquipment.ascendantHelmet());
        var grapplingModule = Registry.register(BuiltInRegistries.ITEM, StepEquipment.GRAPPLING_MODULE, StepEquipment.grapplingModule());
        for (var upgrade : KineticUpgrade.values()) {
            Registry.register(BuiltInRegistries.ITEM, upgrade.itemId(), upgrade.createModule());
        }
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(mechanicalBoots);
            entries.accept(reinforcedBoots);
            entries.accept(boots);
            entries.accept(quantumBoots);
            entries.accept(ascendantBoots);
            entries.accept(chestplate);
            entries.accept(ascendantLeggings);
            entries.accept(ascendantHelmet);
            entries.accept(grapplingModule);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(entries -> {
            entries.accept(workbench);
            entries.accept(charger);
            entries.accept(analyser);
            entries.accept(calibration);
            entries.accept(assembly);
        });
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> {
            entries.accept(paddedSoles);
            entries.accept(jumpSpring);
            entries.accept(core);
            entries.accept(matrix);
            for (var upgrade : KineticUpgrade.values()) {
                entries.accept(BuiltInRegistries.ITEM.get(upgrade.itemId()));
            }
        });
        PayloadTypeRegistry.playS2C().register(StepNetwork.Policy.TYPE, StepNetwork.Policy.CODEC);
        PayloadTypeRegistry.playS2C().register(StepNetwork.HudState.TYPE, StepNetwork.HudState.CODEC);
        PayloadTypeRegistry.playS2C().register(StepNetwork.Cue.TYPE, StepNetwork.Cue.CODEC);
        KineticCues.installTransport((player, cue) -> {
            if (ServerPlayNetworking.canSend(player, StepNetwork.Cue.TYPE)) {
                ServerPlayNetworking.send(player, cue);
            }
        });
        HudSync.install((player, state) -> {
            if (ServerPlayNetworking.canSend(player, StepNetwork.HudState.TYPE)) {
                ServerPlayNetworking.send(player, state);
            }
        });
        PayloadTypeRegistry.playC2S().register(StepNetwork.AbilityIntent.TYPE, StepNetwork.AbilityIntent.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(StepNetwork.AbilityIntent.TYPE, (intent, context) ->
            AbilityMovement.tryActivate(context.player(), intent.ability()));
        boolean hasAccessories = loader.isModLoaded("accessories");
        boolean hasTrinkets = loader.isModLoaded("trinkets");
        if (hasAccessories || hasTrinkets) {
            PayloadTypeRegistry.playC2S().register(StepNetwork.EquippedCoreIntent.TYPE, StepNetwork.EquippedCoreIntent.CODEC);
            ServerPlayNetworking.registerGlobalReceiver(StepNetwork.EquippedCoreIntent.TYPE, (intent, context) ->
                EquippedCore.use(context.player(), intent.charge(), player -> {
                    var accessory = hasAccessories ? AccessoriesCore.find(player) : null;
                    return accessory == null && hasTrinkets ? TrinketsCore.find(player) : accessory;
                }));
        }
        ServerLifecycleEvents.SERVER_STARTING.register(StepServer::start);
        ServerLifecycleEvents.SERVER_STOPPED.register(StepServer::stop);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
            StepServer.sync(handler.player, StepForwardFabric::send));
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, selection) ->
            StepServer.registerCommands(dispatcher, StepForwardFabric::send,
                id -> FabricLoader.getInstance().getModContainer(id)
                    .map(mod -> mod.getMetadata().getVersion().getFriendlyString())));
    }

    private static void send(ServerPlayer player, StepNetwork.Policy policy) {
        if (ServerPlayNetworking.canSend(player, StepNetwork.Policy.TYPE)) {
            ServerPlayNetworking.send(player, policy);
        } else {
            player.connection.disconnect(Component.translatable("stepforward.network.protocol_mismatch"));
        }
    }
}
