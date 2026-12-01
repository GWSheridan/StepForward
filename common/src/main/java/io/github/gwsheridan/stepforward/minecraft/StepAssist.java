package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.config.WorldMovementSettings;
import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.movement.MomentumProfile;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

public final class StepAssist {
    private static volatile WorldMovementSettings clientSettings = WorldMovementSettings.DISABLED;
    private static volatile int clientAbilities;
    private static volatile StepNetwork.HudState clientHud;

    private StepAssist() {}

    public static void accept(StepNetwork.Policy payload) {
        MomentumSurfaces.accept(payload.surfaces());
        clientSettings = payload.value();
        clientAbilities = payload.abilityMask();
    }

    public static void disconnect() {
        clientSettings = WorldMovementSettings.DISABLED;
        MomentumSurfaces.accept(Map.of());
        clientAbilities = 0;
        clientHud = null;
    }

    public static boolean clientAllowsAbility(int mask) {
        return (clientAbilities & mask) != 0;
    }

    public static MovementMode clientMode() {
        return clientSettings.stepping().mode();
    }

    public static StepNetwork.HudState clientHud() {
        return clientHud;
    }

    public static void acceptHud(StepNetwork.HudState payload) {
        clientHud = payload;
    }

    public static MomentumProfile momentumPolicy(Player player) {
        return player instanceof ServerPlayer serverPlayer
            ? StepServer.configuredSettings(serverPlayer.server).momentum()
            : player.isLocalPlayer() ? clientSettings.momentum() : MomentumProfile.DEFAULT;
    }

    public static boolean equipmentPerksEnabled(Player player) {
        return player instanceof ServerPlayer
            ? StepServer.technologyEnabled(player, Feature.EQUIPMENT)
            : player.isLocalPlayer() && clientSettings.technology().enabled(Feature.EQUIPMENT);
    }

    public static StepPolicy activePolicy(Player player) {
        if (player.isSpectator() || player.isSleeping() || player.isPassenger() || player.isFallFlying()
            || player.isInWater() || player.isInLava() || player.isSwimming() || player.onClimbable()
            || player.getAbilities().flying || !player.isAlive()) {
            return StepPolicy.DISABLED;
        }
        StepPolicy policy = player instanceof ServerPlayer serverPlayer
            ? StepServer.policy(serverPlayer) : player.isLocalPlayer() ? clientSettings.stepping() : StepPolicy.DISABLED;
        return (!policy.sprinting() && player.isSprinting()) || (!policy.sneaking() && player.isShiftKeyDown())
            ? StepPolicy.DISABLED : policy;
    }
}
