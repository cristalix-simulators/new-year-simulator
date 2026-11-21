package dev.jhonnik.newyear.gift.upgrade;

public final class GiftUpgradeMath {

    public static final double MIN_PERCENT = 0.01;
    public static final int MAX_PERCENT = 75;

    private static final double GAIN_FACTOR = 0.8;

    public static boolean isPercentInRange(double percent) {
        return percent >= MIN_PERCENT && percent <= MAX_PERCENT;
    }

    public static double priceMultiplier(double percent) {
        if (!isPercentInRange(percent)) {
            throw new IllegalArgumentException("Upgrade chance must be between " + MIN_PERCENT + " and " + MAX_PERCENT);
        }

        return 1.0 + (100.0 / percent - 1.0) * GAIN_FACTOR;
    }
}
