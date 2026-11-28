package io.github.gwsheridan.stepforward.movement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyAccountingTest {
    private static final EnergyProfile PROFILE = new EnergyProfile(true, true, 10, 2, 1.0F, 4.0F, 0.0F, 0.5F);

    @Test
    void ordinarySpendingPreservesTheEmergencyReserve() {
        EnergyStore store = new EnergyStore();
        assertEquals(10_000, store.credit(Integer.MAX_VALUE, PROFILE));
        assertFalse(store.pay(8_001, false, PROFILE));
        assertEquals(10_000, store.units());
        assertTrue(store.pay(8_000, false, PROFILE));
        assertTrue(store.pay(2_000, true, PROFILE));
        assertEquals(0, store.units());
    }

    @Test
    void legitimateDisplacementEarnsEnergyWithinTheGenerationLimit() {
        MovementEnergyWindow movement = new MovementEnergyWindow();
        for (int tick = 0; tick < 19; tick++) {
            assertEquals(0, movement.sample(0.25, 0, 0, 1.25, PROFILE));
        }
        assertEquals(4_000, movement.sample(0.25, 0, 0, 1.25, PROFILE));
    }

    @Test
    void standingStillOscillationAndTeleportationEarnNothing() {
        MovementEnergyWindow movement = new MovementEnergyWindow();
        for (int tick = 0; tick < 20; tick++) {
            assertEquals(0, movement.sample(0, 0, 0, 1, PROFILE));
        }
        for (int tick = 0; tick < 20; tick++) {
            assertEquals(0, movement.sample(tick % 2 == 0 ? 0.5 : -0.5, 0, 0, 1, PROFILE));
        }
        assertEquals(0, movement.sample(400, 0, 0, 1, PROFILE));
    }
}
