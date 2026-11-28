package io.github.gwsheridan.stepforward.movement;

public final class EnergyStore {
    private int units;

    public int units() {
        return units;
    }

    public int credit(int amount, EnergyProfile profile) {
        normalise(profile);
        int previous = units;
        units = (int) Math.min((long) units + Math.max(amount, 0), profile.capacityUnits());
        return units - previous;
    }

    public boolean pay(int amount, boolean emergency, EnergyProfile profile) {
        normalise(profile);
        if (amount < 0 || (amount > 0 && units - (emergency ? 0 : profile.reserveUnits()) < amount)) {
            return false;
        }
        units -= amount;
        return true;
    }

    public void restore(int savedUnits) {
        units = Math.clamp(savedUnits, 0, 10_000 * EnergyProfile.UNITS_PER_KE);
    }

    public void normalise(EnergyProfile profile) {
        units = Math.min(units, profile.capacityUnits());
    }
}
