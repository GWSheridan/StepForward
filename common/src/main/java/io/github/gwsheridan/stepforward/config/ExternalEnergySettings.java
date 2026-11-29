package io.github.gwsheridan.stepforward.config;

public record ExternalEnergySettings(boolean enabled, int milliKePerUnit, int inputPerTick) {
    public static final ExternalEnergySettings DEFAULT = new ExternalEnergySettings(false, 10, 100);

    public ExternalEnergySettings {
        if (milliKePerUnit < 1 || milliKePerUnit > 50_000) {
            throw new IllegalArgumentException("milli-ke-per-unit must be between 1 and 50000");
        }
        if (inputPerTick < 1 || inputPerTick > 50_000) {
            throw new IllegalArgumentException("input-per-tick must be between 1 and 50000");
        }
    }
}
