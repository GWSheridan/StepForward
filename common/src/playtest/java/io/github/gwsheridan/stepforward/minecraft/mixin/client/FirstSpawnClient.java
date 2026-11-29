package io.github.gwsheridan.stepforward.minecraft.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gwsheridan.stepforward.minecraft.AbilityMovement;
import io.github.gwsheridan.stepforward.minecraft.AnalyserPlaytest;
import io.github.gwsheridan.stepforward.minecraft.AssemblyPlaytest;
import io.github.gwsheridan.stepforward.minecraft.CalibrationPlaytest;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.ChargerMultiplayerPlaytest;
import io.github.gwsheridan.stepforward.minecraft.ChargerPlaytest;
import io.github.gwsheridan.stepforward.minecraft.DeveloperApiPlaytest;
import io.github.gwsheridan.stepforward.minecraft.WorkbenchPlaytest;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.client.User;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.CameraType;
import net.minecraft.client.Screenshot;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import io.github.gwsheridan.stepforward.minecraft.StepAttributes;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.minecraft.client.HudPlaytest;
import io.github.gwsheridan.stepforward.minecraft.client.CuePlaytest;
import io.github.gwsheridan.stepforward.minecraft.ModpackPlaytest;
import io.github.gwsheridan.stepforward.minecraft.PresetPlaytest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.lwjgl.glfw.GLFW;

@Mixin(Minecraft.class)
abstract class FirstSpawnClient {
    @Shadow @Final @Mutable private User user;

    @Unique private boolean stepforward$created;
    @Unique private int stepforward$elapsed;
    @Unique private double stepforward$floor;
    @Unique private int stepforward$stage;
    @Unique private int stepforward$stopTicks;
    @Unique private int stepforward$worldWait;
    @Unique private boolean stepforward$sampledSmoothedCamera;
    @Unique private boolean stepforward$sampledInputAcceleration;
    @Unique private boolean stepforward$capturedLanding;
    @Unique private boolean stepforward$capturedApproach;
    @Unique private double stepforward$dashStart;
    @Unique private int stepforward$energyBeforeDash;
    @Unique private WorkbenchPlaytest stepforward$workbench;
    @Unique private ChargerPlaytest stepforward$charger;
    @Unique private ChargerMultiplayerPlaytest stepforward$chargerMultiplayer;
    @Unique private AnalyserPlaytest stepforward$analyser;
    @Unique private CalibrationPlaytest stepforward$calibration;
    @Unique private AssemblyPlaytest stepforward$assembly;
    @Unique private HudPlaytest stepforward$hud;
    @Unique private CuePlaytest stepforward$effects;
    @Unique private boolean stepforward$effectsReady;
    @Unique private ModpackPlaytest stepforward$modpack;
    @Unique private PresetPlaytest stepforward$presets;
    @Unique private DeveloperApiPlaytest stepforward$developerApi;
    @Unique private Runnable stepforward$followup;

