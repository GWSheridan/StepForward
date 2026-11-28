package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import io.github.gwsheridan.stepforward.movement.MomentumProfile;
import io.github.gwsheridan.stepforward.movement.StepPolicy;

public record WorldMovementSettings(StepPolicy stepping, MomentumProfile momentum,
                                    AbilitySettings abilities, EnergyProfile energy, TechnologySettings technology) {
    public static final WorldMovementSettings DEFAULT = new WorldMovementSettings(
        StepPolicy.DEFAULT, MomentumProfile.DEFAULT, AbilitySettings.DISABLED, EnergyProfile.DEFAULT, TechnologySettings.DEFAULT);
    public static final WorldMovementSettings DISABLED = new WorldMovementSettings(
        StepPolicy.DISABLED, MomentumProfile.DEFAULT, AbilitySettings.DISABLED, EnergyProfile.DEFAULT, TechnologySettings.DISABLED);

    public boolean workbenchEnabled() {
        return technology.enabled(TechnologySettings.Feature.WORKBENCH);
    }
}
