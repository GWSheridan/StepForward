package io.github.gwsheridan.stepforwardapitest;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.fml.common.Mod;

@Mod(DeveloperApiTestAddon.ID)
public final class ForgeTestAddon {
    public ForgeTestAddon() {
        DeveloperApiTestAddon.registerSurfaces();
        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
            DeveloperApiTestAddon.registerCommands(event.getDispatcher()));
    }
}
