package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import java.util.EnumMap;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class AbilityKeys {
    private static final EnumMap<KineticAbility, KeyMapping> BINDINGS = new EnumMap<>(KineticAbility.class);
    private static Consumer<StepNetwork.AbilityIntent> sendIntent;

    private AbilityKeys() {}

    public static void install(Consumer<KeyMapping> register, Consumer<StepNetwork.AbilityIntent> send) {
        for (KineticAbility ability : KineticAbility.values()) {
            var binding = new KeyMapping("key.stepforward." + ability.id(), InputConstants.Type.KEYSYM,
                InputConstants.UNKNOWN.getValue(), "key.categories.stepforward");
            BINDINGS.put(ability, binding);
            register.accept(binding);
        }
        sendIntent = send;
    }

    public static void clientTick(Minecraft minecraft) {
        if (sendIntent == null || minecraft.player == null || minecraft.screen != null) {
            return;
        }
        for (var entry : BINDINGS.entrySet()) {
            var binding = entry.getValue();
            if (!binding.consumeClick()) {
                continue;
            }
            while (binding.consumeClick()) {
                // Deliver at most one intent per ability per client tick.
            }
            if (StepAssist.clientAllowsAbility(entry.getKey().mask())) {
                sendIntent.accept(new StepNetwork.AbilityIntent(entry.getKey()));
            }
        }
    }
}
