package io.github.gwsheridan.stepforward.movement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StepPolicyTest {
    @ParameterizedTest
    @CsvSource({"0.0,1.25", "0.6,1.25", "1.0,1.25", "1.5,1.5", "2.0,2.0"})
    void preservesTheStepFloorAndStrongerExternalHeight(float external, float expected) {
        assertEquals(expected, StepPolicy.DEFAULT.effectiveHeight(external));
    }

    @Test
    void serverLimitCapsOnlyTheStepForwardContribution() {
        StepPolicy policy = StepPolicy.DEFAULT.forPreference(MovementMode.ENHANCED);
        assertEquals(1.25F, policy.targetHeight());
        assertEquals(2.5F, policy.effectiveHeight(2.5F));
    }

    @Test
    void serverCanLockPlayerModeOrDisableStepAssist() {
        StepPolicy locked = new StepPolicy(MovementMode.ADAPTIVE, 1.25F, 1.25F,
            true, false, true, true, true, false, AttributeMode.ADAPTIVE);
        assertEquals(locked, locked.forPreference(MovementMode.VANILLA));
        assertFalse(StepPolicy.DISABLED.forPreference(MovementMode.ADAPTIVE).enabled());
        assertEquals(2.0F, StepPolicy.DISABLED.effectiveHeight(2.0F));
    }

    @Test
    void precisionRequiresLandingSupport() {
        assertTrue(StepPolicy.DEFAULT.forPreference(MovementMode.PRECISION).requiresSupport());
        assertFalse(StepPolicy.DEFAULT.forPreference(MovementMode.CLASSIC).requiresSupport());
    }

    @Test
    void outOfRangeOrNonFiniteHeightsAreRejected() {
        for (float invalid : new float[] {0.0F, 3.5F, Float.NaN, Float.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> new StepPolicy(MovementMode.ADAPTIVE,
                invalid, 1.25F, true, false, true, true, true, true, AttributeMode.ADAPTIVE));
            assertThrows(IllegalArgumentException.class, () -> new StepPolicy(MovementMode.ADAPTIVE,
                1.25F, invalid, true, false, true, true, true, true, AttributeMode.ADAPTIVE));
        }
    }

    @Test
    void additiveAndCappedModesCombineWithoutTakingAwayExternalHeight() {
        StepPolicy additive = new StepPolicy(MovementMode.ADAPTIVE, 1.25F, 1.5F,
            true, false, true, true, true, true, AttributeMode.ADDITIVE);
        StepPolicy capped = new StepPolicy(MovementMode.ADAPTIVE, 1.25F, 1.5F,
            true, false, true, true, true, true, AttributeMode.CAPPED);
        assertEquals(1.65F, additive.effectiveHeight(1.0F));
        assertEquals(1.5F, capped.effectiveHeight(1.0F));
        assertEquals(2.0F, capped.effectiveHeight(2.0F));
    }
}
