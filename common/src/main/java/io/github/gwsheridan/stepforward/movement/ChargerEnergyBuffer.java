package io.github.gwsheridan.stepforward.movement;

import io.github.gwsheridan.stepforward.config.ExternalEnergySettings;

public final class ChargerEnergyBuffer {
    public static final int CAPACITY = 50 * EnergyProfile.UNITS_PER_KE;

    private int units;
    private long inputTick = Long.MIN_VALUE;
    private int inputThisTick;

    public int units() {
        return units;
    }

    public int insert(long offered, long tick, ExternalEnergySettings settings, boolean simulate) {
        if (offered <= 0 || !settings.enabled()) {
            return 0;
        }
        int used = inputTick == tick ? inputThisTick : 0;
        int remaining = Math.max(0, settings.inputPerTick() - used);
        int room = (CAPACITY - units) / settings.milliKePerUnit();
        int accepted = (int) Math.min(offered, Math.min(remaining, room));
        if (accepted > 0 && !simulate) {
            units += accepted * settings.milliKePerUnit();
            inputTick = tick;
            inputThisTick = used + accepted;
        }
        return accepted;
    }

    public int withdraw(int requested) {
        int taken = Math.clamp(requested, 0, units);
        units -= taken;
        return taken;
    }

    public void load(int savedUnits, long savedTick, int savedInput) {
        units = Math.clamp(savedUnits, 0, CAPACITY);
        inputTick = savedTick;
        inputThisTick = Math.clamp(savedInput, 0, CAPACITY);
    }

    public State snapshot() {
        return new State(units, inputTick, inputThisTick);
    }

    public void restore(State state) {
        units = state.units();
        inputTick = state.inputTick();
        inputThisTick = state.inputThisTick();
    }

    public record State(int units, long inputTick, int inputThisTick) {}
}
