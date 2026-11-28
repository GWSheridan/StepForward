package io.github.gwsheridan.stepforward.forge;

import io.github.gwsheridan.stepforward.minecraft.client.AbilityKeys;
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
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

final class StepForwardForgeClient {
    private StepForwardForgeClient() {}

    static void install(IEventBus events, SimpleChannel channel) {
        KineticEffects.install();
        events.addListener((RegisterKeyMappingsEvent event) -> {
            AbilityKeys.install(event::register, intent -> channel.send(intent, PacketDistributor.SERVER.noArg()));
            KineticHud.registerKey(event::register);
        });
        events.addListener((FMLClientSetupEvent event) ->
            event.enqueueWork(() -> {
                MenuScreens.register(WorkbenchMenu.TYPE, WorkbenchScreen::new);
                MenuScreens.register(ChargerMenu.TYPE, ChargerScreen::new);
                MenuScreens.register(AnalyserMenu.TYPE, AnalyserScreen::new);
                MenuScreens.register(AssemblyMenu.TYPE, AssemblyScreen::new);
                MenuScreens.register(CalibrationMenu.TYPE, CalibrationScreen::new);
            }));
    }
}
