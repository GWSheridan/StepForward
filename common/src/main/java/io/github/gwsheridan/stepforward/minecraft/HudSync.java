package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.movement.KineticAbility;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.server.level.ServerPlayer;

public final class HudSync {
    private static final KineticAbility[] ABILITIES = KineticAbility.values();
    private static final List<Integer> READY = Collections.nCopies(ABILITIES.length, 0);
    private static BiConsumer<ServerPlayer, StepNetwork.HudState> transport;

    private StepNetwork.HudState lastSent;

    public static void install(BiConsumer<ServerPlayer, StepNetwork.HudState> send) {
        transport = send;
    }

    public void publish(ServerPlayer player, boolean force) {
        if (transport == null || player.connection == null) {
            return;
        }
        var settings = StepServer.configuredSettings(player.server);
        var state = (StepPlayer) player;
        int capacity = settings.energy().enabled() ? settings.energy().capacityUnits() : 0;
        int energy = capacity > 0 ? Math.min(state.stepforward$energy().units(), capacity) : 0;
        int mask = settings.abilities().mask(AbilityMovement.isSharedWorld(player));
        List<Integer> cooldowns = READY;
        if (mask != 0) {
            var abilities = state.stepforward$abilities();
            int now = player.server.getTickCount();
            cooldowns = new ArrayList<>(ABILITIES.length);
            for (KineticAbility ability : ABILITIES) {
                cooldowns.add((mask & ability.mask()) != 0 ? abilities.cooldownTicks(ability, now) : 0);
            }
        }
        var snapshot = new StepNetwork.HudState(energy, capacity, cooldowns);
        if (force || !snapshot.equals(lastSent)) {
            transport.accept(player, snapshot);
            lastSent = snapshot;
        }
    }
}
