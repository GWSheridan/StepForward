package io.github.gwsheridan.stepforward.movement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttributeCalculationTest {
    @Test
    void solvesForAnAdditiveModifierBeforeBothMultiplicationOperations() {
        AttributeCalculation external = new AttributeCalculation(0.65, -0.1, 1.25);
        double contribution = external.additiveModifierFor(1.25).orElseThrow();
        AttributeCalculation combined = new AttributeCalculation(0.65 + contribution, -0.1, 1.25);
        assertEquals(1.25, combined.value(), 1.0E-8);
    }

    @Test
    void accountsForNegativeValuesBeforeAttributeClamping() {
        AttributeCalculation external = new AttributeCalculation(-0.1, 0.0, 1.0);
        assertEquals(1.35, external.additiveModifierFor(1.25).orElseThrow(), 1.0E-8);
    }

    @Test
    void aZeroOrNegativeGainRequiresCollisionFallback() {
        assertTrue(new AttributeCalculation(0.6, 0.0, 0.0).additiveModifierFor(1.25).isEmpty());
        assertTrue(new AttributeCalculation(0.6, -1.5, 1.0).additiveModifierFor(1.25).isEmpty());
        assertTrue(new AttributeCalculation(0.6, Double.NaN, 1.0).additiveModifierFor(1.25).isEmpty());
    }
}
