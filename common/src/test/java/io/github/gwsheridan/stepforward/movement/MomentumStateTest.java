package io.github.gwsheridan.stepforward.movement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MomentumStateTest {
    @Test
    void acceleratesAndBrakesGradually() {
        var state = new MomentumState();
        var forward = new MomentumState.Vector(0, 1);
        var profile = MomentumProfile.DEFAULT;
        double first = state.adjust(forward, profile, 1.0, true).z();
        double second = state.adjust(forward, profile, 1.0, true).z();
        double brake = state.adjust(MomentumState.Vector.ZERO, profile, 1.0, true).z();
        assertTrue(first > 0.0 && first < second && second < 1.0);
        assertTrue(brake > 0.0 && brake < second);
        for (int tick = 0; tick < 24; tick++) {
            state.adjust(MomentumState.Vector.ZERO, profile, 1.0, true);
        }
        assertEquals(MomentumState.Vector.ZERO, state.adjust(MomentumState.Vector.ZERO, profile, 1.0, true));
    }

    @Test
    void slowerTractionPreservesMomentumThroughADirectionChange() {
        var ice = new MomentumState();
        var stone = new MomentumState();
        var profile = MomentumProfile.DEFAULT;
        var forward = new MomentumState.Vector(0, 1);
        var backward = new MomentumState.Vector(0, -1);
        for (int tick = 0; tick < 40; tick++) {
            ice.adjust(forward, profile, 0.45, true);
            stone.adjust(forward, profile, 1.0, true);
        }
        assertTrue(ice.adjust(backward, profile, 0.45, true).z() > stone.adjust(backward, profile, 1.0, true).z());
    }

    @Test
    void combinedDiagonalInputNeverExceedsVanillaInputMagnitude() {
        var state = new MomentumState();
        var profile = MomentumProfile.DEFAULT;
        var diagonal = new MomentumState.Vector(1, 1);
        for (int tick = 0; tick < 40; tick++) {
            var input = state.adjust(diagonal, profile, 1.35, true);
            assertTrue(Math.hypot(input.x(), input.z()) <= 1.00000001);
        }
    }

    @Test
    void sprintAccelerationIncreasesInputRampAndKeepsBrakingAndTarget() {
        var baseline = new MomentumState();
        var boosted = new MomentumState();
        var profile = MomentumProfile.DEFAULT;
        var forward = new MomentumState.Vector(0, 1);
        double initial = baseline.adjust(forward, profile, 0.84, true).z();
        assertEquals(initial * 1.25, boosted.adjust(forward, profile, 0.84, true, 1.25).z(), 0.000001);
        for (int tick = 0; tick < 100; tick++) {
            baseline.adjust(forward, profile, 0.84, true);
            boosted.adjust(forward, profile, 0.84, true, 1.25);
        }
        assertEquals(1.0, boosted.adjust(forward, profile, 0.84, true, 1.25).z(), 0.000001);
        assertEquals(baseline.adjust(MomentumState.Vector.ZERO, profile, 0.84, true).z(),
            boosted.adjust(MomentumState.Vector.ZERO, profile, 0.84, true, 1.25).z(), 0.000001);
    }
}
