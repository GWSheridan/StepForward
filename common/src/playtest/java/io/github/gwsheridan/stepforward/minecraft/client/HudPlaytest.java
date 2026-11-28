package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.gwsheridan.stepforward.config.HudPreferences;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepPlayer;
import io.github.gwsheridan.stepforward.minecraft.equipment.StepEquipment;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import org.lwjgl.glfw.GLFW;

public final class HudPlaytest {
    private static final int CHARGED = 32500;
    private static final int SPENT = 26500;
    private static final KineticAbility DASH = KineticAbility.KINETIC_DASH;
    private static final HudPreferences LARGE_RIGHT =
        new HudPreferences(true, HudPreferences.Anchor.BOTTOM_RIGHT, HudPreferences.Scale.LARGE, true);
    private static final HudPreferences SMALL_LEFT =
        new HudPreferences(true, HudPreferences.Anchor.TOP_LEFT, HudPreferences.Scale.SMALL, false);

    private final Path config;
    private final HudPreferences original;
    private final boolean integrated;
    private final boolean originalHideGui;
    private final InputConstants.Key settingsKey;
    private final InputConstants.Key dashKey = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_F8);
    private Stage stage = Stage.OPEN;
    private int ticks;
    private int largeGauge;
    private int peakCooldown;
    private double dashStart;

    public HudPlaytest(Minecraft game) {
        integrated = game.hasSingleplayerServer();
        originalHideGui = game.options.hideGui;
        game.options.hideGui = false;
        config = game.gameDirectory.toPath().resolve("config/stepforward-hud.properties");
        original = saved();
        save(game, HudPreferences.DEFAULT);
        settingsKey = InputConstants.getKey(binding(game, "key.stepforward.kinetic_hud").saveString());
        binding(game, "key.stepforward.kinetic_dash").setKey(dashKey);
        KeyMapping.resetMapping();
    }

    public void tick(Minecraft game, LocalPlayer player) {
        if (++ticks > 300) {
            throw new IllegalStateException("HUD fixture stalled at " + stage + " with " + StepAssist.clientHud());
        }
        var state = StepAssist.clientHud();
        switch (stage) {
            case OPEN -> {
                require(state != null && state.energyUnits() == 0 && state.capacityUnits() == 80000
                    && state.cooldownTicks().get(DASH.ordinal()) == 0 && StepAssist.clientAllowsAbility(DASH.mask())
                    && StepAssist.clientMode() == MovementMode.ADAPTIVE, "Fresh HUD readings");
                KeyMapping.click(settingsKey);
                advance(Stage.CONFIGURE);
            }
            case CONFIGURE -> {
                if (game.screen instanceof HudSettingsScreen) {
                    click(game, 0, 1);
                    click(game, 1, 3);
                    click(game, 2, 1);
                    click(game, 3, 1);
                    advance(Stage.SAVE);
                }
            }
            case SAVE -> {
                if (ticks == 2 && Boolean.getBoolean("stepforward.captureProof")) {
                    game.getToasts().clear();
                }
                if (ticks == 4) {
                    capture(game, "12-kinetic-hud-settings.png");
                    click(game, 5, 1);
                    require(game.screen == null && saved().equals(LARGE_RIGHT), "Four settings saved from the screen");
                    if (integrated) {
                        var server = game.getSingleplayerServer();
                        var id = player.getUUID();
                        server.submit(() -> {
                            var joining = server.getPlayerList().getPlayer(id);
                            joining.connection.teleport(0.5, joining.level().getMinBuildHeight() + 4,
                                -4.5, 180, 0);
                            ((StepPlayer) joining).stepforward$energy().restore(CHARGED);
                        }).join();
                    } else {
                        System.out.println("HUD_TEST dedicated ready");
                    }
                    advance(Stage.CHARGE);
                }
            }
            case CHARGE -> {
                if (state.energyUnits() == CHARGED && player.onGround() && player.getZ() < -4) {
                    player.connection.sendCommand("stepforward mode precision");
                    advance(Stage.MODE);
                } else if (!integrated && ticks % 8 == 0 && player.getOffhandItem().is(BuiltInRegistries.ITEM.get(StepEquipment.CORE))) {
                    game.gameMode.useItem(player, InteractionHand.OFF_HAND);
                }
            }
            case MODE -> {
                if (StepAssist.clientMode() == MovementMode.PRECISION && ticks >= 5) {
                    largeGauge = gaugeRun(game, true);
                    require(largeGauge > 18, "Textured HUD and charged gauge rendered in the bottom right");
                    game.gui.getChat().clearMessages(false);
                    dashStart = player.getZ();
                    KeyMapping.click(dashKey);
                    advance(Stage.DASH);
                }
            }
            case DASH -> {
                int cooldown = state.cooldownTicks().get(DASH.ordinal());
                peakCooldown = Math.max(peakCooldown, cooldown);
                if (ticks == 7 && Boolean.getBoolean("stepforward.captureProof")) {
                    player.setYRot(0);
                }
                if (state.energyUnits() == SPENT && cooldown >= 50 && player.getZ() < dashStart - 0.5 && ticks >= 8) {
                    int spentGauge = gaugeRun(game, true);
                    require(spentGauge > 0 && spentGauge < largeGauge, "Reduced-motion gauge updated after paying for dash");
                    capture(game, "11-kinetic-hud.png");
                    KeyMapping.click(dashKey);
                    advance(Stage.COOLDOWN);
                }
            }
            case COOLDOWN -> {
                require(state.energyUnits() == SPENT, "A second dash during cooldown did not spend KE");
                int cooldown = state.cooldownTicks().get(DASH.ordinal());
                if (cooldown == 0) {
                    require(peakCooldown >= 75 && ticks > 30, "Cooldown decreased from a server-confirmed dash to ready");
                    KeyMapping.click(settingsKey);
                    advance(Stage.REPOSITION);
                }
            }
            case REPOSITION -> {
                if (game.screen instanceof HudSettingsScreen) {
                    click(game, 1, 1);
                    click(game, 2, 2);
                    click(game, 3, 1);
                    click(game, 5, 1);
                    require(saved().equals(SMALL_LEFT), "Saved the smaller HUD in the top left");
                    advance(Stage.SMALL);
                }
            }
            case SMALL -> {
                if (ticks == 12) {
                    int smallGauge = gaugeRun(game, false);
                    require(smallGauge >= 12 && smallGauge < largeGauge * 0.7
                        && gaugeRun(game, true) < 6, "Changed position and scale in the rendered HUD");
                    capture(game, "13-kinetic-hud-compact.png");
                    game.options.hideGui = true;
                    advance(Stage.HIDE_GUI);
                }
            }
            case HIDE_GUI -> {
                if (ticks == 5) {
                    require(gaugeRun(game, false) < 6, "Hud obeys Minecraft Hide GUI");
                    game.options.hideGui = false;
                    KeyMapping.click(settingsKey);
                    advance(Stage.HIDE_OPTION);
                }
            }
            case HIDE_OPTION -> {
                if (game.screen instanceof HudSettingsScreen) {
                    click(game, 0, 1);
                    click(game, 5, 1);
                    require(saved().equals(new HudPreferences(false, SMALL_LEFT.anchor(), SMALL_LEFT.scale(), false)),
                        "Visibility saved independently of other settings");
                    advance(Stage.HIDDEN);
                }
            }
            case HIDDEN -> {
                if (ticks == 5) {
                    require(gaugeRun(game, false) < 6, "Hide option removed the HUD from gameplay");
                    save(game, original);
                    game.options.hideGui = originalHideGui;
                    System.out.println("STEP_FORWARD_TEST PASS kinetic_hud_" + (integrated ? "integrated" : "dedicated")
                        + " capacity=80 energy=0/32.5/26.5 mode=adaptive/precision cooldown=" + peakCooldown
                        + "/0 settings=position/scale/reduced-motion/hide f1=hidden");
                    game.stop();
                    advance(Stage.DONE);
                }
            }
            case DONE -> {}
        }
    }

    private static int gaugeRun(Minecraft game, boolean right) {
        // Sample the accent-coloured horizontal gauge in the selected corner of the rendered frame.
        try (var frame = Screenshot.takeScreenshot(game.getMainRenderTarget())) {
            int best = 0;
            int xHalf = frame.getWidth() / 2;
            int yHalf = frame.getHeight() / 2;
            int xStart = right ? xHalf : 0;
            int xEnd = right ? frame.getWidth() : xHalf;
            int yStart = right ? yHalf : 0;
            int yEnd = right ? frame.getHeight() : yHalf;
            for (int y = yStart; y < yEnd; y++) {
                int run = 0;
                for (int x = xStart; x < xEnd; x++) {
                    run = (frame.getPixelRGBA(x, y) & 0xFFFFFF) == 0xECDD62 ? run + 1 : 0;
                    best = Math.max(best, run);
                }
            }
            return best;
        }
    }

    private static KeyMapping binding(Minecraft game, String name) {
        return Arrays.stream(game.options.keyMappings).filter(key -> name.equals(key.getName())).findFirst().orElseThrow();
    }

    private static void click(Minecraft game, int index, int count) {
        var widget = (AbstractWidget) game.screen.children().get(index);
        for (int i = 0; i < count; i++) {
            require(game.screen.mouseClicked(widget.getX() + 2, widget.getY() + 2, 0), "Click HUD widget " + index);
        }
    }

    private static void capture(Minecraft game, String name) {
        if (Boolean.getBoolean("stepforward.captureProof")) {
            Screenshot.grab(game.gameDirectory, name, game.getMainRenderTarget(),
                message -> System.out.println("STEP_FORWARD_TEST screenshot " + message.getString()));
        }
    }

    private HudPreferences saved() {
        try {
            return StepConfig.hud(config);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void save(Minecraft game, HudPreferences settings) {
        try {
            KineticHud.save(game, settings);
        } catch (IOException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private void advance(Stage next) {
        stage = next;
        ticks = 0;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private enum Stage {
        OPEN, CONFIGURE, SAVE, CHARGE, MODE, DASH, COOLDOWN, REPOSITION, SMALL, HIDE_GUI, HIDE_OPTION, HIDDEN, DONE
    }
}