    @Inject(method = "tick", at = @At("TAIL"))
    private void stepforward$runTest(CallbackInfo callback) {
        if (!Boolean.getBoolean("stepforward.firstSpawnTest")) {
            return;
        }
        Minecraft game = (Minecraft) (Object) this;
        if (stepforward$followup != null) {
            stepforward$followup.run();
            return;
        }
        String chargerRole = System.getProperty("stepforward.chargerRole", "");
        if (!stepforward$created) {
            if (!game.isGameLoadFinished() || game.getOverlay() != null) {
                return;
            }
            stepforward$created = true;
            if (Boolean.getBoolean("stepforward.verifyFtbQuestsAbsent")) {
                try {
                    Class.forName("dev.ftb.mods.ftbquests.quest.ServerQuestFile", false, getClass().getClassLoader());
                    throw new IllegalStateException("FTB Quests was installed in the baseline playtest");
                } catch (ClassNotFoundException expected) {
                    System.out.println("STEP_FORWARD_TEST PASS ftb_quests_absent");
                }
            }
            if (Boolean.getBoolean("stepforward.verifyReiAbsent")) {
                try {
                    Class.forName("me.shedaniel.rei.api.client.plugins.REIClientPlugin", false, getClass().getClassLoader());
                    throw new IllegalStateException("REI was installed in the baseline playtest");
                } catch (ClassNotFoundException expected) {
                    System.out.println("STEP_FORWARD_TEST PASS rei_absent");
                }
            }
            if (Boolean.getBoolean("stepforward.verifyEmiAbsent")) {
                try {
                    Class.forName("dev.emi.emi.api.EmiPlugin", false, getClass().getClassLoader());
                    throw new IllegalStateException("EMI was installed in the baseline playtest");
                } catch (ClassNotFoundException expected) {
                    System.out.println("STEP_FORWARD_TEST PASS emi_absent");
                }
            }
            if (Boolean.getBoolean("stepforward.verifyCuriosAbsent")) {
                try {
                    Class.forName("top.theillusivec4.curios.api.CuriosApi", false, getClass().getClassLoader());
                    throw new IllegalStateException("Curios was installed in the baseline playtest");
                } catch (ClassNotFoundException expected) {
                    System.out.println("STEP_FORWARD_TEST PASS curios_absent");
                }
            }
            if (Boolean.getBoolean("stepforward.verifyAccessoriesAbsent")) {
                try {
                    Class.forName("io.wispforest.accessories.api.AccessoriesCapability", false, getClass().getClassLoader());
                    throw new IllegalStateException("Accessories was installed in the baseline playtest");
                } catch (ClassNotFoundException expected) {
                    System.out.println("STEP_FORWARD_TEST PASS accessories_absent");
                }
            }
            if (Boolean.getBoolean("stepforward.verifyTrinketsAbsent")) {
                try {
                    Class.forName("dev.emi.trinkets.api.TrinketsApi", false, getClass().getClassLoader());
                    throw new IllegalStateException("Trinkets was installed in the baseline playtest");
                } catch (ClassNotFoundException expected) {
                    System.out.println("STEP_FORWARD_TEST PASS trinkets_absent");
                }
            }
            if (Boolean.getBoolean("stepforward.verifyExternalEnergyApiAbsent")) {
                try {
                    Class.forName("team.reborn.energy.api.EnergyStorage", false, getClass().getClassLoader());
                    throw new IllegalStateException("The Fabric Energy API was installed in the baseline playtest");
                } catch (ClassNotFoundException expected) {
                    System.out.println("STEP_FORWARD_TEST PASS external_energy_api_absent");
                }
            }
            if (Boolean.getBoolean("stepforward.verifyCuriosAbsent") && Boolean.getBoolean("stepforward.verifyAccessoriesAbsent")
                && Boolean.getBoolean("stepforward.verifyTrinketsAbsent")
                && Arrays.stream(game.options.keyMappings).anyMatch(key -> key.getName().equals("key.stepforward.curios_core"))) {
                throw new IllegalStateException("The equipped Core key was registered without an accessory mod");
            }
            game.options.pauseOnLostFocus = false;
            game.options.renderDistance().set(4);
            game.options.simulationDistance().set(5);
            if (Boolean.getBoolean("stepforward.effectsTest")) {
                stepforward$effects = new CuePlaytest(game);
            }
            String dedicated = System.getProperty("stepforward.testDedicated", "");
            if (!dedicated.isEmpty()) {
                if (!chargerRole.isEmpty()) {
                    String name = chargerRole.equals("sender") ? "SFSender" : "SFReceiver";
                    user = new User(name, UUIDUtil.createOfflinePlayerUUID(name), "", Optional.empty(), Optional.empty(),
                        User.Type.LEGACY);
                }
                ConnectScreen.startConnecting(game.screen, game, ServerAddress.parseString(dedicated),
                    new ServerData("Step Forward playtest", dedicated, ServerData.Type.OTHER), false, null);
                return;
            }
            game.createWorldOpenFlows().createFreshLevel("step-assist-" + System.currentTimeMillis(),
                new LevelSettings("Step Assist first spawn test", GameType.SURVIVAL, false, Difficulty.PEACEFUL,
                    false, new GameRules(), WorldDataConfiguration.DEFAULT),
                new WorldOptions(44086L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                    .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                game.screen);
            return;
        }
        LocalPlayer player = game.player;
        if (stepforward$developerApi != null && player != null) {
            stepforward$developerApi.tick(game, player);
            return;
        }
        if (stepforward$presets != null && player != null) {
            stepforward$presets.tick(game, player);
            return;
        }
        if (stepforward$modpack != null && player != null) {
            stepforward$modpack.tick(game, player);
            return;
        }
        if (stepforward$effectsReady && player != null) {
            stepforward$effects.tick(game, player);
            return;
        }
        if (stepforward$hud != null && player != null) {
            stepforward$hud.tick(game, player);
            return;
        }
        if (stepforward$assembly != null && player != null) {
            stepforward$assembly.tick(game, player);
            return;
        }
        if (stepforward$calibration != null && player != null) {
            stepforward$calibration.tick(game, player);
            return;
        }
        if (stepforward$analyser != null && player != null) {
            stepforward$analyser.tick(game, player);
            return;
        }
        if (player != null && (stepforward$chargerMultiplayer != null || chargerRole.equals("reload"))) {
            if (stepforward$chargerMultiplayer == null) {
                stepforward$chargerMultiplayer = new ChargerMultiplayerPlaytest(chargerRole);
            }
            stepforward$chargerMultiplayer.tick(game, player);
            return;
        }
        if (stepforward$charger != null && player != null) {
            stepforward$charger.tick(game, player);
            return;
        }
        if (stepforward$workbench != null && player != null) {
            stepforward$workbench.tick(game, player);
            return;
        }
        if (player == null || game.screen != null || !player.onGround() && stepforward$stage == 0) {
            if (game.screen instanceof DisconnectedScreen || ++stepforward$worldWait > 1600) {
                throw new IllegalStateException("The first-spawn world did not open");
            }
            return;
        }
        if (++stepforward$elapsed > 240) {
            throw new IllegalStateException("First-spawn route stalled at stage " + stepforward$stage
                + " position " + player.position());
        }
        if (stepforward$stage >= 6) {
            stepforward$runAbilityTest(game, player);
            return;
        }
        game.options.keyJump.setDown(false);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        if (stepforward$stage == 0) {
            if (!player.getInventory().isEmpty() || !StepAssist.activePolicy(player).enabled()
                || player.isCreative() || player.getZ() >= 2.0 || Math.abs(player.getX() - 0.5) > 0.25) {
                throw new IllegalStateException("First spawn is not unassisted Survival at the start: "
                    + player.position() + " " + StepAssist.activePolicy(player));
            }
            stepforward$floor = player.getY();
            stepforward$stage = 1;
            System.out.println("STEP_FORWARD_TEST first_spawn inventory_empty client_height=" + player.maxUpStep());
            if (Boolean.getBoolean("stepforward.technologySpawnTest")) {
                PresetPlaytest.checkTechnologySpawn(player);
            }
            var server = game.getSingleplayerServer();
            if (server != null) {
                var playerId = player.getUUID();
                server.submit(() -> {
                    ServerPlayer serverPlayer = server.getPlayerList().getPlayer(playerId);
                    if (((StepPlayer) serverPlayer).stepforward$energy().units() != 0) {
                        throw new IllegalStateException("A fresh Survival player should start with zero KE");
                    }
                    if (Boolean.getBoolean("stepforward.developerApiTest")) {
                        DeveloperApiPlaytest.freshSpawn(serverPlayer);
                    }
                }).join();
                System.out.println("STEP_FORWARD_TEST first_spawn_energy=0");
            }
        }
        if (!stepforward$capturedApproach && stepforward$stage == 1 && player.getZ() > 1.25) {
            stepforward$capturedApproach = true;
            stepforward$capture(game, "01-approaching-full-block.png");
        }
        if (!stepforward$capturedLanding && stepforward$stage == 2 && player.getZ() > 3.65) {
            stepforward$capturedLanding = true;
            stepforward$capture(game, "02-on-full-block.png");
        }
        double rise = player.getY() - stepforward$floor;
        if (Boolean.getBoolean("stepforward.momentumTest") && !stepforward$sampledInputAcceleration && player.getZ() > 0.50001) {
            var firstDisplacement = player.getZ() - 0.5;
            if (!StepAssist.momentumPolicy(player).enabled() || firstDisplacement > 0.055) {
                throw new IllegalStateException("Momentum policy or gradual acceleration failed: " + firstDisplacement);
            }
            stepforward$sampledInputAcceleration = true;
            System.out.println("STEP_FORWARD_TEST momentum_initial_displacement=" + firstDisplacement);
        }
        if (stepforward$stage == 1 && rise >= 0.999) {
            stepforward$checkStage(player, 1.0, "walked_full_block");
        } else if (stepforward$stage == 2 && rise >= 1.499) {
            stepforward$checkStage(player, 1.5, "walked_slab");
        } else if (stepforward$stage == 3 && rise >= 1.999) {
            stepforward$checkStage(player, 2.0, "walked_uneven_terrain");
        } else if (stepforward$stage == 4 && rise >= 2.999) {
            if (!player.isSprinting()) {
                throw new IllegalStateException("Player climbed the sprint obstacle without sprinting");
            }
            stepforward$checkStage(player, 3.0, "sprinted_full_block");
        }
        if (((StepPlayer) player).stepforward$camera().active(Util.getMillis()) && game.gameRenderer.getMainCamera().isInitialized()) {
            double renderedY = game.gameRenderer.getMainCamera().getPosition().y;
            if (player.getY() + player.getEyeHeight() - renderedY > 0.12) {
                stepforward$sampledSmoothedCamera = true;
            }
        }
        if (!System.getProperty("stepforward.testDedicated", "").isEmpty() && stepforward$stage == 2 && player.getZ() > 3.25) {
            game.options.keyUp.setDown(false);
            if (++stepforward$stopTicks >= 40) {
                if (Math.abs(rise - 1.0) > 0.02 || !stepforward$sampledSmoothedCamera) {
                    throw new IllegalStateException("The dedicated server did not accept the full-block step");
                }
                System.out.println("STEP_FORWARD_TEST PASS dedicated_first_spawn position=" + player.position());
                if (!chargerRole.isEmpty()) {
                    stepforward$chargerMultiplayer = new ChargerMultiplayerPlaytest(chargerRole);
                } else if (Boolean.getBoolean("stepforward.analyserTest")) {
                    stepforward$analyser = new AnalyserPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.calibrationTest")) {
                    stepforward$calibration = new CalibrationPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.assemblyTest")) {
                    stepforward$assembly = new AssemblyPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.hudTest")) {
                    stepforward$hud = new HudPlaytest(game);
                } else if (stepforward$effects != null) {
                    stepforward$effectsReady = true;
                } else if (Boolean.getBoolean("stepforward.modpackTest")) {
                    stepforward$modpack = new ModpackPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.presetTest")) {
                    stepforward$presets = new PresetPlaytest();
                } else {
                    game.stop();
                }
            }
            return;
        }
        if (rise > 3.02) {
            throw new IllegalStateException("Headroom test unexpectedly climbed at " + player.position());
        }
        if (stepforward$stage >= 5 && player.getZ() > 12.55) {
            stepforward$stopTicks++;
            game.options.keyUp.setDown(stepforward$stopTicks < 15);
            game.options.keySprint.setDown(false);
            var server = game.getSingleplayerServer();
            var playerId = player.getUUID();
            if (stepforward$stopTicks == 15) {
                var serverPosition = server.submit(() -> server.getPlayerList().getPlayer(playerId).position()).join();
                if (serverPosition.distanceTo(player.position()) > 0.35 || !stepforward$sampledSmoothedCamera) {
                    throw new IllegalStateException("Camera or server acceptance failed: " + serverPosition
                        + " " + player.position() + " camera_sample=" + stepforward$sampledSmoothedCamera);
                }
                System.out.println("STEP_FORWARD_TEST PASS low_ceiling camera_sample server_position=" + serverPosition);
                server.submit(() -> stepforward$testAttributes(server.getPlayerList().getPlayer(playerId))).join();
            } else if (stepforward$stopTicks == 25) {
                server.submit(() -> {
                    var serverPlayer = server.getPlayerList().getPlayer(playerId);
                    stepforward$expectHeight(serverPlayer, 1.8F);
                    serverPlayer.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
                }).join();
            } else if (stepforward$stopTicks == 35) {
                server.submit(() -> {
                    var serverPlayer = server.getPlayerList().getPlayer(playerId);
                    stepforward$expectHeight(serverPlayer, 1.25F);
                    if (server.getRecipeManager().byKey(StepEquipment.BOOTS).isEmpty()
                        || server.getRecipeManager().byKey(StepEquipment.CORE).isEmpty()) {
                        throw new IllegalStateException("Kinetic equipment recipes did not load");
                    }
                    serverPlayer.setItemSlot(EquipmentSlot.FEET, new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.BOOTS)));
                }).join();
                if (Boolean.getBoolean("stepforward.captureProof")) {
                    game.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                }
            } else if (stepforward$stopTicks == 39) {
                stepforward$capture(game, "03-worn-kinetic-boots.png");
            } else if (stepforward$stopTicks == 40) {
                if (Boolean.getBoolean("stepforward.captureProof")) {
                    game.options.setCameraType(CameraType.FIRST_PERSON);
                }
                server.submit(() -> {
                    var serverPlayer = server.getPlayerList().getPlayer(playerId);
                    stepforward$expectHeight(serverPlayer, 1.5F);
                    serverPlayer.getItemBySlot(EquipmentSlot.FEET).hurtAndBreak(1024, serverPlayer, EquipmentSlot.FEET);
                }).join();
            } else if (stepforward$stopTicks == 45) {
                server.submit(() -> {
                    var serverPlayer = server.getPlayerList().getPlayer(playerId);
                    stepforward$expectHeight(serverPlayer, 1.25F);
                    if (!serverPlayer.getInventory().isEmpty()) {
                        throw new IllegalStateException("Equipment fixture did not clear the inventory");
                    }
                }).join();
                System.out.println("STEP_FORWARD_TEST PASS external_arithmetic_and_equipment_changes");
                System.out.println("STEP_FORWARD_TEST PASS kinetic_boots_recipe_equip_and_break");
                if (Boolean.getBoolean("stepforward.energyTest")) {
                    server.submit(() -> stepforward$checkCore(server.getPlayerList().getPlayer(playerId))).join();
                    System.out.println("STEP_FORWARD_TEST PASS kinetic_core_transfer_conserves_energy");
                }
                String followup = System.getProperty("stepforward.firstSpawnFollowup");
                if (followup != null) {
                    try {
                        stepforward$followup = Class.forName(followup).asSubclass(Runnable.class)
                            .getConstructor(Minecraft.class).newInstance(game);
                    } catch (ReflectiveOperationException exception) {
                        throw new IllegalStateException("Could not start the first-spawn follow-up playtest", exception);
                    }
                } else if (Boolean.getBoolean("stepforward.workbenchTest") || Boolean.getBoolean("stepforward.disableWorkbench")) {
                    stepforward$workbench = new WorkbenchPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.chargerTest")) {
                    stepforward$charger = new ChargerPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.analyserTest")) {
                    stepforward$analyser = new AnalyserPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.calibrationTest")) {
                    stepforward$calibration = new CalibrationPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.assemblyTest")) {
                    stepforward$assembly = new AssemblyPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.hudTest")) {
                    stepforward$hud = new HudPlaytest(game);
                } else if (stepforward$effects != null) {
                    stepforward$effectsReady = true;
                } else if (Boolean.getBoolean("stepforward.modpackTest")) {
                    stepforward$modpack = new ModpackPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.presetTest")) {
                    stepforward$presets = new PresetPlaytest();
                } else if (Boolean.getBoolean("stepforward.developerApiTest")) {
                    stepforward$developerApi = new DeveloperApiPlaytest(game, player);
                } else if (Boolean.getBoolean("stepforward.abilityTest")) {
                    stepforward$stage = 6;
                    double floor = stepforward$floor;
                    server.submit(() -> {
                        var serverPlayer = server.getPlayerList().getPlayer(playerId);
                        serverPlayer.connection.teleport(0.5, floor, -4.5, 180.0F, 0.0F);
                    }).join();
                } else {
                    game.stop();
                }
            }
            return;
        }
        game.options.keyUp.setDown(true);
        game.options.keySprint.setDown(stepforward$stage == 4);
    }

    @Unique
    private void stepforward$checkStage(LocalPlayer player, double expectedRise, String name) {
        if (Math.abs(player.getY() - stepforward$floor - expectedRise) > 0.02
            || player.getDeltaMovement().y > 0.05) {
            throw new IllegalStateException("Unexpected jump or height during " + name + ": " + player.position());
        }
        stepforward$stage++;
        System.out.println("STEP_FORWARD_TEST " + name + " position=" + player.position());
    }

    @Unique
    private static void stepforward$testAttributes(ServerPlayer player) {
        var attribute = player.getAttribute(Attributes.STEP_HEIGHT);
        var addition = new AttributeModifier(ResourceLocation.fromNamespaceAndPath("fixture", "addition"),
            0.3, AttributeModifier.Operation.ADD_VALUE);
        var base = new AttributeModifier(ResourceLocation.fromNamespaceAndPath("fixture", "base"),
            -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        var total = new AttributeModifier(ResourceLocation.fromNamespaceAndPath("fixture", "total"),
            0.2, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        attribute.addTransientModifier(addition);
        attribute.addTransientModifier(base);
        attribute.addTransientModifier(total);
        stepforward$expectHeight(player, 1.25F);
        var owned = attribute.getModifier(StepAttributes.STEP_ASSIST);
        stepforward$expectHeight(player, 1.25F);
        if (owned == null || attribute.getModifier(StepAttributes.STEP_ASSIST) != owned
            || attribute.getModifier(addition.id()) != addition || attribute.getModifier(base.id()) != base
            || attribute.getModifier(total.id()) != total || Math.abs(attribute.getValue() - 1.25) > 1.0E-5) {
            throw new IllegalStateException("Attribute order, modifier preservation, or caching failed");
        }
        attribute.removeModifier(addition);
        attribute.removeModifier(base);
        attribute.removeModifier(total);
        attribute.addTransientModifier(new AttributeModifier(total.id(), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        stepforward$expectHeight(player, 1.25F);
        if (attribute.getModifier(StepAttributes.STEP_ASSIST) != null || attribute.getValue() != 0.0) {
            throw new IllegalStateException("Independent fallback changed the underlying vanilla attribute");
        }
        attribute.removeModifier(total.id());
        var boots = new ItemStack(Items.LEATHER_BOOTS);
        boots.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().add(Attributes.STEP_HEIGHT,
            new AttributeModifier(ResourceLocation.fromNamespaceAndPath("fixture", "boots"), 1.2,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET).build());
        player.setItemSlot(EquipmentSlot.FEET, boots);
    }

    @Unique
    private static void stepforward$expectHeight(ServerPlayer player, float expected) {
        float height = player.maxUpStep();
        if (Math.abs(height - expected) > 1.0E-5F) {
            throw new IllegalStateException("Expected step height " + expected + " but got " + height);
        }
    }

    @Unique
    private void stepforward$runAbilityTest(Minecraft game, LocalPlayer player) {
        var ability = KineticAbility.KINETIC_DASH;
        if (stepforward$stage == 6 && player.onGround() && player.getZ() < -4.4) {
            if (!StepAssist.clientAllowsAbility(ability.mask())) {
                throw new IllegalStateException("Server ability availability did not reach the client");
            }
            var key = Arrays.stream(game.options.keyMappings)
                .filter(binding -> binding.getName().equals("key.stepforward.kinetic_dash"))
                .findFirst().orElseThrow();
            var fixtureKey = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F8);
            key.setKey(fixtureKey);
            KeyMapping.resetMapping();
            if (Boolean.getBoolean("stepforward.energyTest")) {
                var server = game.getSingleplayerServer();
                var playerId = player.getUUID();
                stepforward$energyBeforeDash = server.submit(() ->
                    ((StepPlayer) server.getPlayerList().getPlayer(playerId)).stepforward$energy().units()).join();
                if (stepforward$energyBeforeDash < 8000) {
                    throw new IllegalStateException("The legitimate movement route did not generate enough KE: "
                        + stepforward$energyBeforeDash);
                }
            }
            stepforward$dashStart = player.getZ();
            KeyMapping.click(fixtureKey);
            stepforward$stage = 7;
        } else if (stepforward$stage == 7 && player.getZ() < stepforward$dashStart - 0.6) {
            var server = game.getSingleplayerServer();
            var playerId = player.getUUID();
            var serverAccepted = server.submit(() -> {
                var serverPlayer = server.getPlayerList().getPlayer(playerId);
                return !AbilityMovement.tryActivate(serverPlayer, ability);
            }).join();
            if (!serverAccepted) {
                throw new IllegalStateException("The server ignored the dash cooldown");
            }
            if (Boolean.getBoolean("stepforward.energyTest")) {
                var expected = stepforward$energyBeforeDash - 6000;
                server.submit(() -> {
                    var serverPlayer = server.getPlayerList().getPlayer(playerId);
                    var kinetic = ((StepPlayer) serverPlayer).stepforward$energy();
                    CompoundTag saved = serverPlayer.saveWithoutId(new CompoundTag());
                    if (kinetic.units() != expected || saved.getCompound("stepforward").getInt("energy_milli") != expected) {
                        throw new IllegalStateException("Dash payment or energy save failed. Expected " + expected
                            + " energy units, got " + kinetic.units());
                    }
                }).join();
                System.out.println("STEP_FORWARD_TEST PASS energy_generation_and_ability_cost_and_nbt "
                    + stepforward$energyBeforeDash + " -> " + expected);
            }
            System.out.println("STEP_FORWARD_TEST PASS dash_network_input_and_cooldown horizontal="
                + (stepforward$dashStart - player.getZ()));
            game.stop();
        }
    }

    @Unique
    private static void stepforward$capture(Minecraft game, String name) {
        if (Boolean.getBoolean("stepforward.captureProof")) {
            Screenshot.grab(game.gameDirectory, name, game.getMainRenderTarget(), message ->
                System.out.println("STEP_FORWARD_TEST screenshot " + message.getString()));
        }
    }

    @Unique
    private static void stepforward$checkCore(ServerPlayer player) {
        var energy = ((StepPlayer) player).stepforward$energy();
        int initial = energy.units();
        var core = new ItemStack(BuiltInRegistries.ITEM.get(StepEquipment.CORE));
        player.setItemInHand(InteractionHand.MAIN_HAND, core);
        player.setShiftKeyDown(true);
        if (!player.gameMode.useItem(player, player.level(), core, InteractionHand.MAIN_HAND).consumesAction()
            || energy.units() != initial - 10_000) {
            throw new IllegalStateException("The core did not charge with the expected amount");
        }
        player.getCooldowns().removeCooldown(core.getItem());
        player.setShiftKeyDown(false);
        if (!player.gameMode.useItem(player, player.level(), core, InteractionHand.MAIN_HAND).consumesAction()
            || energy.units() != initial) {
            throw new IllegalStateException("The charge and discharge cycle did not conserve energy");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }
}
