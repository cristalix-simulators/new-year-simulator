package dev.jhonnik.newyear.ui;

/**
 * Small math helpers of the client UI that several screens need.
 */
public final class NewYearMath {

    private NewYearMath() {
    }

    /**
     * Keeps the value between 0 and 1, for progress bars and animation phases.
     */
    public static double clamp01(double value) {
        return Math.max(0, Math.min(1, value));
    }

    /**
     * Keeps the value between the two bounds. A maximum below the minimum gives the minimum.
     */
    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(Math.max(min, max), value));
    }

}
