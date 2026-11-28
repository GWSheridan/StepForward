package io.github.gwsheridan.stepforward.minecraft;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import io.github.gwsheridan.stepforward.config.AbilitySettings;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.config.TechnologySettings;
import io.github.gwsheridan.stepforward.config.WorldMovementSettings;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import io.github.gwsheridan.stepforward.movement.MomentumProfile;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class StepServer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<MinecraftServer, WorldMovementSettings> POLICIES = new IdentityHashMap<>();

    private StepServer() {}

    public static void start(MinecraftServer server) {
        StepPolicy stepping;
        MomentumProfile momentum;
        AbilitySettings abilities;
        EnergyProfile energy;
        TechnologySettings technology;
        try {
            stepping = StepConfig.server(configPath(server, "stepforward.properties"));
        } catch (IOException | IllegalArgumentException exception) {
            stepping = StepPolicy.DISABLED;
            LOGGER.error("Step Assist policy could not load. It stays disabled until the policy is reloaded.", exception);
        }
        try {
            momentum = StepConfig.momentum(configPath(server, "stepforward-momentum.properties"));
        } catch (IOException | IllegalArgumentException exception) {
            momentum = MomentumProfile.DEFAULT;
            LOGGER.error("Momentum settings could not load. Momentum stays disabled until settings are reloaded.", exception);
        }
        try {
            abilities = StepConfig.abilities(configPath(server, "stepforward-abilities.properties"));
        } catch (IOException | IllegalArgumentException exception) {
            abilities = AbilitySettings.DISABLED;
            LOGGER.error("Movement ability settings could not load. Abilities stay disabled until settings are reloaded.", exception);
        }
        try {
            energy = StepConfig.energy(configPath(server, "stepforward-energy.properties"));
        } catch (IOException | IllegalArgumentException exception) {
            energy = EnergyProfile.DEFAULT;
            LOGGER.error("Kinetic Energy settings could not load. Energy stays disabled until settings are reloaded.", exception);
        }
        try {
            technology = StepConfig.technology(configPath(server, "stepforward-technology.properties"));
        } catch (IOException | IllegalArgumentException exception) {
            technology = TechnologySettings.DISABLED;
            LOGGER.error("Kinetic technology settings could not load. Technology stays disabled until settings are reloaded.", exception);
        }
        POLICIES.put(server, new WorldMovementSettings(stepping, momentum, abilities, energy, technology));
    }

    public static void stop(MinecraftServer server) {
        POLICIES.remove(server);
    }

    public static StepPolicy policy(ServerPlayer player) {
        return ((StepPlayer) player).stepforward$resolvePolicy(configuredSettings(player.server).stepping());
    }

    public static void sync(ServerPlayer player, BiConsumer<ServerPlayer, StepNetwork.Policy> send) {
        var settings = configuredSettings(player.server);
        send.accept(player, new StepNetwork.Policy(
            new WorldMovementSettings(policy(player), settings.momentum(), AbilitySettings.DISABLED, EnergyProfile.DEFAULT,
                TechnologySettings.DISABLED),
            settings.abilities().mask(AbilityMovement.isSharedWorld(player))));
        ((StepPlayer) player).stepforward$hud().publish(player, true);
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher,
                                        BiConsumer<ServerPlayer, StepNetwork.Policy> send,
                                        Function<String, Optional<String>> modVersion) {
        dispatcher.register(literal("stepforward")
            .executes(context -> status(context.getSource()))
            .then(literal("status").executes(context -> status(context.getSource())))
            .then(literal("attributes").executes(context -> StepDiagnostics.attributes(context.getSource())))
            .then(literal("compatibility").executes(context -> StepDiagnostics.compatibility(context.getSource(), modVersion)))
            .then(literal("conflicts").executes(context -> StepDiagnostics.conflicts(context.getSource())))
            .then(literal("energy").executes(context -> KineticEnergy.report(context.getSource())))
            .then(literal("reset").requires(source -> source.hasPermission(2)).then(literal("energy")
                .then(literal("confirm").executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    ((StepPlayer) player).stepforward$energy().restore(0);
                    context.getSource().sendSuccess(() -> Component.translatable("stepforward.command.energy_reset"), true);
                    return 1;
                }))))
            .then(literal("ability").then(argument("ability", StringArgumentType.word())
                .suggests((context, builder) -> {
                    Arrays.stream(KineticAbility.values()).map(KineticAbility::id)
                        .filter(id -> id.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
                    return builder.buildFuture();
                })
                .executes(context -> {
                    var source = context.getSource();
                    var ability = KineticAbility.byId(StringArgumentType.getString(context, "ability"));
                    if (ability.isPresent() && AbilityMovement.tryActivate(source.getPlayerOrException(), ability.get())) {
                        return 1;
                    }
                    source.sendFailure(Component.translatable("stepforward.command.ability_unavailable"));
                    return 0;
                })))
            .then(literal("debug").requires(source -> source.hasPermission(2)).executes(context -> {
                var source = context.getSource();
                StepDiagnostics.compatibility(source, modVersion);
                StepDiagnostics.conflicts(source);
                return StepDiagnostics.attributes(source);
            }))
            .then(literal("mode")
                .then(argument("mode", StringArgumentType.word())
                    .suggests((context, builder) -> {
                        Arrays.stream(MovementMode.values()).map(MovementMode::id)
                            .filter(id -> id.startsWith(builder.getRemainingLowerCase()))
                            .forEach(builder::suggest);
                        if ("server".startsWith(builder.getRemainingLowerCase())) {
                            builder.suggest("server");
                        }
                        return builder.buildFuture();
                    })
                    .executes(context -> changeMode(context.getSource(),
                        StringArgumentType.getString(context, "mode"), send))))
            .then(literal("reload").requires(source -> source.hasPermission(2))
                .executes(context -> reload(context.getSource(), send))));
    }

    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        StepPolicy policy = policy(player);
        source.sendSuccess(() -> Component.translatable("stepforward.command.status",
            policy.mode().id(), player.maxUpStep()), false);
        return 1;
    }

    private static int changeMode(CommandSourceStack source, String requested,
                                  BiConsumer<ServerPlayer, StepNetwork.Policy> send)
        throws CommandSyntaxException {
        if (!configuredSettings(source.getServer()).stepping().allowPlayerModes()) {
            source.sendFailure(Component.translatable("stepforward.command.mode_locked"));
            return 0;
        }
        MovementMode mode = MovementMode.byId(requested).orElse(null);
        if (mode == null && !requested.equalsIgnoreCase("server")) {
            source.sendFailure(Component.translatable("stepforward.command.unknown_mode", requested));
            return 0;
        }
        ServerPlayer player = source.getPlayerOrException();
        ((StepPlayer) player).stepforward$preferredMode(mode);
        sync(player, send);
        return status(source);
    }

    private static int reload(CommandSourceStack source, BiConsumer<ServerPlayer, StepNetwork.Policy> send) {
        MinecraftServer server = source.getServer();
        try {
            POLICIES.put(server, new WorldMovementSettings(
                StepConfig.server(configPath(server, "stepforward.properties")),
                StepConfig.momentum(configPath(server, "stepforward-momentum.properties")),
                StepConfig.abilities(configPath(server, "stepforward-abilities.properties")),
                StepConfig.energy(configPath(server, "stepforward-energy.properties")),
                StepConfig.technology(configPath(server, "stepforward-technology.properties"))));
        } catch (IOException | IllegalArgumentException exception) {
            source.sendFailure(Component.translatable("stepforward.command.reload_failed", exception.getMessage()));
            return 0;
        }
        server.getPlayerList().getPlayers().forEach(player -> sync(player, send));
        source.sendSuccess(() -> Component.translatable("stepforward.command.reloaded"), true);
        return 1;
    }

    public static WorldMovementSettings configuredSettings(MinecraftServer server) {
        return POLICIES.getOrDefault(server, WorldMovementSettings.DEFAULT);
    }

    public static boolean technologyEnabled(Player player, TechnologySettings.Feature feature) {
        return !(player instanceof ServerPlayer serverPlayer) || configuredSettings(serverPlayer.server).technology().enabled(feature);
    }

    private static Path configPath(MinecraftServer server, String fileName) {
        return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(fileName);
    }
}
