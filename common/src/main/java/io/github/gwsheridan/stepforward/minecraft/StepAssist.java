package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.movement.StepPolicy;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class StepAssist {
    private static volatile StepPolicy clientPolicy = StepPolicy.DISABLED;

    private StepAssist() {}

    public static void accept(StepNetwork.Policy payload) {
        clientPolicy = payload.value();
    }

    public static void disconnect() {
        clientPolicy = StepPolicy.DISABLED;
    }

    public static StepPolicy activePolicy(Player player) {
        if (player.isSpectator() || player.isSleeping() || player.isPassenger() || player.isFallFlying()
            || player.isInWater() || player.isInLava() || player.isSwimming() || player.onClimbable()
            || player.getAbilities().flying || !player.isAlive()) {
            return StepPolicy.DISABLED;
        }
        StepPolicy policy = player instanceof ServerPlayer serverPlayer
            ? StepServer.policy(serverPlayer) : player.isLocalPlayer() ? clientPolicy : StepPolicy.DISABLED;
        return (!policy.sprinting() && player.isSprinting()) || (!policy.sneaking() && player.isShiftKeyDown())
            ? StepPolicy.DISABLED : policy;
    }
}
