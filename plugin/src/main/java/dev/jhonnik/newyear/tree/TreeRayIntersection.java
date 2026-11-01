package dev.jhonnik.newyear.tree;

public final class TreeRayIntersection {
    private TreeRayIntersection() {
    }

    public static Hit intersect(double ox, double oy, double oz, double dx, double dy, double dz,
                                int x, int y, int z, double maxDistance) {
        double[] origin = {
            ox, oy, oz
        };
        double[] direction = {
            dx, dy, dz
        };
        int[] block = {
            x, y, z
        };
        double near = 0;
        double far = maxDistance;
        int axis = -1;
        int normal = 0;
        for (int i = 0; i < 3; i++) {
            if (Math.abs(direction[i]) < 1e-9) {
                if (origin[i] < block[i] || origin[i] > block[i] + 1) {
                    return null;
                }
                continue;
            }
            double a = (block[i] - origin[i]) / direction[i];
            double b = (block[i] + 1 - origin[i]) / direction[i];
            double entry = Math.min(a, b);
            if (entry > near) {
                near = entry;
                axis = i;
                normal = direction[i] > 0 ? -1 : 1;
            }
            far = Math.min(far, Math.max(a, b));
            if (near > far) {
                return null;
            }
        }
        if (axis < 0) {
            return null;
        }
        return new Hit(ox + dx * near, oy + dy * near, oz + dz * near,
                axis == 0 ? normal : 0, axis == 1 ? normal : 0, axis == 2 ? normal : 0);
    }

    public record Hit(double x, double y, double z, int nx, int ny, int nz) {
    }
}
