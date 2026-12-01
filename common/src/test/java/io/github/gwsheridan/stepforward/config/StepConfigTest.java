package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.effects.KineticCue;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StepConfigTest {
    @TempDir
    Path directory;

    @Test
    void missingFilesGetDefaultsAndCanBeReadAgain() throws IOException {
        Path server = directory.resolve("serverconfig").resolve("stepforward.properties");
        Path client = directory.resolve("config").resolve("stepforward-client.properties");
        assertEquals(StepPolicy.DEFAULT, StepConfig.server(server));
        assertEquals(StepConfig.Visual.DEFAULT, StepConfig.client(client));
        assertTrue(Files.isRegularFile(server));
        assertTrue(Files.isRegularFile(client));
        assertEquals(StepPolicy.DEFAULT, StepConfig.server(server));
    }

    @Test
    void preferencesApplyWithoutRewritingExistingFiles() throws IOException {
        Path server = directory.resolve("stepforward.properties");
        String settings = "mode=enhanced\nheight=2.5\nmax-height=2.0\nallow-player-modes=false\n";
        Files.writeString(server, settings);
        StepPolicy policy = StepConfig.server(server);
        assertEquals(MovementMode.ENHANCED, policy.mode());
        assertEquals(2.0F, policy.targetHeight());
        assertFalse(policy.allowPlayerModes());
        assertEquals(settings, Files.readString(server));
    }

    @Test
    void reducedMotionDisablesCameraSmoothing() throws IOException {
        Path client = directory.resolve("stepforward-client.properties");
        Files.writeString(client, "smooth-camera=true\nreduced-motion=true\n");
        assertFalse(StepConfig.client(client).cameraEnabled());
    }

    @Test
    void hudSettingsDefaultToHiddenAndRoundTripEveryPositionAndScale() throws IOException {
        Path path = directory.resolve("config").resolve("stepforward-hud.properties");
        assertEquals(HudPreferences.DEFAULT, StepConfig.hud(path));
        assertFalse(StepConfig.hud(path).visible());
        for (var anchor : HudPreferences.Anchor.values()) {
            for (var scale : HudPreferences.Scale.values()) {
                var expected = new HudPreferences(true, anchor, scale, true);
                StepConfig.saveHud(path, expected);
                assertEquals(expected, StepConfig.hud(path));
            }
        }
        StepConfig.saveHud(path, HudPreferences.DEFAULT);
        assertEquals(HudPreferences.DEFAULT, StepConfig.hud(path));
    }

    @Test
    void invalidPolicyIsRejected() throws IOException {
        Path server = directory.resolve("stepforward.properties");
        Files.writeString(server, "sprinting=maybe\n");
        assertThrows(IllegalArgumentException.class, () -> StepConfig.server(server));
    }

    @Test
    void effectPreferencesKeepIndividualVolumesWhenMuted() throws IOException {
        Path path = directory.resolve("config/stepforward-effects.properties");
        var defaults = StepConfig.effects(path);
        assertFalse(defaults.reducedEffects());
        assertEquals(0.55F, defaults.sound(KineticCue.DASH).gain());
        var selected = new EffectPreferences(true, Map.of(
            KineticCue.DASH, new EffectPreferences.Sound(28, false),
            KineticCue.CHARGER, new EffectPreferences.Sound(0, false),
            KineticCue.WORKBENCH, new EffectPreferences.Sound(72, true)));
        StepConfig.saveEffects(path, selected);
        var saved = StepConfig.effects(path);
        assertEquals(selected, saved);
        assertTrue(saved.reducedEffects());
        assertEquals(0.28F, saved.sound(KineticCue.DASH).gain());
        assertEquals(0F, saved.sound(KineticCue.CHARGER).gain());
        assertEquals(0F, saved.sound(KineticCue.WORKBENCH).gain());
        assertEquals(72, saved.sound(KineticCue.WORKBENCH).volume());
    }

    @Test
    void technologyRetainsLegacyWorkbenchSettingsAndSupportsIndependentToggles() throws IOException {
        Path path = directory.resolve("stepforward-technology.properties");
        assertEquals(TechnologySettings.DEFAULT, StepConfig.technology(path));
        String legacy = "workbench.enabled=false\n";
        Files.writeString(path, legacy);
        var workbenchDisabled = StepConfig.technology(path);
        assertEquals(legacy, Files.readString(path));
        for (var feature : TechnologySettings.Feature.values()) {
            assertEquals(feature != TechnologySettings.Feature.WORKBENCH, workbenchDisabled.enabled(feature));
        }
        for (var feature : TechnologySettings.Feature.values()) {
            Files.writeString(path, feature.property() + "=false\n");
            var settings = StepConfig.technology(path);
            assertFalse(settings.enabled(feature));
            assertEquals(TechnologySettings.Feature.values().length - 1, Integer.bitCount(settings.enabledMask()));
        }
    }

    @Test
    void masterTechnologySwitchOverridesIndividualFlagsWithStrictValidation() throws IOException {
        Path path = directory.resolve("stepforward-technology.properties");
        Files.writeString(path, "technology.enabled=false\nworkbench.enabled=true\nequipment.enabled=true\n");
        assertEquals(TechnologySettings.DISABLED, StepConfig.technology(path));
        Files.writeString(path, "technology.enabled=false\ncharger.enabled=maybe\n");
        assertThrows(IllegalArgumentException.class, () -> StepConfig.technology(path));
    }

    @Test
    void ascendantLandingMigratesToDefaultsAndReadsPartialOverrides() throws IOException {
        Path path = directory.resolve(StepConfig.ASCENDANT_LANDING_FILE);
        assertEquals(AscendantLandingSettings.DEFAULT, StepConfig.ascendantLanding(path));
        assertTrue(Files.readString(path).contains("# energy-cost=5"));

        String overrides = "energy-cost=7\nreduction-percent=75\n";
        Files.writeString(path, overrides);
        var settings = StepConfig.ascendantLanding(path);
        assertEquals(new AscendantLandingSettings(true, 7, 4, 75), settings);
        assertEquals(7_000, settings.costUnits());
        assertEquals(3.0F, settings.remainingDamage(12.0F));
        assertEquals(overrides, Files.readString(path));
    }

    @Test
    void ascendantLandingValidatesBoundariesAndAllowsAFreeAssist() throws IOException {
        Path path = directory.resolve(StepConfig.ASCENDANT_LANDING_FILE);
        Files.writeString(path, "enabled=true\nenergy-cost=0\nminimum-damage=1\nreduction-percent=99\n");
        assertEquals(new AscendantLandingSettings(true, 0, 1, 99), StepConfig.ascendantLanding(path));
        for (String invalid : new String[] {
            "enabled=maybe", "energy-cost=-1", "energy-cost=10001", "minimum-damage=0",
            "reduction-percent=0", "reduction-percent=100"
        }) {
            Files.writeString(path, invalid + "\n");
            assertThrows(IllegalArgumentException.class, () -> StepConfig.ascendantLanding(path), invalid);
        }
    }
}
