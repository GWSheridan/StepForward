package io.github.gwsheridan.stepforward.movement;

import java.util.Locale;
import java.util.Optional;

public enum KineticAbility {
    KINETIC_DASH(24, 0.85F, 3.5F, 6),
    SPRINT_BOOST(100, 0.30F, 8.0F, 28),
    LONG_JUMP(42, 0.64F, 4.0F, 12),
    DOUBLE_JUMP(32, 0.52F, 3.0F, 10),
    AIR_DASH(36, 0.78F, 3.5F, 8),
    WALL_JUMP(35, 0.55F, 3.0F, 12),
    AQUA_BOOST(30, 0.65F, 3.5F, 8),
    EMERGENCY_BRAKING(20, 0.80F, 1.0F, 3),
    GRAPPLE(50, 0.95F, 12.0F, 12);

    private final int cooldown;
    private final float strength;
    private final float range;
    private final int duration;

    KineticAbility(int cooldown, float strength, float range, int duration) {
        this.cooldown = cooldown;
        this.strength = strength;
        this.range = range;
        this.duration = duration;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public int mask() {
        return 1 << ordinal();
    }

    public static Optional<KineticAbility> byId(String id) {
        try {
            return Optional.of(valueOf(id.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    public Rule defaults() {
        int energyCost = switch (this) {
            case EMERGENCY_BRAKING -> 3;
            case GRAPPLE -> 8;
            default -> 6;
        };
        return new Rule(true, true, cooldown, strength, range, duration, "", energyCost);
    }

    public record Rule(boolean enabled, boolean multiplayer, int cooldownTicks, float strength,
                       float range, int durationTicks, String requiredItem, int energyCost) {
        public Rule {
            if (cooldownTicks < 1 || cooldownTicks > 12000 || durationTicks < 1 || durationTicks > 200
                || !Float.isFinite(strength) || strength < 0.05F || strength > 1.5F
                || !Float.isFinite(range) || range < 0.5F || range > 16.0F || energyCost < 0 || energyCost > 10000
                || !requiredItem.matches("(?:[a-z0-9_.-]+:[a-z0-9_./-]+)?")) {
                throw new IllegalArgumentException("Invalid ability settings");
            }
        }
    }
}
