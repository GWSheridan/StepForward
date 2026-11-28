package io.github.gwsheridan.stepforward.movement;

import java.util.Locale;
import java.util.Optional;

public enum MovementMode {
    VANILLA,
    CLASSIC,
    ADAPTIVE,
    ENHANCED,
    PRECISION,
    CUSTOM;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<MovementMode> byId(String id) {
        try {
            return Optional.of(valueOf(id.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }
}
