package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import io.github.gwsheridan.stepforward.config.HudPreferences;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.minecraft.StepAssist;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public final class KineticHud {
    private static final KeyMapping SETTINGS_KEY = new KeyMapping("key.stepforward.kinetic_hud",
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, "key.categories.stepforward");
    private static final ResourceLocation PANEL = ResourceLocation.fromNamespaceAndPath("stepforward",
        "textures/gui/kinetic_hud.png");
    private static final KineticAbility[] ABILITIES = KineticAbility.values();
    private static final int PADDING = 9;
    private static final int MARGIN = 8;
    private static final int ROW_HEIGHT = 12;
    private static final int LABEL = 0xFFBACCDD;
    private static final int VALUE = 0xFFE5F6FF;
    private static final int ACCENT = 0xFF62DDEC;
    private static HudPreferences preferences;
    private static StepNetwork.HudState snapshot;
    private static int age;
    private static float shownFill;
    private static float previousFill;
    private static List<Reading> readings = List.of();

    private KineticHud() {}

    public static void registerKey(Consumer<KeyMapping> register) {
        register.accept(SETTINGS_KEY);
    }

    public static void tick(Minecraft game) {
        HudPreferences settings = preferences(game);
        if (game.player != null && game.screen == null && SETTINGS_KEY.consumeClick()) {
            game.setScreen(new HudSettingsScreen(settings));
        }
        var received = StepAssist.clientHud();
        if (received == null) {
            snapshot = null;
            readings = List.of();
            return;
        }
        float target = received.capacityUnits() > 0 ? (float) received.energyUnits() / received.capacityUnits() : 0;
        if (snapshot == null || settings.reducedMotion()) {
            shownFill = previousFill = target;
        } else {
            previousFill = shownFill;
            shownFill = Mth.lerp(0.3F, shownFill, target);
        }
        if (received != snapshot) {
            age = 0;
            snapshot = received;
        } else if (!game.isPaused() && age < 12000) {
            age++;
        }
        if (settings.visible()) {
            updateReadings();
        }
    }

    public static void render(Minecraft game, GuiGraphics graphics, float partialTick) {
        if (snapshot == null || !preferences(game).visible() || readings.isEmpty() || game.player == null
            || game.screen != null || game.options.hideGui || game.getDebugOverlay().showDebugScreen()) {
            return;
        }
        int panelWidth = 146;
        for (Reading reading : readings) {
            panelWidth = Math.max(panelWidth, game.font.width(reading.label()) + game.font.width(reading.value()) + 29);
        }
        int panelHeight = 24 + readings.size() * ROW_HEIGHT;
        var anchor = preferences.anchor();
        boolean right = anchor == HudPreferences.Anchor.TOP_RIGHT || anchor == HudPreferences.Anchor.BOTTOM_RIGHT;
        boolean bottom = anchor == HudPreferences.Anchor.BOTTOM_LEFT || anchor == HudPreferences.Anchor.BOTTOM_RIGHT;
        int top = right && !game.player.getActiveEffects().isEmpty() ? 54 : MARGIN;
        int bottomInset = 53;
        float scale = Math.min(preferences.scale().percent() / 100F,
            Math.min((graphics.guiWidth() - 2F * MARGIN) / panelWidth,
                (graphics.guiHeight() - top - bottomInset) / (float) panelHeight));
        if (scale <= 0) {
            return;
        }
        int x = right ? graphics.guiWidth() - MARGIN - Mth.ceil(panelWidth * scale) : MARGIN;
        int y = bottom ? graphics.guiHeight() - bottomInset - Mth.ceil(panelHeight * scale) : top;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.blit(PANEL, 0, 0, panelWidth, panelHeight, 0, 0, 512, 256, 512, 256);
        int rowY = 9;
        for (int i = 0; i < readings.size(); i++) {
            Reading reading = readings.get(i);
            graphics.drawString(game.font, reading.label(), PADDING, rowY, LABEL, false);
            graphics.drawString(game.font, reading.value(), panelWidth - PADDING - game.font.width(reading.value()),
                rowY, i == 0 ? ACCENT : VALUE, false);
            rowY += ROW_HEIGHT;
            if (i == 0) {
                int track = panelWidth - 2 * PADDING;
                float fill = Mth.lerp(partialTick, previousFill, shownFill);
                int filled = Math.round(track * fill);
                graphics.fill(PADDING, rowY, PADDING + track, rowY + 3, 0xFF243344);
                if (filled > 0) {
                    graphics.fill(PADDING, rowY, PADDING + filled, rowY + 3, ACCENT);
                }
                rowY += 6;
            }
        }
        graphics.pose().popPose();
    }

    static void save(Minecraft game, HudPreferences settings) throws IOException {
        StepConfig.saveHud(settingsPath(game), settings);
        preferences = settings;
    }

    private static HudPreferences preferences(Minecraft game) {
        if (preferences == null) {
            try {
                preferences = StepConfig.hud(settingsPath(game));
            } catch (IOException | IllegalArgumentException exception) {
                LogUtils.getLogger().warn("Could not load the Kinetic HUD settings", exception);
                preferences = HudPreferences.DEFAULT;
            }
        }
        return preferences;
    }

    private static Path settingsPath(Minecraft game) {
        return game.gameDirectory.toPath().resolve("config").resolve("stepforward-hud.properties");
    }

    private static void updateReadings() {
        List<Reading> rows = new ArrayList<>();
        var balance = snapshot.capacityUnits() > 0
            ? Component.translatable("hud.stepforward.balance", energy(snapshot.energyUnits()), energy(snapshot.capacityUnits()))
            : Component.translatable("hud.stepforward.off");
        rows.add(new Reading(Component.translatable("hud.stepforward.energy"), balance));
        rows.add(new Reading(Component.translatable("hud.stepforward.mode"),
            Component.translatable("hud.stepforward.mode." + StepAssist.clientMode().id())));
        int header = rows.size();
        boolean enabled = false;
        for (KineticAbility ability : ABILITIES) {
            if (StepAssist.clientAllowsAbility(ability.mask())) {
                enabled = true;
                int ticks = snapshot.cooldownTicks().get(ability.ordinal()) - age;
                if (ticks > 0) {
                    String seconds = BigDecimal.valueOf((ticks + 1) / 2, 1).toPlainString();
                    rows.add(new Reading(Component.translatable("key.stepforward." + ability.id()),
                        Component.translatable("hud.stepforward.seconds", seconds)));
                }
            }
        }
        Component status = rows.size() > header ? Component.empty()
            : Component.translatable(enabled ? "hud.stepforward.ready" : "hud.stepforward.off");
        rows.add(header, new Reading(Component.translatable("hud.stepforward.cooldowns"), status));
        readings = rows;
    }

    private static String energy(int units) {
        return BigDecimal.valueOf(units, 3).stripTrailingZeros().toPlainString();
    }

    private record Reading(Component label, Component value) {}
}
