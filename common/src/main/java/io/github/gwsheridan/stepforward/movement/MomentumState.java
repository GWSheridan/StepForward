package io.github.gwsheridan.stepforward.movement;

public final class MomentumState {
    private static final double STOP_THRESHOLD_SQUARED = 0.000001;
    private Vector input = Vector.ZERO;
    private boolean grounded;

    public Vector adjust(Vector target, MomentumProfile profile, double grip, boolean onGround) {
        return adjust(target, profile, grip, onGround, 1.0);
    }

    public Vector adjust(Vector target, MomentumProfile profile, double grip, boolean onGround,
                         double accelerationMultiplier) {
        if (onGround && !grounded) {
            input = input.scale(profile.landingRetention());
        }
        grounded = onGround;
        Vector direction = target.unitLimit();
        double directionLength = direction.lengthSquared();
        double inputLength = input.lengthSquared();
        double follow = directionLength < inputLength ? profile.braking() : profile.acceleration() * accelerationMultiplier;
        if (directionLength > STOP_THRESHOLD_SQUARED && inputLength > STOP_THRESHOLD_SQUARED) {
            double alignment = direction.dot(input) / Math.sqrt(directionLength * inputLength);
            double turnAmount = (1.0 - Math.clamp(alignment, -1.0, 1.0)) * 0.5;
            follow = Math.fma(turnAmount, profile.turning() - follow, follow);
        }
        double rate = Math.clamp(follow * grip, 0.025, 1.0);
        input = new Vector(Math.fma(rate, direction.x - input.x, input.x),
            Math.fma(rate, direction.z - input.z, input.z));
        if (directionLength == 0.0 && input.lengthSquared() < STOP_THRESHOLD_SQUARED) {
            input = Vector.ZERO;
        }
        return input;
    }

    public void reset() {
        input = Vector.ZERO;
        grounded = false;
    }

    public record Vector(double x, double z) {
        public static final Vector ZERO = new Vector(0.0, 0.0);

        private double lengthSquared() {
            return x * x + z * z;
        }

        private double dot(Vector other) {
            return x * other.x + z * other.z;
        }

        private Vector scale(double factor) {
            return new Vector(x * factor, z * factor);
        }

        private Vector unitLimit() {
            double length = lengthSquared();
            return length > 1.0 ? scale(1.0 / Math.sqrt(length)) : this;
        }
    }
}
