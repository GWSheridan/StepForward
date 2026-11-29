package io.github.gwsheridan.stepforward.neoforge;

import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.client.AbilityKeys;
import io.github.gwsheridan.stepforward.minecraft.client.EquippedCoreKeys;
import io.github.gwsheridan.stepforward.minecraft.client.KineticHud;
import io.github.gwsheridan.stepforward.minecraft.client.KineticEffects;
import io.github.gwsheridan.stepforward.minecraft.client.AnalyserScreen;
import io.github.gwsheridan.stepforward.minecraft.client.AssemblyScreen;
import io.github.gwsheridan.stepforward.minecraft.client.CalibrationScreen;
import io.github.gwsheridan.stepforward.minecraft.client.ChargerScreen;
import io.github.gwsheridan.stepforward.minecraft.client.WorkbenchScreen;
import io.github.gwsheridan.stepforward.minecraft.equipment.AnalyserMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.AssemblyMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.CalibrationMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.ChargerMenu;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchMenu;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

final class StepForwardNeoForgeClient {
    private StepForwardNeoForgeClient() {}

    static void install(IEventBus events, boolean equippedCoreEnabled) {
        KineticEffects.install();
        events.addListener((RegisterKeyMappingsEvent event) -> {
            AbilityKeys.install(event::register, PacketDistributor::sendToServer);
            KineticHud.registerKey(event::register);
            if (equippedCoreEnabled) {
                EquippedCoreKeys.install(event::register, intent -> {
                    var connection = Minecraft.getInstance().getConnection();
                    if (connection != null && NetworkRegistry.hasChannel(connection, StepNetwork.EquippedCoreIntent.TYPE.id())) {
                        PacketDistributor.sendToServer(intent);
                    }
                });
            }
        });
        if (equippedCoreEnabled) {
            NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) ->
                EquippedCoreKeys.addTooltip(event.getItemStack(), event.getToolTip()));
        }
        events.addListener((RegisterMenuScreensEvent event) -> {
            event.register(WorkbenchMenu.TYPE, WorkbenchScreen::new);
            event.register(ChargerMenu.TYPE, ChargerScreen::new);
            event.register(AnalyserMenu.TYPE, AnalyserScreen::new);
            event.register(AssemblyMenu.TYPE, AssemblyScreen::new);
            event.register(CalibrationMenu.TYPE, CalibrationScreen::new);
        });
    }
}
