package io.github.gwsheridan.stepforward.movement;

public final class MovementEnergyWindow {
    public static final int SAMPLE_TICKS = 20;
    private int samples;
    private double path;
    private double x;
    private double y;
    private double z;

    public int sample(double dx, double dy, double dz, double effort, EnergyProfile profile) {
        double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(distance) || distance > 1.0) {
            reset();
            return 0;
        }
        if (distance >= 0.0125) {
            x += dx;
            y += dy;
            z += dz;
            path += distance * effort;
        }
        if (++samples < SAMPLE_TICKS) {
            return 0;
        }
        double forwardProgress = Math.sqrt(x * x + y * y + z * z);
        double legitimatePath = Math.min(path, forwardProgress * 2.0);
        double generated = legitimatePath * profile.perBlock() + profile.passiveRegeneration();
        reset();
        return (int) Math.round(Math.min(generated, profile.generationLimit()) * EnergyProfile.UNITS_PER_KE);
    }

    public void reset() {
        samples = 0;
        path = 0.0;
        x = 0.0;
        y = 0.0;
        z = 0.0;
    }
}
