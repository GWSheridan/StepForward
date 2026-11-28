package io.github.gwsheridan.stepforward.config;

import io.github.gwsheridan.stepforward.movement.AttributeMode;
import io.github.gwsheridan.stepforward.movement.EnergyProfile;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;
import java.util.Arrays;
import java.util.Optional;

public enum WorldPreset {
    CLASSIC("classic", new StepPolicy(MovementMode.CLASSIC, 1.0F, 1.0F, true, false, true, true,
        true, false, AttributeMode.ADAPTIVE), false, false),
    VANILLA_PLUS("vanilla-plus", StepPolicy.DEFAULT, false, true),
    TECHNOLOGY("technology", StepPolicy.DEFAULT, true, true);

    private final String id;
    private final StepPolicy stepping;
    private final boolean energyEnabled;
    private final boolean technologyEnabled;

    WorldPreset(String id, StepPolicy stepping, boolean energyEnabled, boolean technologyEnabled) {
        this.id = id;
        this.stepping = stepping;
        this.energyEnabled = energyEnabled;
        this.technologyEnabled = technologyEnabled;
    }

    public String id() {
        return id;
    }

    public StepPolicy stepping() {
        return stepping;
    }

    public EnergyProfile energy() {
        return EnergyProfile.DEFAULT.withEnabled(energyEnabled);
    }

    public boolean technologyEnabled() {
        return technologyEnabled;
    }

    public static Optional<WorldPreset> byId(String id) {
        return Arrays.stream(values()).filter(preset -> preset.id.equalsIgnoreCase(id)).findFirst();
    }
}
