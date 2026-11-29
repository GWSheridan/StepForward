package io.github.gwsheridan.stepforward.fabric;

import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.KineticCues;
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
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.MenuScreens;

public final class StepForwardFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KineticEffects.install();
        ClientPlayNetworking.registerGlobalReceiver(StepNetwork.Cue.TYPE, (cue, context) -> KineticCues.receive(cue));
        ClientPlayNetworking.registerGlobalReceiver(StepNetwork.Policy.TYPE,
            (policy, context) -> StepAssist.accept(policy));
        ClientPlayNetworking.registerGlobalReceiver(StepNetwork.HudState.TYPE,
            (state, context) -> StepAssist.acceptHud(state));
        AbilityKeys.install(KeyBindingHelper::registerKeyBinding, ClientPlayNetworking::send);
        KineticHud.registerKey(KeyBindingHelper::registerKeyBinding);
        var loader = FabricLoader.getInstance();
        if (loader.isModLoaded("accessories") || loader.isModLoaded("trinkets")) {
            EquippedCoreKeys.install(KeyBindingHelper::registerKeyBinding, intent -> {
                if (ClientPlayNetworking.canSend(StepNetwork.EquippedCoreIntent.TYPE)) {
                    ClientPlayNetworking.send(intent);
                }
            });
            ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> EquippedCoreKeys.addTooltip(stack, lines));
        }
        MenuScreens.register(WorkbenchMenu.TYPE, WorkbenchScreen::new);
        MenuScreens.register(ChargerMenu.TYPE, ChargerScreen::new);
        MenuScreens.register(AnalyserMenu.TYPE, AnalyserScreen::new);
        MenuScreens.register(AssemblyMenu.TYPE, AssemblyScreen::new);
        MenuScreens.register(CalibrationMenu.TYPE, CalibrationScreen::new);
    }
}
