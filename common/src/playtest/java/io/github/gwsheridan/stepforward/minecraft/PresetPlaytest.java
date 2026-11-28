package io.github.gwsheridan.stepforward.minecraft;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.config.WorldPreset;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.equipment.WorkbenchMenu;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class PresetPlaytest {
    private static final String ENERGY_FILE = "stepforward-energy.properties";
    private static final Map<String, String> OVERRIDES = Map.of(
        "stepforward.properties", "# Pack movement overrides\nheight=1.35\nmax-height=1.45\nsprinting=false\n",
        "stepforward-momentum.properties", "momentum.enabled=true\n",
        "stepforward-abilities.properties", "enabled=true\nkinetic_dash.enabled=false\n",
        ENERGY_FILE, "capacity=72\nemergency-reserve=9\nenergy-per-block=0\n",
        "stepforward-technology.properties", "charger.enabled=false\n");

    private Stage stage = Stage.INITIAL;
    private int ticks;
    private BlockPos workbench;

    public void tick(Minecraft game, LocalPlayer player) {
        require(++ticks <= 220, "waiting for " + stage + " mode=" + StepAssist.clientMode() + " HUD=" + StepAssist.clientHud());
        if (!game.hasSingleplayerServer()) {
            dedicated(game, player);
            return;
        }
        switch (stage) {
            case INITIAL -> {
                if (observes(MovementMode.ADAPTIVE, 0)) {
                    submit(game, player, this::prepare);
                    advance(Stage.TECHNOLOGY);
                }
            }
            case TECHNOLOGY -> {
                if (observes(MovementMode.PRECISION, 72_000)) {
                    checkClientOverrides(player);
                    submit(game, player, this::checkTechnologyAndSwitchToClassic);
                    advance(Stage.CLASSIC);
                }
            }
            case CLASSIC -> {
                if (observes(MovementMode.CLASSIC, 0)) {
                    checkClientOverrides(player);
                    submit(game, player, this::checkClassicAndSwitchToVanilla);
                    advance(Stage.VANILLA_PLUS);
                }
            }
            case VANILLA_PLUS -> {
                if (observes(MovementMode.PRECISION, 0)) {
                    checkClientOverrides(player);
                    submit(game, player, this::checkFailedSwitchAndFileReload);
                    advance(Stage.FILE_RELOAD);
                }
            }
            case FILE_RELOAD -> {
                if (observes(MovementMode.PRECISION, 72_000)) {
                    checkClientOverrides(player);
                    submit(game, player, live -> {
                        checkServerState(live, WorldPreset.TECHNOLOGY);
                        checkOverrideFiles(live.server);
                    });
                    finish(game, "integrated presets=vanilla-plus/technology/classic/vanilla-plus "
                        + "override_files=unchanged permissions=enforced saved_player_mode=restored invalid_switch=atomic file_reload=true");
                }
            }
            default -> throw new IllegalStateException("Unexpected integrated preset test stage " + stage);
        }
    }

    public static void checkTechnologySpawn(LocalPlayer player) {
        require(observes(MovementMode.ADAPTIVE, 100_000) && StepAssist.clientHud().energyUnits() == 0
            && Math.abs(player.maxUpStep() - 1.25F) < 0.001F, "Technology preset started with energy enabled, zero KE, and Step Assist");
        System.out.println("STEP_FORWARD_TEST technology_spawn capacity=100000 client_height=1.25");
    }

    private void prepare(ServerPlayer player) {
        var server = player.server;
        require(readPreset(server) == WorldPreset.VANILLA_PLUS, "fresh integrated world defaults to Vanilla Plus");
        OVERRIDES.forEach((filename, content) -> write(config(server, filename), content));
        workbench = player.blockPosition().east(2);
        player.serverLevel().setBlockAndUpdate(workbench, BuiltInRegistries.BLOCK.get(StepEquipment.WORKBENCH).defaultBlockState());
        require(run(server.createCommandSourceStack(), "stepforward reload") == 1, "valid overrides reloaded");
        require(run(player.createCommandSourceStack().withPermission(0), "stepforward mode precision") == 1,
            "Vanilla Plus allowed a Survival player mode preference");
        select(server, WorldPreset.TECHNOLOGY);
    }

    private void checkTechnologyAndSwitchToClassic(ServerPlayer player) {
        checkServerState(player, WorldPreset.TECHNOLOGY);
        require(!AbilityMovement.tryActivate(player, KineticAbility.KINETIC_DASH), "server rejected the explicitly disabled ability");
        expectWorkbench(player, true);
        var unprivileged = player.createCommandSourceStack().withPermission(0);
        try {
            unprivileged.getServer().getCommands().getDispatcher().execute("stepforward preset classic", unprivileged);
            throw new IllegalStateException("A non-operator unexpectedly ran the preset command");
        } catch (CommandSyntaxException expected) {
            require(readPreset(player.server) == WorldPreset.TECHNOLOGY, "permission failure left the preset untouched");
        }
        select(player.server, WorldPreset.CLASSIC);
    }

    private void checkClassicAndSwitchToVanilla(ServerPlayer player) {
        checkServerState(player, WorldPreset.CLASSIC);
        require(StepServer.policy(player).mode() == MovementMode.CLASSIC && !StepServer.policy(player).allowPlayerModes(),
            "Classic enforced its movement mode on the server");
        require(run(player.createCommandSourceStack().withPermission(0), "stepforward mode enhanced") == 0
            && ((StepPlayer) player).stepforward$preferredMode() == MovementMode.PRECISION,
            "Classic denied the command and retained the player's existing preference");
        expectWorkbench(player, false);
        select(player.server, WorldPreset.VANILLA_PLUS);
    }

    private void checkFailedSwitchAndFileReload(ServerPlayer player) {
        var server = player.server;
        checkServerState(player, WorldPreset.VANILLA_PLUS);
        require(StepServer.policy(player).mode() == MovementMode.PRECISION, "permitted player mode came back after Classic");
        checkOverrideFiles(server);
        var energyPath = config(server, ENERGY_FILE);
        write(energyPath, "capacity=bad\n");
        var original = StepServer.configuredSettings(server);
        require(run(server.createCommandSourceStack(), "stepforward preset technology") == 0
            && readPreset(server) == WorldPreset.VANILLA_PLUS && StepServer.configuredSettings(server) == original,
            "an invalid override left both the persisted preset and live policy intact");
        write(energyPath, OVERRIDES.get(ENERGY_FILE));
        require(run(server.createCommandSourceStack(), "stepforward preset unknown") == 0, "unknown preset was rejected");
        try {
            StepConfig.savePreset(config(server, StepConfig.PRESET_FILE), WorldPreset.TECHNOLOGY);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
        require(run(server.createCommandSourceStack(), "stepforward reload") == 1, "manual preset setting took effect on reload");
    }

    private static void checkServerState(ServerPlayer player, WorldPreset expected) {
        var server = player.server;
        require(readPreset(server) == expected, "selected preset persisted to its own file");
        var settings = StepServer.configuredSettings(server);
        require(settings.stepping().height() == 1.35F && settings.stepping().limit() == 1.45F && !settings.stepping().sprinting()
            && settings.momentum().enabled() && settings.abilities().allows(KineticAbility.LONG_JUMP, false)
            && !settings.abilities().allows(KineticAbility.KINETIC_DASH, false), "movement and ability overrides survived");
        require(settings.energy().enabled() == (expected == WorldPreset.TECHNOLOGY)
            && settings.energy().capacity() == 72 && settings.energy().emergencyReserve() == 9,
            "preset energy switch respected individual values");
        require(!settings.technology().enabled(Feature.CHARGER)
            && settings.technology().enabled(Feature.WORKBENCH) == (expected != WorldPreset.CLASSIC),
            "technology master switch and individual station override both applied");
    }

    private static void checkClientOverrides(LocalPlayer player) {
        require(StepAssist.momentumPolicy(player).enabled() && !StepAssist.activePolicy(player).sprinting()
            && StepAssist.clientAllowsAbility(KineticAbility.LONG_JUMP.mask())
            && !StepAssist.clientAllowsAbility(KineticAbility.KINETIC_DASH.mask()), "client received server-enforced overrides");
    }

    private void expectWorkbench(ServerPlayer player, boolean enabled) {
        var hit = new BlockHitResult(Vec3.atCenterOf(workbench).add(0, 0.5, 0), Direction.UP, workbench, false);
        player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        require((player.containerMenu instanceof WorkbenchMenu) == enabled, "server enforced Workbench access");
        if (enabled) {
            player.closeContainer();
        }
    }

    private void dedicated(Minecraft game, LocalPlayer player) {
        switch (stage) {
            case INITIAL -> {
                require(observes(MovementMode.CLASSIC, 0) && Math.abs(player.maxUpStep() - 1.0F) < 0.001F,
                    "fresh dedicated world had server-enforced Classic stepping");
                player.connection.sendCommand("stepforward preset technology");
                player.connection.sendCommand("stepforward mode enhanced");
                advance(Stage.LOCKED);
            }
            case LOCKED -> {
                if (ticks == 24) {
                    require(observes(MovementMode.CLASSIC, 0) && !StepAssist.activePolicy(player).allowPlayerModes(),
                        "dedicated Survival player could not override the preset or change mode");
                    signal(game, WorldPreset.TECHNOLOGY);
                    advance(Stage.TECHNOLOGY);
                }
            }
            case TECHNOLOGY -> {
                if (observes(MovementMode.ADAPTIVE, 72_000)) {
                    require(StepAssist.activePolicy(player).allowPlayerModes(), "Technology restored player choice");
                    player.connection.sendCommand("stepforward mode precision");
                    advance(Stage.PREFERRED);
                }
            }
            case PREFERRED -> {
                if (observes(MovementMode.PRECISION, 72_000)) {
                    signal(game, WorldPreset.VANILLA_PLUS);
                    advance(Stage.VANILLA_PLUS);
                }
            }
            case VANILLA_PLUS -> {
                if (observes(MovementMode.PRECISION, 0)) {
                    finish(game, "dedicated presets=classic/technology/vanilla-plus capacity_override=72 "
                        + "permission_lock=true preference=retained");
                }
            }
            default -> throw new IllegalStateException("Unexpected dedicated preset test stage " + stage);
        }
    }

    private static void checkOverrideFiles(MinecraftServer server) {
        OVERRIDES.forEach((name, before) -> {
            try {
                require(Files.readString(config(server, name)).equals(before), "override file preserved verbatim " + name);
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        });
    }

    private static boolean observes(MovementMode mode, int capacity) {
        var hud = StepAssist.clientHud();
        return StepAssist.clientMode() == mode && hud != null && hud.capacityUnits() == capacity;
    }

    private static void select(MinecraftServer server, WorldPreset preset) {
        require(run(server.createCommandSourceStack(), "stepforward preset " + preset.id()) == 1,
            "operator selected " + preset.id());
    }

    private static int run(CommandSourceStack source, String command) {
        try {
            return source.getServer().getCommands().getDispatcher().execute(command, source);
        } catch (CommandSyntaxException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void submit(Minecraft game, LocalPlayer player, Consumer<ServerPlayer> action) {
        var server = game.getSingleplayerServer();
        var id = player.getUUID();
        server.submit(() -> action.accept(server.getPlayerList().getPlayer(id))).join();
    }

    private static WorldPreset readPreset(MinecraftServer server) {
        try {
            return StepConfig.preset(config(server, StepConfig.PRESET_FILE));
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static Path config(MinecraftServer server, String filename) {
        return server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(filename);
    }

    private static void signal(Minecraft game, WorldPreset preset) {
        write(game.gameDirectory.toPath().resolve("stepforward-preset-playtest.stage"), preset.id());
    }

    private static void write(Path path, String value) {
        try {
            Files.writeString(path, value);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void advance(Stage next) {
        stage = next;
        ticks = 0;
    }

    private void finish(Minecraft game, String result) {
        System.out.println("STEP_FORWARD_TEST PASS preset_" + result);
        game.stop();
    }

    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new IllegalStateException("Preset playtest: " + reason);
        }
    }

    private enum Stage {
        INITIAL, LOCKED, TECHNOLOGY, CLASSIC, PREFERRED, VANILLA_PLUS, FILE_RELOAD
    }
}
