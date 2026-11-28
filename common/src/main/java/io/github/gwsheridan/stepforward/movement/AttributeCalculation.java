package io.github.gwsheridan.stepforward.movement;

import java.util.OptionalDouble;

public record AttributeCalculation(double additiveBase, double baseMultipliers, double totalMultiplier) {
    public double value() {
        return (additiveBase + additiveBase * baseMultipliers) * totalMultiplier;
    }

    public OptionalDouble additiveModifierFor(double target) {
        double gain = (1.0 + baseMultipliers) * totalMultiplier;
        if (!Double.isFinite(gain) || gain <= 0.0) {
            return OptionalDouble.empty();
        }
        double amount = (target - value()) / gain;
        return Double.isFinite(amount) && amount >= 0.0 ? OptionalDouble.of(amount) : OptionalDouble.empty();
    }
}
