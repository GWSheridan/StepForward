package io.github.gwsheridan.stepforward.movement;

public record MomentumProfile(
    boolean enabled,
    float acceleration,
    float braking,
    float turning,
    float sprintGrip,
    float airControl,
    float swimControl,
    float climbControl,
    float landingRetention
) {
    public static final MomentumProfile DEFAULT = new MomentumProfile(
        false, 0.36F, 0.48F, 0.32F, 0.84F, 0.55F, 0.8F, 0.9F, 0.82F);

    public MomentumProfile {
        validate(acceleration, "acceleration");
        validate(braking, "braking");
        validate(turning, "turning");
        validate(sprintGrip, "sprint grip");
        validate(airControl, "air control");
        validate(swimControl, "swim control");
        validate(climbControl, "climb control");
        validate(landingRetention, "landing retention");
    }

    private static void validate(float value, String setting) {
        if (!Float.isFinite(value) || value < 0.05F || value > 1.0F) {
            throw new IllegalArgumentException("Momentum " + setting + " must be between 0.05 and 1");
        }
    }
}
