package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.effects.KineticCue;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class KineticCues {
    private static BiConsumer<ServerPlayer, StepNetwork.Cue> transport;
    private static Consumer<StepNetwork.Cue> listener = cue -> {};

    private KineticCues() {}

    public static void installTransport(BiConsumer<ServerPlayer, StepNetwork.Cue> send) {
        transport = send;
    }

    public static void installListener(Consumer<StepNetwork.Cue> receive) {
        listener = receive;
    }

    public static void receive(StepNetwork.Cue cue) {
        listener.accept(cue);
    }

    public static void emit(ServerPlayer player, KineticCue effect, int containerId, Vec3 origin) {
        if (transport != null && player.connection != null) {
            transport.accept(player, new StepNetwork.Cue(effect, containerId, origin));
        }
    }
}
