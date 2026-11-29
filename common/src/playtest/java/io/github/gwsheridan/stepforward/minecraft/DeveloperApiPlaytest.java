package io.github.gwsheridan.stepforward.minecraft;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

public final class DeveloperApiPlaytest {
    private static final boolean KUBEJS = Boolean.getBoolean("stepforward.kubejsTest");
    private static final int REGISTERED_X = 16;
    private static final int ORDINARY_X = 22;
    private static final int LANE_Z = 16;

    private final MinecraftServer server;
    private final UUID playerId;
    private final int floor;
    private int stage;
    private int ticks;
    private double disabledStride;
    private double registeredStride;

    public static void freshSpawn(ServerPlayer player) {
        if (!KUBEJS) {
            try {
                Class.forName("dev.latvian.mods.kubejs.KubeJS", false, DeveloperApiPlaytest.class.getClassLoader());
                throw new IllegalStateException("KubeJS was present in the baseline playtest");
            } catch (ClassNotFoundException expected) {
                System.out.println("STEP_FORWARD_TEST PASS kubejs_absent");
            }
        }
        checkReading(player, "fresh");
    }

    public DeveloperApiPlaytest(Minecraft game, LocalPlayer player) {
        server = game.getSingleplayerServer();
        playerId = player.getUUID();
        floor = player.level().getMinBuildHeight() + 4;
        server.submit(() -> {
            var live = server.getPlayerList().getPlayer(playerId);
            checkReading(live, "fresh");
            require(command(live, "stepforward mode enhanced") == 1, "player could select a mode before the server lock");
            checkReading(live, "preference");

            write("stepforward.properties", "mode=classic\nheight=1.0\nmax-height=1.0\nallow-player-modes=false\n");
            write("stepforward-energy.properties", energy(true, 10));
            reload(live);
            var account = ((StepPlayer) live).stepforward$energy();
            account.restore(17_250);
            require(command(live, "stepforward mode enhanced") == 0, "server rejected a player mode change");
            checkReading(live, "locked");
            require(account.units() == 17_250, "querying the capped balance left stored KE intact");

            write("stepforward-energy.properties", energy(false, 10));
            reload(live);
            checkReading(live, "ke_off");
            require(account.units() == 17_250, "querying with KE off preserved the stored balance");

            write("stepforward-energy.properties", energy(true, 30));
            reload(live);
            live.setItemSlot(EquipmentSlot.FEET, new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS)));
            // Equipment attributes are reconciled by the entity tick before querying the equipped player.
            placeLane(live, REGISTERED_X, Blocks.SMOOTH_STONE);
            placeLane(live, ORDINARY_X, Blocks.STONE);
            teleport(live, REGISTERED_X);
            require(close(MomentumSurfaces.groundGrip(live, Blocks.SMOOTH_STONE.defaultBlockState()), 0.1)
                && close(MomentumSurfaces.groundGrip(live, Blocks.ICE.defaultBlockState()), 0.45),
                "server registered traction and retained world tag precedence");
        }).join();
    }

    public void tick(Minecraft game, LocalPlayer player) {
        require(++ticks < 400, "timed out waiting for surface test stage " + stage);
        int lane = stage == 2 ? ORDINARY_X : REGISTERED_X;
        if (ticks < 20 || !player.onGround() || Math.abs(player.getX() - (lane + 0.5)) > 0.05
            || Math.abs(player.getZ() - (LANE_Z + 0.5)) > 0.05
            || StepAssist.momentumPolicy(player).enabled() != (stage != 0)) {
            return;
        }

        if (stage == 0) {
            server.submit(() -> {
                var live = server.getPlayerList().getPlayer(playerId);
                checkReading(live, "equipped");
                live.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
            }).join();
            disabledStride = stride(player);
            require(close(MomentumSurfaces.groundGrip(player, Blocks.SMOOTH_STONE.defaultBlockState()), 1.0),
                "a disabled server did not send surface overrides");
            server.submit(() -> {
                var live = server.getPlayerList().getPlayer(playerId);
                write("stepforward-momentum.properties", "momentum.enabled=true\n");
                reload(live);
                teleport(live, REGISTERED_X);
            }).join();
        } else if (stage == 1) {
            require(close(MomentumSurfaces.groundGrip(player, Blocks.SMOOTH_STONE.defaultBlockState()), 0.1)
                && close(MomentumSurfaces.groundGrip(player, Blocks.ICE.defaultBlockState()), 0.45),
                "client used the synchronized registration and world tag priority");
            registeredStride = stride(player);
            server.submit(() -> teleport(server.getPlayerList().getPlayer(playerId), ORDINARY_X)).join();
        } else {
            double ordinaryStride = stride(player);
            require(registeredStride > 0.0 && registeredStride < 0.5 * ordinaryStride && ordinaryStride < disabledStride,
                "ground movement matched the surface hook and disabled setting: " + registeredStride + "/" + ordinaryStride
                    + "/" + disabledStride);
            String probe = KUBEJS ? "kubejs_surface" : "api_surface";
            System.out.println("STEP_FORWARD_TEST PASS " + probe + " custom=" + registeredStride + " ordinary=" + ordinaryStride
                + " momentum_disabled=" + disabledStride + " server_sync=true tag_priority=true");
            game.stop();
            return;
        }
        stage++;
        ticks = 0;
    }

    private static double stride(LocalPlayer player) {
        player.setYRot(0);
        player.setDeltaMovement(Vec3.ZERO);
        var start = player.position();
        player.travel(new Vec3(0.0, 0.0, 1.0));
        return player.position().subtract(start).horizontalDistance();
    }

    private void placeLane(ServerPlayer player, int center, Block surface) {
        for (int x = center - 1; x <= center + 1; x++) {
            for (int z = LANE_Z - 1; z <= LANE_Z + 1; z++) {
                player.serverLevel().setBlockAndUpdate(new BlockPos(x, floor - 1, z), surface.defaultBlockState());
            }
        }
    }

    private void teleport(ServerPlayer player, int lane) {
        player.connection.teleport(lane + 0.5, floor, LANE_Z + 0.5, 0, 0);
    }

    private static void checkReading(ServerPlayer player, String phase) {
        if (!KUBEJS) {
            require(command(player, "stepforwardapitest " + phase) == 1, "separate add-on asserted " + phase);
            return;
        }
        var report = new ScriptReport();
        var source = player.createCommandSourceStack().withSource(report);
        int result = command(source, "stepforward_kubejs_status");
        String expected = switch (phase) {
            case "fresh" -> "KE disabled | Mode adaptive | Step height 1.25 blocks";
            case "preference" -> "KE disabled | Mode enhanced | Step height 1.25 blocks";
            case "locked" -> "10.000 KE | Mode classic | Step height 1.00 blocks";
            case "ke_off" -> "KE disabled | Mode classic | Step height 1.00 blocks";
            case "equipped" -> "17.250 KE | Mode classic | Step height 1.50 blocks";
            default -> throw new IllegalArgumentException("Unknown player reading phase " + phase);
        };
        require(result == 1 && expected.equals(report.message), "KubeJS reading " + phase + " was " + report.message);
        System.out.println("STEP_FORWARD_TEST PASS kubejs_player_" + phase + " " + report.message);
    }

    private static int command(ServerPlayer player, String command) {
        return command(player.createCommandSourceStack().withPermission(4), command);
    }

    private static int command(CommandSourceStack source, String command) {
        try {
            return source.dispatcher().execute(command, source);
        } catch (CommandSyntaxException exception) {
            throw new IllegalStateException("Developer API fixture could not run " + command, exception);
        }
    }

    private void reload(ServerPlayer player) {
        require(command(player, "stepforward reload") == 1, "world settings reloaded");
    }

    private void write(String file, String settings) {
        var path = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig").resolve(file);
        try {
            Files.writeString(path, settings);
        } catch (IOException exception) {
            throw new IllegalStateException("Could not write test world settings", exception);
        }
    }

    private static String energy(boolean enabled, int capacity) {
        return "enabled=" + enabled + "\ncapacity=" + capacity + "\nemergency-reserve=0\nenergy-per-block=0\n";
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) < 0.00001;
    }

    private static void require(boolean condition, String reason) {
        if (!condition) {
            throw new IllegalStateException("Developer API test: " + reason);
        }
    }

    private static final class ScriptReport implements CommandSource {
        private String message;

        @Override
        public void sendSystemMessage(Component component) {
            message = component.getString();
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
