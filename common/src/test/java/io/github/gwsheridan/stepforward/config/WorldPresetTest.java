package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.config.TechnologySettings.Feature;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import io.github.gwsheridan.stepforward.movement.KineticAbility;
import io.github.gwsheridan.stepforward.movement.MomentumProfile;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldPresetTest {
    @TempDir
    Path world;

    @Test
    void freshFilesInheritEachPresetAcrossSwitches() throws IOException {
        Path selector = world.resolve(StepConfig.PRESET_FILE);
        assertEquals(WorldPreset.VANILLA_PLUS, StepConfig.preset(selector));
        var vanilla = StepConfig.world(world, WorldPreset.VANILLA_PLUS);
        assertEquals(StepPolicy.DEFAULT, vanilla.stepping());
        assertEquals(MomentumProfile.DEFAULT, vanilla.momentum());
        assertEquals(EnergyProfile.DEFAULT, vanilla.energy());
        assertEquals(TechnologySettings.DEFAULT, vanilla.technology());
        assertEquals(0, vanilla.abilities().mask(false));

        StepConfig.savePreset(selector, WorldPreset.CLASSIC);
        var classic = StepConfig.world(world, StepConfig.preset(selector));
        assertEquals(MovementMode.CLASSIC, classic.stepping().mode());
        assertEquals(1.0F, classic.stepping().targetHeight());
        assertFalse(classic.stepping().allowPlayerModes());
        assertFalse(classic.energy().enabled());
        assertEquals(TechnologySettings.DISABLED, classic.technology());

        StepConfig.savePreset(selector, WorldPreset.TECHNOLOGY);
        var technology = StepConfig.world(world, StepConfig.preset(selector));
        assertEquals(StepPolicy.DEFAULT, technology.stepping());
        assertTrue(technology.energy().enabled());
        assertTrue(technology.energy().allowUnequipped());
        assertEquals(TechnologySettings.DEFAULT, technology.technology());
        assertTrue(Files.readString(world.resolve("stepforward-energy.properties")).contains("# enabled=false"));
    }

    @Test
    void preservesAllExplicitOverridesIncludingLegacyDefaultValues() throws IOException {
        Path stepping = world.resolve("stepforward.properties");
        Path momentum = world.resolve("stepforward-momentum.properties");
        Path abilities = world.resolve("stepforward-abilities.properties");
        Path energy = world.resolve("stepforward-energy.properties");
        Path technology = world.resolve("stepforward-technology.properties");
        Files.writeString(stepping, "# Pack policy\nmode=adaptive\nheight=1.4\nmax-height=1.6\nallow-player-modes=true\n");
        Files.writeString(momentum, "momentum.enabled=true\n");
        Files.writeString(abilities, "enabled=true\nkinetic_dash.enabled=false\n");
        Files.writeString(energy, "# An explicitly disabled value stays disabled.\nenabled=false\ncapacity=74\n");
        Files.writeString(technology, "technology.enabled=true\ncharger.enabled=false\n");
        var files = List.of(stepping, momentum, abilities, energy, technology);
        var contents = List.of(Files.readString(stepping), Files.readString(momentum), Files.readString(abilities),
            Files.readString(energy), Files.readString(technology));
        for (WorldPreset preset : WorldPreset.values()) {
            StepConfig.savePreset(world.resolve(StepConfig.PRESET_FILE), preset);
            var settings = StepConfig.world(world, preset);
            assertEquals(MovementMode.ADAPTIVE, settings.stepping().mode());
            assertEquals(1.4F, settings.stepping().height());
            assertTrue(settings.stepping().allowPlayerModes());
            assertTrue(settings.momentum().enabled());
            assertTrue(settings.abilities().allows(KineticAbility.LONG_JUMP, false));
            assertFalse(settings.abilities().allows(KineticAbility.KINETIC_DASH, false));
            assertFalse(settings.energy().enabled());
            assertEquals(74, settings.energy().capacity());
            assertFalse(settings.technology().enabled(Feature.CHARGER));
            assertTrue(settings.technology().enabled(Feature.WORKBENCH));
        }
        for (int i = 0; i < files.size(); i++) {
            assertEquals(contents.get(i), Files.readString(files.get(i)));
        }
    }

    @Test
    void invalidSelectorIsRejectedWithoutReplacingIt() throws IOException {
        Path selector = world.resolve(StepConfig.PRESET_FILE);
        String invalid = "preset=unknown\n";
        Files.writeString(selector, invalid);
        assertThrows(IllegalArgumentException.class, () -> StepConfig.preset(selector));
        assertEquals(invalid, Files.readString(selector));
    }
}
