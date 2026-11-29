package io.github.gwsheridan.stepforward.movement;

import io.github.gwsheridan.stepforward.config.ExternalEnergySettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ChargerEnergyBufferTest {
    private static final ExternalEnergySettings SETTINGS = new ExternalEnergySettings(true, 1_500, 10);

    @Test
    void onlyCommittedInputsUseTheSharedTickBudget() {
        var buffer = new ChargerEnergyBuffer();
        assertEquals(0, buffer.insert(Long.MAX_VALUE, 5, ExternalEnergySettings.DEFAULT, false));
        assertEquals(0, buffer.insert(-1, 5, SETTINGS, false));
        assertEquals(10, buffer.insert(Long.MAX_VALUE, 5, SETTINGS, true));
        assertEquals(0, buffer.units());
        assertEquals(6, buffer.insert(6, 5, SETTINGS, false));
        assertEquals(4, buffer.insert(Long.MAX_VALUE, 5, SETTINGS, false));
        assertEquals(0, buffer.insert(1, 5, SETTINGS, false));
        assertEquals(10, buffer.insert(Long.MAX_VALUE, 6, SETTINGS, false));
        assertEquals(30_000, buffer.units());
    }

    @Test
    void partialInsertionAndWithdrawalConserveEnergyAtTheCapacityBoundary() {
        var buffer = new ChargerEnergyBuffer();
        var settings = new ExternalEnergySettings(true, 1_500, 100);
        assertEquals(33, buffer.insert(Long.MAX_VALUE, 5, settings, false));
        assertEquals(49_500, buffer.units());
        assertEquals(0, buffer.insert(1, 6, settings, false));
        assertEquals(2_250, buffer.withdraw(2_250));
        assertEquals(47_250, buffer.withdraw(Integer.MAX_VALUE));
        assertEquals(0, buffer.withdraw(1));
    }

    @Test
    void rollbackAndLoadRestoreBothEnergyAndTheInputBudget() {
        var buffer = new ChargerEnergyBuffer();
        assertEquals(9, buffer.insert(9, 5, SETTINGS, false));
        var saved = buffer.snapshot();
        assertEquals(1, buffer.insert(1, 5, SETTINGS, false));
        buffer.restore(saved);
        assertEquals(13_500, buffer.units());
        var loaded = new ChargerEnergyBuffer();
        loaded.load(saved.units(), saved.inputTick(), saved.inputThisTick());
        var changedRate = new ExternalEnergySettings(true, 1_000, 10);
        assertEquals(1, loaded.insert(2, 5, changedRate, false));
        assertEquals(14_500, loaded.units());
        assertEquals(10, loaded.insert(11, 6, changedRate, false));
    }

    @Test
    void malformedBoundsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ExternalEnergySettings(true, 0, 100));
        assertThrows(IllegalArgumentException.class, () -> new ExternalEnergySettings(true, 10, Integer.MAX_VALUE));
    }
}
