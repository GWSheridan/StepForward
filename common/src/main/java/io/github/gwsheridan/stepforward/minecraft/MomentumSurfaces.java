package io.github.gwsheridan.stepforward.minecraft;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class MomentumSurfaces {
    static final int MAX_REGISTRATIONS = 1024;
    private static final TagKey<Block> LOW_TRACTION = tag("low_traction");
    private static final TagKey<Block> SOFT_SURFACES = tag("soft_surfaces");
    private static final TagKey<Block> HIGH_TRACTION = tag("high_traction");
    private static final Map<ResourceLocation, Float> REGISTRATIONS = new HashMap<>();
    private static volatile Map<ResourceLocation, Float> clientSurfaces = Map.of();

    private MomentumSurfaces() {}

    public static synchronized void register(ResourceLocation blockId, float traction) {
        Objects.requireNonNull(blockId, "blockId");
        validateTraction(traction);
        if (REGISTRATIONS.containsKey(blockId)) {
            throw new IllegalArgumentException("Surface already registered for " + blockId);
        }
        if (REGISTRATIONS.size() >= MAX_REGISTRATIONS) {
            throw new IllegalStateException("Momentum surface registry is full");
        }
        REGISTRATIONS.put(blockId, traction);
    }

    static void validateTraction(float traction) {
        if (!Float.isFinite(traction) || traction < 0.1F || traction > 2.0F) {
            throw new IllegalArgumentException("Surface traction must be between 0.1 and 2.0");
        }
    }

    static synchronized Map<ResourceLocation, Float> snapshot() {
        return Map.copyOf(REGISTRATIONS);
    }

    static void accept(Map<ResourceLocation, Float> surfaces) {
        clientSurfaces = surfaces;
    }

    public static double groundGrip(Player player, BlockState surface) {
        if (surface.is(LOW_TRACTION)) {
            return 0.45;
        }
        if (surface.is(SOFT_SURFACES)) {
            return 0.7;
        }
        if (surface.is(HIGH_TRACTION)) {
            return 1.35;
        }
        var surfaces = player instanceof ServerPlayer serverPlayer ? StepServer.surfaces(serverPlayer.server) : clientSurfaces;
        return surfaces.isEmpty() ? 1.0 : surfaces.getOrDefault(BuiltInRegistries.BLOCK.getKey(surface.getBlock()), 1.0F);
    }

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, name));
    }
}
