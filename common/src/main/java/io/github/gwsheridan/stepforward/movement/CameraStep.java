package io.github.gwsheridan.stepforward.movement;

public final class CameraStep {
    private static final double MAXIMUM_OFFSET = 1.15;
    private static final long DURATION_MILLIS = 170;

    private long startedAt;
    private double initialOffset;

    public void add(double rise, long now) {
        if (rise <= 0.0 || !Double.isFinite(rise)) {
            return;
        }
        initialOffset = Math.max(-MAXIMUM_OFFSET, offset(now) - rise);
        startedAt = now;
    }

    public boolean active(long now) {
        return initialOffset != 0.0 && now - startedAt < DURATION_MILLIS;
    }

    public double offset(long now) {
        if (!active(now)) {
            return 0.0;
        }
        double remaining = 1.0 - Math.clamp((double) (now - startedAt) / DURATION_MILLIS, 0.0, 1.0);
        return initialOffset * remaining * remaining;
    }

    public void clear() {
        initialOffset = 0.0;
    }
}
