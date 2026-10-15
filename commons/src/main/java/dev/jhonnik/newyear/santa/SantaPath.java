package dev.jhonnik.newyear.santa;

public final class SantaPath {

    private SantaPath() {
    }

    public static double[] position(double[][] points, double progress) {
        int segments = segmentCount(points);

        double scaled = clamp(progress) * segments;
        int segment = Math.min(segments - 1, (int) scaled);

        double t = scaled - segment;
        double u = 1 - t;

        int offset = segment * 3;

        double[] result = new double[3];

        for (int axis = 0; axis < 3; axis++) {
            result[axis] =
                    u * u * u * points[offset][axis]
                            + 3 * u * u * t * points[offset + 1][axis]
                            + 3 * u * t * t * points[offset + 2][axis]
                            + t * t * t * points[offset + 3][axis];
        }

        return result;
    }

    public static float yaw(double[][] points, double progress, float fallback) {
        int segments = segmentCount(points);

        double scaled = clamp(progress) * segments;
        int segment = Math.min(segments - 1, (int) scaled);

        double t = scaled - segment;
        double u = 1 - t;

        int offset = segment * 3;

        double dx =
                3 * u * u
                        * (points[offset + 1][0] - points[offset][0])
                        + 6 * u * t
                        * (points[offset + 2][0] - points[offset + 1][0])
                        + 3 * t * t
                        * (points[offset + 3][0] - points[offset + 2][0]);

        double dz =
                3 * u * u
                        * (points[offset + 1][2] - points[offset][2])
                        + 6 * u * t
                        * (points[offset + 2][2] - points[offset + 1][2])
                        + 3 * t * t
                        * (points[offset + 3][2] - points[offset + 2][2]);

        if (dx * dx + dz * dz < 0.000001) {
            return fallback;
        }

        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static int segmentCount(double[][] points) {
        if (points == null || points.length < 4 || (points.length - 1) % 3 != 0) {
            throw new IllegalArgumentException(
                    "Santa path must contain 3 * segmentCount + 1 points"
            );
        }

        return (points.length - 1) / 3;
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }
}