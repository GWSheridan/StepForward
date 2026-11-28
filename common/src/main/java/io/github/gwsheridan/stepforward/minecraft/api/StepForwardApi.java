package io.github.gwsheridan.stepforward.minecraft.api;

import io.github.gwsheridan.stepforward.minecraft.KineticEnergy;
import io.github.gwsheridan.stepforward.minecraft.MomentumSurfaces;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** The public Step Forward API for Minecraft 1.21.1. */
public final class StepForwardApi {
    private StepForwardApi() {}

    /**
     * Reads the current state of a live player on the logical server thread.
     * The mode is the server-resolved setting, including any allowed player preference.
     */
    public static PlayerState playerState(ServerPlayer player) {
        var policy = KineticEnergy.policy(player);
        return new PlayerState(KineticEnergy.visibleUnits(player, policy), policy.enabled(),
            StepServer.policy(player).mode().id(), player.maxUpStep());
    }

    /**
     * Registers a block's default ground traction for Momentum. Call during mod initialization.
     * The logical server snapshots registrations when its world starts and sends them to clients.
     * World surface tags take precedence and a world with Momentum disabled ignores registrations.
     *
     * @param blockId block registry ID, which may refer to a block registered later in initialization
     * @param traction finite multiplier between 0.1 and 2.0, with 1.0 giving ordinary traction
     * @throws IllegalArgumentException if the multiplier is invalid or the block already has a registration
     * @throws IllegalStateException if the registry has reached its 1,024-block limit
     */
    public static void registerSurface(ResourceLocation blockId, float traction) {
        MomentumSurfaces.register(blockId, traction);
    }

    /**
     * An immutable reading. A thousand milli-KE equals one KE. The balance is zero when KE is disabled
     * and limited to the active world's capacity. The step height is in blocks and includes the player's
     * current equipment, other attribute modifiers, and temporary movement restrictions.
     */
    public record PlayerState(int kineticEnergyMilliKe, boolean kineticEnergyEnabled, String movementMode,
                              float effectiveStepHeight) {}
}
