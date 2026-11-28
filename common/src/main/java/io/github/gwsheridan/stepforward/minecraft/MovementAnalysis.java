package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class MovementAnalysis {
    public static final int TICKS = 60;
    private static final double SECONDS = TICKS / 20.0;

    private Vec3 previous;
    private GlobalPos station;
    private int ticks;
    private int generated;
    private boolean energyEnabled;
    private double distance;
    private double x;
    private double z;
    private Reading reading;

    public void start(GlobalPos station, ServerPlayer player) {
        this.station = station;
        previous = player.position();
        ticks = 0;
        generated = 0;
        energyEnabled = false;
        distance = 0;
        x = 0;
        z = 0;
        reading = null;
        player.displayClientMessage(Component.translatable("analyser.stepforward.started"), true);
    }

    public boolean recording() {
        return previous != null;
    }

    public Reading readingAt(GlobalPos location) {
        return location.equals(station) ? reading : null;
    }

    public void cancel(ServerPlayer player) {
        if (recording()) {
            previous = null;
            player.displayClientMessage(Component.translatable("analyser.stepforward.interrupted"), true);
        }
    }

    public void tick(ServerPlayer player, int generatedUnits) {
        if (!StepServer.technologyEnabled(player, Feature.ANALYSER) || !player.isAlive() || player.isSpectator()
            || !player.level().dimension().equals(station.dimension())) {
            cancel(player);
            return;
        }
        Vec3 position = player.position();
        Vec3 displacement = position.subtract(previous);
        previous = position;
        distance += displacement.horizontalDistance();
        x += displacement.x;
        z += displacement.z;
        generated += generatedUnits;
        energyEnabled |= KineticEnergy.policy(player).enabled();
        if (++ticks == TICKS) {
            reading = new Reading(distance / SECONDS, x / SECONDS, z / SECONDS,
                energyEnabled ? generated : -1, player.maxUpStep(), StepAssist.momentumPolicy(player).enabled());
            previous = null;
            player.displayClientMessage(Component.translatable("analyser.stepforward.finished"), true);
        }
    }

    public record Reading(double speed, double momentumX, double momentumZ, int generatedUnits,
                          float stepHeight, boolean momentumEnabled) {}
}
