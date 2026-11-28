package io.github.gwsheridan.stepforwardapitest;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod(DeveloperApiTestAddon.ID)
public final class NeoForgeTestAddon {
    public NeoForgeTestAddon() {
        DeveloperApiTestAddon.registerSurfaces();
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
            DeveloperApiTestAddon.registerCommands(event.getDispatcher()));
    }
}
