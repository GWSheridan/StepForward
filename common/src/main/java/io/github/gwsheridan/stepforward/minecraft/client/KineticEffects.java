package io.github.gwsheridan.stepforward.minecraft.client;

import com.mojang.logging.LogUtils;
import io.github.gwsheridan.stepforward.config.EffectPreferences;
import io.github.gwsheridan.stepforward.config.StepConfig;
import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.minecraft.KineticCues;
import io.github.gwsheridan.stepforward.minecraft.StepNetwork;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

public final class KineticEffects {
    private static final int STATION_FLASH_MS = 560;
    private static EffectPreferences preferences;
    private static StationCue stationCue;

    private KineticEffects() {}

    public static void install() {
        KineticCues.installListener(KineticEffects::accept);
    }

    private static void accept(StepNetwork.Cue cue) {
        var game = Minecraft.getInstance();
        if (game.player == null || game.level == null) {
            return;
        }
        EffectPreferences settings = preferences(game);
        float volume = settings.sound(cue.effect()).gain();
        if (volume > 0) {
            game.getSoundManager().play(new SimpleSoundInstance(id(cue.effect().id()), SoundSource.PLAYERS, volume, 1F,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
        if (settings.reducedEffects()) {
            return;
        }
        if (game.screen instanceof AbstractContainerScreen<?> station && station.getMenu().containerId == cue.containerId()
            && (cue.effect() == KineticCue.CHARGER && station instanceof ChargerScreen
                || cue.effect() == KineticCue.WORKBENCH && station instanceof WorkbenchScreen)) {
            stationCue = new StationCue(cue.containerId(), cue.effect(), Util.getMillis());
        } else if (!game.options.hideGui && game.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES) instanceof TextureAtlas atlas) {
            var spriteId = id(cue.effect().id());
            var sprite = atlas.getSprite(spriteId);
            if (sprite.contents().name().equals(spriteId)) {
                game.particleEngine.add(new KineticCueParticle(game.level, cue.origin(), sprite));
            }
        }
    }

    static void renderStation(GuiGraphics graphics, AbstractContainerScreen<?> station, KineticCue cue, int centreX, int centreY) {
        long age = stationAge(station, cue);
        if (age < 0) {
            return;
        }
        float progress = (float) age / STATION_FLASH_MS;
        int y = centreY - 9 - (int) (progress * 6);
        graphics.setColor(1, 1, 1, Math.min(1F, (1F - progress) * 2F));
        graphics.blit(id("textures/particle/" + cue.id() + ".png"), centreX - 9, y, 18, 18, 0, 0, 32, 32, 32, 32);
        graphics.setColor(1, 1, 1, 1);
    }

    static long stationAge(AbstractContainerScreen<?> screen, KineticCue cue) {
        if (stationCue == null || stationCue.containerId() != screen.getMenu().containerId || stationCue.effect() != cue) {
            return -1;
        }
        long age = Util.getMillis() - stationCue.startedAt();
        if (age >= STATION_FLASH_MS) {
            stationCue = null;
            return -1;
        }
        return age;
    }

    static void save(Minecraft game, EffectPreferences settings) throws IOException {
        StepConfig.saveEffects(settingsPath(game), settings);
        preferences = settings;
        stationCue = null;
    }

    static EffectPreferences preferences(Minecraft game) {
        if (preferences == null) {
            try {
                preferences = StepConfig.effects(settingsPath(game));
            } catch (IOException | IllegalArgumentException exception) {
                LogUtils.getLogger().warn("Could not load the Kinetic Effects settings", exception);
                preferences = EffectPreferences.DEFAULT;
            }
        }
        return preferences;
    }

    private static Path settingsPath(Minecraft game) {
        return game.gameDirectory.toPath().resolve("config").resolve("stepforward-effects.properties");
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(StepNetwork.MOD_ID, path);
    }

    private record StationCue(int containerId, KineticCue effect, long startedAt) {}
}
