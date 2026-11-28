package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.movement.KineticAbility;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbilitySettingsTest {
    @TempDir
    Path directory;

    @Test
    void defaultsLeaveAllAbilitiesInactiveAndRetainExplicitCosts() throws Exception {
        var settings = StepConfig.abilities(directory.resolve("abilities.properties"));
        assertEquals(0, settings.mask(false));
        assertEquals(0, settings.mask(true));
        assertEquals(6, settings.rule(KineticAbility.KINETIC_DASH).energyCost());
    }

    @Test
    void multiplayerPolicyAndIndividualTogglesAreIndependent() throws Exception {
        Path file = directory.resolve("abilities.properties");
        Files.writeString(file, "enabled=true\nkinetic_dash.multiplayer=false\nwall_jump.enabled=false\n");
        var settings = StepConfig.abilities(file);
        assertTrue(settings.allows(KineticAbility.KINETIC_DASH, false));
        assertFalse(settings.allows(KineticAbility.KINETIC_DASH, true));
        assertFalse(settings.allows(KineticAbility.WALL_JUMP, false));
        assertTrue(settings.allows(KineticAbility.AQUA_BOOST, true));
    }

    @Test
    void invalidRangeCannotReachTheServerMovementHandler() throws Exception {
        Path file = directory.resolve("abilities.properties");
        Files.writeString(file, "enabled=true\nkinetic_dash.range=NaN\n");
        assertThrows(IllegalArgumentException.class, () -> StepConfig.abilities(file));
    }
}
