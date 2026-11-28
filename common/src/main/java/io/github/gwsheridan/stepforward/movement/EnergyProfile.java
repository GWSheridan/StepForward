package io.github.gwsheridan.stepforward.movement;

public record EnergyProfile(
    boolean enabled,
    boolean allowUnequipped,
    int capacity,
    int emergencyReserve,
    float perBlock,
    float generationLimit,
    float passiveRegeneration,
    float deathRetention
) {
    public static final int UNITS_PER_KE = 1000;
    public static final EnergyProfile DEFAULT = new EnergyProfile(false, true, 100, 8, 1.5F, 6.0F, 0.0F, 0.5F);

    public EnergyProfile {
        if (capacity < 1 || capacity > 10_000 || emergencyReserve < 0 || emergencyReserve > capacity) {
            throw new IllegalArgumentException("Invalid energy capacity or reserve");
        }
        validate(perBlock, 100.0F, "energy per block");
        validate(generationLimit, 100.0F, "generation limit");
        validate(passiveRegeneration, generationLimit, "passive regeneration");
        validate(deathRetention, 1.0F, "death retention");
    }

    public int capacityUnits() {
        return capacity * UNITS_PER_KE;
    }

    public EnergyProfile withEnabled(boolean enabled) {
        return this.enabled == enabled ? this : new EnergyProfile(enabled, allowUnequipped, capacity, emergencyReserve,
            perBlock, generationLimit, passiveRegeneration, deathRetention);
    }

    public int reserveUnits() {
        return emergencyReserve * UNITS_PER_KE;
    }

    private static void validate(float value, float maximum, String name) {
        if (!Float.isFinite(value) || value < 0.0F || value > maximum) {
            throw new IllegalArgumentException("Invalid " + name);
        }
    }
}
