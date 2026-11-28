package io.github.gwsheridan.stepforward.movement;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CameraStepTest {
    @Test
    void cameraOffsetEasesToZeroWithoutOvershoot() {
        CameraStep camera = new CameraStep();
        assertFalse(camera.active(100));
        camera.add(1.0, 100);
        assertEquals(-1.0, camera.offset(100));
        assertEquals(-0.25, camera.offset(185));
        assertEquals(0.0, camera.offset(270));
        assertFalse(camera.active(270));
    }

    @Test
    void consecutiveStepsCarryTheirOffsetWithinTheCameraLimit() {
        CameraStep camera = new CameraStep();
        camera.add(0.5, 100);
        camera.add(0.5, 185);
        assertEquals(-0.625, camera.offset(185));
        camera.add(1.0, 185);
        assertEquals(-1.15, camera.offset(185));
        assertTrue(camera.active(186));
        camera.clear();
        assertFalse(camera.active(186));
    }
}
