package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.minecraft.equipment.KineticCoreItem;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public final class EquippedCoreKeys {
    private static KeyMapping binding;
    private static Consumer<StepNetwork.EquippedCoreIntent> send;

    private EquippedCoreKeys() {}

    public static void install(Consumer<KeyMapping> register, Consumer<StepNetwork.EquippedCoreIntent> transport) {
        // Keep the original key identifier so existing rebindings carry over.
        binding = new KeyMapping("key.stepforward.curios_core", InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_V, "key.categories.stepforward");
        register.accept(binding);
        send = transport;
    }

    public static void addTooltip(ItemStack stack, List<Component> tooltip) {
        if (binding != null && stack.getItem() instanceof KineticCoreItem) {
            tooltip.add(Component.translatable("item.stepforward.kinetic_core.curios_controls", binding.getTranslatedKeyMessage()));
        }
    }

    public static void clientTick(Minecraft game) {
        if (binding == null || !binding.consumeClick()) {
            return;
        }
        while (binding.consumeClick()) {
            // Deliver at most one intent per client tick.
        }
        if (game.player != null && game.screen == null) {
            send.accept(new StepNetwork.EquippedCoreIntent(game.options.keyShift.isDown()));
        }
    }
}
