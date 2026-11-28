package io.github.gwsheridan.stepforward.effects;

public enum KineticCue {
    DASH("kinetic_dash"),
    CHARGER("kinetic_charger"),
    WORKBENCH("kinetic_workbench");

    private final String id;

    KineticCue(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
