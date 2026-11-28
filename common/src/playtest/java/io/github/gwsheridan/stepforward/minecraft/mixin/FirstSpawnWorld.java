package io.github.gwsheridan.stepforward.minecraft.mixin;

import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.config.WorldPreset;
import io.github.gwsheridan.stepforward.minecraft.StepServer;
import java.io.IOException;
import java.nio.file.Files;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.progress.ChunkProgressListener;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class FirstSpawnWorld {
    @Inject(method = "prepareLevels", at = @At("TAIL"))
    private void stepforward$setupTrack(ChunkProgressListener progress, CallbackInfo callback) {
        if (!Boolean.getBoolean("stepforward.firstSpawnTest")) {
            return;
        }
        MinecraftServer server = (MinecraftServer) (Object) this;
        boolean analyser = Boolean.getBoolean("stepforward.analyserTest");
        boolean momentum = Boolean.getBoolean("stepforward.momentumTest") || analyser;
        boolean hud = Boolean.getBoolean("stepforward.hudTest") || Boolean.getBoolean("stepforward.effectsTest");
        boolean abilities = Boolean.getBoolean("stepforward.abilityTest") || hud;
        boolean energy = Boolean.getBoolean("stepforward.energyTest") || Boolean.getBoolean("stepforward.workbenchTest")
            || Boolean.getBoolean("stepforward.chargerTest") || Boolean.getBoolean("stepforward.assemblyTest") || analyser || hud;
        boolean disableWorkbench = Boolean.getBoolean("stepforward.disableWorkbench");
        boolean technologySpawn = Boolean.getBoolean("stepforward.technologySpawnTest");
        if (momentum || abilities || energy || disableWorkbench || technologySpawn) {
            var config = server.getWorldPath(LevelResource.ROOT).resolve("serverconfig");
            try {
                if (technologySpawn) {
                    StepConfig.savePreset(config.resolve(StepConfig.PRESET_FILE), WorldPreset.TECHNOLOGY);
                }
                if (momentum) {
                    Files.writeString(config.resolve("stepforward-momentum.properties"), "momentum.enabled=true\n");
                }
                if (abilities) {
                    Files.writeString(config.resolve("stepforward-abilities.properties"),
                        hud ? "enabled=true\nkinetic_dash.cooldown=100\n" : "enabled=true\n");
                }
                if (energy) {
                    String settings = "enabled=true\nemergency-reserve=2\n";
                    Files.writeString(config.resolve("stepforward-energy.properties"),
                        hud ? settings + "capacity=80\nenergy-per-block=0\n" : settings);
                }
                if (disableWorkbench) {
                    Files.writeString(config.resolve("stepforward-technology.properties"), "workbench.enabled=false\n");
                }
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "stepforward reload");
            if (momentum && !StepServer.configuredSettings(server).momentum().enabled()) {
                throw new IllegalStateException("Momentum policy did not take effect");
            }
            if (technologySpawn && !StepServer.configuredSettings(server).energy().enabled()) {
                throw new IllegalStateException("The Technology preset did not enable Kinetic Energy");
            }
        }
        ServerLevel level = server.overworld();
        int floor = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, 0, 0);
        level.setDefaultSpawnPos(new BlockPos(0, floor, 0), 0.0F);
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, server);
        for (int x = -2; x <= 2; x++) {
            for (int z = 3; z <= 14; z++) {
                level.setBlockAndUpdate(new BlockPos(x, floor, z), Blocks.STONE.defaultBlockState());
                if (z >= 5) {
                    var top = z <= 6 ? Blocks.STONE_SLAB : Blocks.STONE;
                    level.setBlockAndUpdate(new BlockPos(x, floor + 1, z), top.defaultBlockState());
                }
                if (z >= 9) {
                    level.setBlockAndUpdate(new BlockPos(x, floor + 2, z), Blocks.STONE.defaultBlockState());
                }
                if (z >= 13) {
                    level.setBlockAndUpdate(new BlockPos(x, floor + 3, z), Blocks.STONE.defaultBlockState());
                }
                if (z >= 12) {
                    level.setBlockAndUpdate(new BlockPos(x, floor + 5, z), Blocks.STONE.defaultBlockState());
                }
            }
        }
        System.out.println("STEP_FORWARD_TEST world_ready floor=" + floor);
    }
}
