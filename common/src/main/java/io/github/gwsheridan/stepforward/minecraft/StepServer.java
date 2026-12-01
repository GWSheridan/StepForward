package io.github.gwsheridan.stepforward.minecraft;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import io.github.gwsheridan.stepforward.config.AbilitySettings;
import io.github.gwsheridan.stepforward.config.AscendantLandingSettings;
import io.github.gwsheridan.stepforward.config.ExternalEnergySettings;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.config.TechnologySettings;
import io.github.gwsheridan.stepforward.config.WorldMovementSettings;
import io.github.gwsheridan.stepforward.config.WorldPreset;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class StepServer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String EXTERNAL_ENERGY_FILE = "stepforward-external-energy.properties";
    private static final ConfiguredWorld DEFAULT = new ConfiguredWorld(WorldPreset.VANILLA_PLUS, WorldMovementSettings.DEFAULT,
        ExternalEnergySettings.DEFAULT, AscendantLandingSettings.DEFAULT, Map.of());
    private static final Map<MinecraftServer, ConfiguredWorld> POLICIES = new IdentityHashMap<>();

    private StepServer() {}

    public static void start(MinecraftServer server) {
        WorldPreset preset;
        try {
            preset = StepConfig.preset(configPath(server, StepConfig.PRESET_FILE));
        } catch (IOException | IllegalArgumentException exception) {
            preset = WorldPreset.VANILLA_PLUS;
            LOGGER.error("World preset could not load. Using Vanilla Plus defaults until settings are reloaded.", exception);
        }
        StepPolicy stepping;
        MomentumProfile momentum;
        AbilitySettings abilities;
        EnergyProfile energy;
        TechnologySettings technology;
        try {
            stepping = StepConfig.server(configPath(server, "stepforward.properties"), preset.stepping());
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
            energy = StepConfig.energy(configPath(server, "stepforward-energy.properties"), preset.energy());
        } catch (IOException | IllegalArgumentException exception) {
            energy = EnergyProfile.DEFAULT;
            LOGGER.error("Kinetic Energy settings could not load. Energy stays disabled until settings are reloaded.", exception);
        }
        try {
            technology = StepConfig.technology(configPath(server, "stepforward-technology.properties"), preset.technologyEnabled());
        } catch (IOException | IllegalArgumentException exception) {
            technology = TechnologySettings.DISABLED;
            LOGGER.error("Kinetic technology settings could not load. Technology stays disabled until settings are reloaded.", exception);
        }
        ExternalEnergySettings externalEnergy;
        try {
            externalEnergy = StepConfig.externalEnergy(configPath(server, EXTERNAL_ENERGY_FILE));
        } catch (IOException | IllegalArgumentException exception) {
            externalEnergy = ExternalEnergySettings.DEFAULT;
            LOGGER.error("External energy settings could not load. Charger power input stays disabled until settings are reloaded.", exception);
        }
        AscendantLandingSettings ascendantLanding;
        try {
            ascendantLanding = StepConfig.ascendantLanding(configPath(server, StepConfig.ASCENDANT_LANDING_FILE));
        } catch (IOException | IllegalArgumentException exception) {
            ascendantLanding = AscendantLandingSettings.DISABLED;
            LOGGER.error("Ascendant landing settings could not load. Powered landings stay disabled until settings are reloaded.", exception);
        }
        POLICIES.put(server, new ConfiguredWorld(preset, new WorldMovementSettings(stepping, momentum, abilities, energy, technology),
            externalEnergy, ascendantLanding, MomentumSurfaces.snapshot()));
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
                settings.technology()),
            settings.abilities().mask(AbilityMovement.isSharedWorld(player)),
            settings.momentum().enabled() ? surfaces(player.server) : Map.of()));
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
            .then(literal("landing").executes(context -> reportLanding(context.getSource())))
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
            .then(literal("preset")
                .executes(context -> reportPreset(context.getSource()))
                .then(argument("preset", StringArgumentType.word()).requires(source -> source.hasPermission(2))
                    .suggests((context, builder) -> {
                        Arrays.stream(WorldPreset.values()).map(WorldPreset::id)
                            .filter(id -> id.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
                        return builder.buildFuture();
                    })
                    .executes(context -> changePreset(context.getSource(), StringArgumentType.getString(context, "preset"), send))))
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
            WorldPreset preset = StepConfig.preset(configPath(server, StepConfig.PRESET_FILE));
            apply(server, preset, StepConfig.world(configDirectory(server), preset),
                StepConfig.externalEnergy(configPath(server, EXTERNAL_ENERGY_FILE)),
                StepConfig.ascendantLanding(configPath(server, StepConfig.ASCENDANT_LANDING_FILE)), send);
        } catch (IOException | IllegalArgumentException exception) {
            source.sendFailure(Component.translatable("stepforward.command.reload_failed", exception.getMessage()));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("stepforward.command.reloaded"), true);
        return 1;
    }

    private static int reportPreset(CommandSourceStack source) {
        WorldPreset preset = POLICIES.getOrDefault(source.getServer(), DEFAULT).preset();
        source.sendSuccess(() -> Component.translatable("stepforward.command.preset_current", preset.id()), false);
        return 1;
    }

    private static int reportLanding(CommandSourceStack source) {
        var landing = ascendantLanding(source.getServer());
        source.sendSuccess(() -> landing.enabled()
            ? Component.translatable("stepforward.command.landing_rules",
                landing.energyCost(), landing.reductionPercent(), landing.minimumDamage())
            : Component.translatable("stepforward.command.landing_disabled"), false);
        return 1;
    }

    private static int changePreset(CommandSourceStack source, String id, BiConsumer<ServerPlayer, StepNetwork.Policy> send) {
        WorldPreset preset = WorldPreset.byId(id).orElse(null);
        if (preset == null) {
            source.sendFailure(Component.translatable("stepforward.command.preset_unknown", id));
            return 0;
        }
        MinecraftServer server = source.getServer();
        WorldMovementSettings settings;
        ExternalEnergySettings externalEnergy;
        AscendantLandingSettings ascendantLanding;
        try {
            settings = StepConfig.world(configDirectory(server), preset);
            externalEnergy = StepConfig.externalEnergy(configPath(server, EXTERNAL_ENERGY_FILE));
            ascendantLanding = StepConfig.ascendantLanding(configPath(server, StepConfig.ASCENDANT_LANDING_FILE));
            StepConfig.savePreset(configPath(server, StepConfig.PRESET_FILE), preset);
        } catch (IOException | IllegalArgumentException exception) {
            source.sendFailure(Component.translatable("stepforward.command.reload_failed", exception.getMessage()));
            return 0;
        }
        apply(server, preset, settings, externalEnergy, ascendantLanding, send);
        source.sendSuccess(() -> Component.translatable("stepforward.command.preset_applied", preset.id()), true);
        return 1;
    }

    private static void apply(MinecraftServer server, WorldPreset preset, WorldMovementSettings settings, ExternalEnergySettings externalEnergy,
                              AscendantLandingSettings ascendantLanding,
                              BiConsumer<ServerPlayer, StepNetwork.Policy> send) {
        POLICIES.put(server, new ConfiguredWorld(preset, settings, externalEnergy, ascendantLanding, surfaces(server)));
        server.getPlayerList().getPlayers().forEach(player -> sync(player, send));
    }

    public static WorldMovementSettings configuredSettings(MinecraftServer server) {
        return POLICIES.getOrDefault(server, DEFAULT).settings();
    }

    public static ExternalEnergySettings externalEnergy(MinecraftServer server) {
        var world = POLICIES.getOrDefault(server, DEFAULT);
        var settings = world.settings();
        if (!settings.energy().enabled() || !settings.technology().enabled(TechnologySettings.Feature.CHARGER)
            || !settings.technology().enabled(TechnologySettings.Feature.CORE)) {
            return ExternalEnergySettings.DEFAULT;
        }
        return world.externalEnergy();
    }

    static AscendantLandingSettings ascendantLanding(MinecraftServer server) {
        var world = POLICIES.getOrDefault(server, DEFAULT);
        var settings = world.settings();
        if (!settings.energy().enabled() || !settings.technology().enabled(TechnologySettings.Feature.EQUIPMENT)) {
            return AscendantLandingSettings.DISABLED;
        }
        return world.ascendantLanding();
    }

    static Map<ResourceLocation, Float> surfaces(MinecraftServer server) {
        return POLICIES.getOrDefault(server, DEFAULT).surfaces();
    }

    public static boolean technologyEnabled(Player player, TechnologySettings.Feature feature) {
        return !(player instanceof ServerPlayer serverPlayer) || configuredSettings(serverPlayer.server).technology().enabled(feature);
    }

    private static Path configPath(MinecraftServer server, String fileName) {
        return configDirectory(server).resolve(fileName);
    }

    private static Path configDirectory(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
    }

    private record ConfiguredWorld(WorldPreset preset, WorldMovementSettings settings, ExternalEnergySettings externalEnergy,
                                   AscendantLandingSettings ascendantLanding,
                                   Map<ResourceLocation, Float> surfaces) {}
}
