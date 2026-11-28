package io.github.gwsheridan.stepforwardapitest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

public final class FabricTestAddon implements ModInitializer {
    @Override
    public void onInitialize() {
        DeveloperApiTestAddon.registerSurfaces();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, selection) ->
            DeveloperApiTestAddon.registerCommands(dispatcher));
    }
}
