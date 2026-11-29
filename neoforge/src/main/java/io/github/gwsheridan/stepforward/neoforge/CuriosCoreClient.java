package io.github.gwsheridan.stepforward.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticCoreItem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.lwjgl.glfw.GLFW;

final class CuriosCoreClient {
    private static final KeyMapping USE_CORE = new KeyMapping("key.stepforward.curios_core", KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, "key.categories.stepforward");

    private CuriosCoreClient() {}

    static void install(IEventBus events) {
        events.addListener((RegisterKeyMappingsEvent event) -> event.register(USE_CORE));
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
            if (event.getItemStack().getItem() instanceof KineticCoreItem) {
                event.getToolTip().add(Component.translatable("item.stepforward.kinetic_core.curios_controls",
                    USE_CORE.getTranslatedKeyMessage()));
            }
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            if (!USE_CORE.consumeClick()) {
                return;
            }
            while (USE_CORE.consumeClick()) {
                // Send at most one intent per tick.
            }
            var game = Minecraft.getInstance();
            var connection = game.getConnection();
            if (game.player != null && game.screen == null && connection != null
                && NetworkRegistry.hasChannel(connection, CuriosCore.Intent.TYPE.id())) {
                PacketDistributor.sendToServer(new CuriosCore.Intent(game.options.keyShift.isDown()));
            }
        });
    }
}
