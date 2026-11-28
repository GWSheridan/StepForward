package io.github.gwsheridan.stepforward.movement;

import java.util.Objects;

public record StepPolicy(
    MovementMode mode,
    float height,
    float limit,
    boolean sprinting,
    boolean sneaking,
    boolean edgeProtection,
    boolean preserveExternalHeight,
    boolean suppressAutoJump,
    boolean allowPlayerModes,
    AttributeMode attributeMode
) {
    public static final float VANILLA_HEIGHT = 0.6F;
    public static final float MAXIMUM_HEIGHT = 3.0F;
    public static final StepPolicy DEFAULT = new StepPolicy(
        MovementMode.ADAPTIVE, 1.25F, 1.25F, true, false, true, true, true, true, AttributeMode.ADAPTIVE);
    public static final StepPolicy DISABLED = DEFAULT.withMode(MovementMode.VANILLA);

    public StepPolicy {
        Objects.requireNonNull(mode);
        Objects.requireNonNull(attributeMode);
        if (!Float.isFinite(height) || height < VANILLA_HEIGHT || height > MAXIMUM_HEIGHT
            || !Float.isFinite(limit) || limit < VANILLA_HEIGHT || limit > MAXIMUM_HEIGHT) {
            throw new IllegalArgumentException("Step heights must be between 0.6 and 3 blocks");
        }
    }

    public boolean enabled() {
        return mode != MovementMode.VANILLA;
    }

    public float targetHeight() {
        float target = switch (mode) {
            case VANILLA -> VANILLA_HEIGHT;
            case CLASSIC, PRECISION -> Math.min(height, 1.0F);
            case ADAPTIVE, CUSTOM -> height;
            case ENHANCED -> Math.max(height, 1.5F);
        };
        return Math.min(target, limit);
    }

    public float effectiveHeight(float externalHeight) {
        if (!enabled()) {
            return externalHeight;
        }
        float target = targetHeight();
        if (!preserveExternalHeight) {
            return Math.max(target, Math.min(externalHeight, VANILLA_HEIGHT));
        }
        float bonus = target - VANILLA_HEIGHT;
        return switch (attributeMode) {
            case ADAPTIVE, INDEPENDENT -> Math.max(target, externalHeight);
            case ADDITIVE -> Math.max(target, externalHeight + bonus);
            case CAPPED -> Math.max(Math.max(target, externalHeight), Math.min(limit, externalHeight + bonus));
        };
    }

    public boolean requiresSupport() {
        return mode == MovementMode.PRECISION || edgeProtection && mode != MovementMode.CLASSIC;
    }

    public StepPolicy forPreference(MovementMode preference) {
        if (!enabled() || !allowPlayerModes || preference == null) {
            return this;
        }
        return withMode(preference);
    }

    private StepPolicy withMode(MovementMode selectedMode) {
        return new StepPolicy(selectedMode, height, limit, sprinting, sneaking, edgeProtection,
            preserveExternalHeight, suppressAutoJump, allowPlayerModes, attributeMode);
    }
}
