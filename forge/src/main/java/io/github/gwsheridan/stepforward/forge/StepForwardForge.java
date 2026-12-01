package io.github.gwsheridan.stepforward.forge;

import io.github.gwsheridan.stepforward.minecraft.AbilityMovement;
import io.github.gwsheridan.stepforward.minecraft.HudSync;
import io.github.gwsheridan.stepforward.minecraft.KineticCues;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

@Mod(StepNetwork.MOD_ID)
public final class StepForwardForge {
    private static final SimpleChannel CHANNEL = ChannelBuilder.named(StepNetwork.Policy.TYPE.id())
        .networkProtocolVersion(StepNetwork.PROTOCOL).simpleChannel();

    public StepForwardForge(FMLJavaModLoadingContext loading) {
        var modBus = loading.getModEventBus();
        modBus.addListener((RegisterEvent event) -> {
            event.register(Registries.ARMOR_MATERIAL, StepEquipment.MATERIAL.location(), StepEquipment::material);
            event.register(Registries.ARMOR_MATERIAL, StepEquipment.ASCENDANT_MATERIAL.location(), StepEquipment::ascendantMaterial);
            event.register(Registries.ARMOR_MATERIAL, StepEquipment.MECHANICAL_MATERIAL.location(), StepEquipment::mechanicalMaterial);
            event.register(Registries.ARMOR_MATERIAL, StepEquipment.REINFORCED_MATERIAL.location(), StepEquipment::reinforcedMaterial);
            event.register(Registries.ARMOR_MATERIAL, StepEquipment.QUANTUM_MATERIAL.location(), StepEquipment::quantumMaterial);
            event.register(Registries.ARMOR_MATERIAL, StepEquipment.ASCENDANT_BOOTS_MATERIAL.location(), StepEquipment::ascendantBootsMaterial);
            event.register(Registries.ARMOR_MATERIAL, StepEquipment.ASCENDANT_HELMET_MATERIAL.location(), StepEquipment::ascendantHelmetMaterial);
            event.register(Registries.BLOCK, StepEquipment.WORKBENCH, StepEquipment::workbench);
            event.register(Registries.MENU, StepEquipment.WORKBENCH, () -> WorkbenchMenu.TYPE);
            event.register(Registries.BLOCK, StepEquipment.CHARGER, StepEquipment::charger);
            event.register(Registries.BLOCK_ENTITY_TYPE, StepEquipment.CHARGER, StepEquipment::chargerEntityType);
            event.register(Registries.MENU, StepEquipment.CHARGER, () -> ChargerMenu.TYPE);
            event.register(Registries.BLOCK, StepEquipment.ANALYSER, StepEquipment::analyser);
            event.register(Registries.MENU, StepEquipment.ANALYSER, () -> AnalyserMenu.TYPE);
            event.register(Registries.BLOCK, StepEquipment.CALIBRATION, StepEquipment::calibration);
            event.register(Registries.MENU, StepEquipment.CALIBRATION, () -> CalibrationMenu.TYPE);
            event.register(Registries.BLOCK, StepEquipment.ASSEMBLY, StepEquipment::assembly);
            event.register(Registries.MENU, StepEquipment.ASSEMBLY, () -> AssemblyMenu.TYPE);
            event.register(Registries.RECIPE_TYPE, StepEquipment.ASSEMBLY_RECIPE, () -> AssemblyRecipe.TYPE);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.ASSEMBLY_RECIPE, () -> AssemblyRecipe.SERIALIZER);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.ASCENDANT_BOOTS_UPGRADE, () -> AssemblyRecipe.BOOT_UPGRADE_SERIALIZER);
            event.register(Registries.RECIPE_TYPE, StepEquipment.WORKBENCH_RECIPE, () -> WorkbenchUpgradeRecipe.TYPE);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.WORKBENCH_RECIPE, () -> WorkbenchUpgradeRecipe.SERIALIZER);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.APPLY_PADDED_SOLES, () -> PaddedSolesRecipe.SERIALIZER);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.REINFORCED_BOOTS, () -> ReinforcedBootsRecipe.SERIALIZER);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.APPLY_JUMP_SPRING, () -> JumpSpringRecipe.SERIALIZER);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.KINETIC_BOOTS_CONVERSION, () -> KineticBootsConversionRecipe.SERIALIZER);
            event.register(Registries.RECIPE_SERIALIZER, StepEquipment.QUANTUM_BOOTS, () -> QuantumBootsRecipe.SERIALIZER);
            event.register(Registries.ITEM, StepEquipment.MECHANICAL_BOOTS, StepEquipment::mechanicalBoots);
            event.register(Registries.ITEM, StepEquipment.PADDED_SOLES, StepEquipment::paddedSoles);
            event.register(Registries.ITEM, StepEquipment.REINFORCED_BOOTS, StepEquipment::reinforcedBoots);
            event.register(Registries.ITEM, StepEquipment.JUMP_SPRING, StepEquipment::jumpSpring);
            event.register(Registries.ITEM, StepEquipment.BOOTS, StepEquipment::boots);
            event.register(Registries.ITEM, StepEquipment.QUANTUM_BOOTS, StepEquipment::quantumBoots);
            event.register(Registries.ITEM, StepEquipment.ASCENDANT_BOOTS, StepEquipment::ascendantBoots);
            event.register(Registries.ITEM, StepEquipment.CORE, StepEquipment::core);
            event.register(Registries.ITEM, StepEquipment.WORKBENCH, StepEquipment::workbenchItem);
            event.register(Registries.ITEM, StepEquipment.CHARGER, StepEquipment::chargerItem);
            event.register(Registries.ITEM, StepEquipment.ANALYSER, StepEquipment::analyserItem);
            event.register(Registries.ITEM, StepEquipment.CALIBRATION, StepEquipment::calibrationItem);
            event.register(Registries.ITEM, StepEquipment.ASSEMBLY, StepEquipment::assemblyItem);
            event.register(Registries.ITEM, StepEquipment.MATRIX, StepEquipment::matrix);
            event.register(Registries.ITEM, StepEquipment.CHESTPLATE, StepEquipment::chestplate);
            event.register(Registries.ITEM, StepEquipment.ASCENDANT_LEGGINGS, StepEquipment::ascendantLeggings);
            event.register(Registries.ITEM, StepEquipment.ASCENDANT_HELMET, StepEquipment::ascendantHelmet);
            event.register(Registries.ITEM, StepEquipment.GRAPPLING_MODULE, StepEquipment::grapplingModule);
            for (var upgrade : KineticUpgrade.values()) {
                event.register(Registries.ITEM, upgrade.itemId(), upgrade::createModule);
            }
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(CreativeModeTabs.COMBAT)) {
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.MECHANICAL_BOOTS));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.REINFORCED_BOOTS));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.QUANTUM_BOOTS));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.ASCENDANT_BOOTS));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.CHESTPLATE));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.ASCENDANT_LEGGINGS));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.ASCENDANT_HELMET));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.GRAPPLING_MODULE));
            }
            if (event.getTabKey().equals(CreativeModeTabs.INGREDIENTS)) {
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.PADDED_SOLES));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.JUMP_SPRING));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.MATRIX));
                for (var upgrade : KineticUpgrade.values()) {
                    event.accept(BuiltInRegistries.ITEM.get(upgrade.itemId()));
                }
            }
            if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.WORKBENCH));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.CHARGER));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.ANALYSER));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.CALIBRATION));
                event.accept(BuiltInRegistries.ITEM.get(StepEquipment.ASSEMBLY));
            }
        });
        CHANNEL.messageBuilder(StepNetwork.Policy.class, NetworkDirection.PLAY_TO_CLIENT)
            .codec(StepNetwork.Policy.CODEC)
            .consumerMainThread((policy, context) -> StepAssist.accept(policy))
            .add();
        CHANNEL.messageBuilder(StepNetwork.AbilityIntent.class, NetworkDirection.PLAY_TO_SERVER)
            .codec(StepNetwork.AbilityIntent.CODEC)
            .consumerMainThread((intent, context) -> {
                if (context.getSender() != null) {
                    AbilityMovement.tryActivate(context.getSender(), intent.ability());
                }
            }).add();
        CHANNEL.messageBuilder(StepNetwork.HudState.class, NetworkDirection.PLAY_TO_CLIENT)
            .codec(StepNetwork.HudState.CODEC)
            .consumerMainThread((state, context) -> StepAssist.acceptHud(state))
            .add();
        CHANNEL.messageBuilder(StepNetwork.Cue.class, NetworkDirection.PLAY_TO_CLIENT)
            .codec(StepNetwork.Cue.CODEC)
            .consumerMainThread((cue, context) -> KineticCues.receive(cue))
            .add();
        CHANNEL.build();
        HudSync.install((player, state) -> CHANNEL.send(state, PacketDistributor.PLAYER.with(player)));
        KineticCues.installTransport((player, cue) -> CHANNEL.send(cue, PacketDistributor.PLAYER.with(player)));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            StepForwardForgeClient.install(modBus, CHANNEL);
        }
        var events = MinecraftForge.EVENT_BUS;
        events.addGenericListener(BlockEntity.class, ForgeChargerEnergy::attach);
        events.addListener((ServerAboutToStartEvent event) -> StepServer.start(event.getServer()));
        events.addListener((ServerStoppedEvent event) -> StepServer.stop(event.getServer()));
        events.addListener((RegisterCommandsEvent event) ->
            StepServer.registerCommands(event.getDispatcher(), StepForwardForge::send,
                id -> ModList.get().getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString())));
        events.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                StepServer.sync(player, StepForwardForge::send);
            }
        });
    }

    private static void send(ServerPlayer player, StepNetwork.Policy policy) {
        CHANNEL.send(policy, PacketDistributor.PLAYER.with(player));
    }
}
