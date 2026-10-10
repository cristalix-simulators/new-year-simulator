package dev.jhonnik.newyear.santa;

public final class SantaPath {

    private SantaPath() {
    }

    public static double[] position(double[][] points, double progress) {
        double t = Math.max(0, Math.min(1, progress));
        double u = 1 - t;

        double[] result = new double[3];

        for (int i = 0; i < 3; i++) {
            result[i] =
                    u * u * u * points[0][i]
                            + 3 * u * u * t * points[1][i]
                            + 3 * u * t * t * points[2][i]
                            + t * t * t * points[3][i];
        }

        return result;
    }

    public static float yaw(
            double[][] points,
            double progress,
            float fallback
    ) {
        double t = Math.max(0, Math.min(1, progress));
        double u = 1 - t;

        double dx =
                3 * u * u * (points[1][0] - points[0][0])
                        + 6 * u * t * (points[2][0] - points[1][0])
                        + 3 * t * t * (points[3][0] - points[2][0]);

        double dz =
                3 * u * u * (points[1][2] - points[0][2])
                        + 6 * u * t * (points[2][2] - points[1][2])
                        + 3 * t * t * (points[3][2] - points[2][2]);

        if (dx * dx + dz * dz < 0.000001) {
            return fallback;
        }

        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}