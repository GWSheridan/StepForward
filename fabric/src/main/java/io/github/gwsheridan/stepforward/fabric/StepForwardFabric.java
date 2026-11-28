package io.github.gwsheridan.stepforward.fabric;

import io.github.gwsheridan.stepforward.minecraft.AbilityMovement;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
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
        Registry.register(BuiltInRegistries.ARMOR_MATERIAL, StepEquipment.MATERIAL, StepEquipment.material());
        var boots = Registry.register(BuiltInRegistries.ITEM, StepEquipment.BOOTS, StepEquipment.boots());
        var core = Registry.register(BuiltInRegistries.ITEM, StepEquipment.CORE, StepEquipment.core());
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> entries.accept(boots));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS).register(entries -> entries.accept(core));
        PayloadTypeRegistry.playS2C().register(StepNetwork.Policy.TYPE, StepNetwork.Policy.CODEC);
        PayloadTypeRegistry.playC2S().register(StepNetwork.AbilityIntent.TYPE, StepNetwork.AbilityIntent.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(StepNetwork.AbilityIntent.TYPE, (intent, context) ->
            AbilityMovement.tryActivate(context.player(), intent.ability()));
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
