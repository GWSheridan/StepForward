package io.github.gwsheridan.stepforwardapitest;

import com.mojang.brigadier.CommandDispatcher;
import io.github.gwsheridan.stepforward.minecraft.api.StepForwardApi;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.resources.ResourceLocation;

import static net.minecraft.commands.Commands.literal;

public final class DeveloperApiTestAddon {
    public static final String ID = "stepforward_api_test";

    private DeveloperApiTestAddon() {}

    public static void registerSurfaces() {
        var smoothStone = ResourceLocation.withDefaultNamespace("smooth_stone");
        StepForwardApi.registerSurface(smoothStone, 0.1F);
        StepForwardApi.registerSurface(ResourceLocation.withDefaultNamespace("ice"), 1.9F);
        reject(() -> StepForwardApi.registerSurface(smoothStone, 2.0F), "duplicate registration");
        reject(() -> StepForwardApi.registerSurface(ResourceLocation.withDefaultNamespace("stone"), Float.NaN), "nonfinite traction");
        reject(() -> StepForwardApi.registerSurface(ResourceLocation.withDefaultNamespace("stone"), 2.1F), "out-of-range traction");
        System.out.println("STEP_FORWARD_TEST PASS api_addon_registration");
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("stepforwardapitest").requires(source -> source.hasPermission(2))
            .then(literal("fresh").executes(c -> check(c.getSource(), "fresh", false, 0, "adaptive", 1.25F)))
            .then(literal("preference").executes(c -> check(c.getSource(), "preference", false, 0, "enhanced", 1.25F)))
            .then(literal("locked").executes(c -> check(c.getSource(), "locked", true, 10_000, "classic", 1.0F)))
            .then(literal("ke_off").executes(c -> check(c.getSource(), "ke_off", false, 0, "classic", 1.0F)))
            .then(literal("equipped").executes(c -> check(c.getSource(), "equipped", true, 17_250, "classic", 1.5F))));
    }

    private static int check(CommandSourceStack source, String label, boolean enabled, int milliKe, String mode, float height)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        var actual = StepForwardApi.playerState(source.getPlayerOrException());
        var expected = new StepForwardApi.PlayerState(milliKe, enabled, mode, height);
        if (!actual.equals(expected)) {
            throw new IllegalStateException("API test " + label + " expected " + expected + " but got " + actual);
        }
        System.out.println("STEP_FORWARD_TEST PASS api_player_" + label + " " + actual);
        return 1;
    }

    private static void reject(Runnable attempt, String label) {
        try {
            attempt.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new IllegalStateException("Surface API accepted " + label);
    }
}
