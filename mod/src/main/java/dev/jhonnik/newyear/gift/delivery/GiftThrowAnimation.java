package dev.jhonnik.newyear.gift.delivery;

final class GiftThrowAnimation {
    static final double DURATION = 0.42;

    private GiftThrowAnimation() {
    }

    static double clamp(double value) {
        return Double.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
    }

    static double smooth(double value) {
        double t = clamp(value);
        return t * t * (3 - 2 * t);
    }

    static float held(double power) {
        return (float) (-0.65 - 2.55 * smooth(power));
    }

    static float released(double power, double seconds, float rest) {
        if (seconds < 0.13) {
            double t = 1 - Math.pow(1 - clamp(seconds / 0.13), 3);
            return (float) (held(power) + (-1.05 - held(power)) * t);
        }
        return (float) (-1.05 + (rest + 1.05) * smooth((seconds - 0.13) / (DURATION - 0.13)));
    }
}
