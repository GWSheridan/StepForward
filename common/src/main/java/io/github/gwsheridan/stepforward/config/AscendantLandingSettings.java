package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.movement.EnergyProfile;

public record AscendantLandingSettings(boolean enabled, int energyCost, int minimumDamage, int reductionPercent) {
    public static final AscendantLandingSettings DEFAULT = new AscendantLandingSettings(true, 5, 4, 50);
    public static final AscendantLandingSettings DISABLED = new AscendantLandingSettings(false,
        DEFAULT.energyCost(), DEFAULT.minimumDamage(), DEFAULT.reductionPercent());

    public AscendantLandingSettings {
        if (energyCost < 0 || energyCost > 10_000) {
            throw new IllegalArgumentException("energy-cost must be between 0 and 10000 KE");
        }
        if (minimumDamage < 1) {
            throw new IllegalArgumentException("minimum-damage must be positive");
        }
        if (reductionPercent < 1 || reductionPercent > 99) {
            throw new IllegalArgumentException("reduction-percent must be between 1 and 99");
        }
    }

    public int costUnits() {
        return energyCost * EnergyProfile.UNITS_PER_KE;
    }

    public float remainingDamage(float damage) {
        return damage * (100 - reductionPercent) / 100.0F;
    }
}
