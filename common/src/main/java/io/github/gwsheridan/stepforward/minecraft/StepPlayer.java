package io.github.gwsheridan.stepforward.minecraft;

import io.github.gwsheridan.stepforward.movement.CameraStep;
import io.github.gwsheridan.stepforward.movement.MovementMode;
import io.github.gwsheridan.stepforward.movement.StepPolicy;

public interface StepPlayer {
    MovementMode stepforward$preferredMode();

    void stepforward$preferredMode(MovementMode mode);

    StepPolicy stepforward$resolvePolicy(StepPolicy configured);

    CameraStep stepforward$camera();

    AbilityMovement.State stepforward$abilities();

    KineticEnergy stepforward$energy();
}
