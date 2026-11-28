package io.github.gwsheridan.stepforward.movement;

import java.util.Locale;
import java.util.Optional;

public enum AttributeMode {
    ADAPTIVE,
    ADDITIVE,
    CAPPED,
    INDEPENDENT;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<AttributeMode> byId(String id) {
        try {
            return Optional.of(valueOf(id.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }
}
