package dev.jhonnik.newyear.gift.upgrade;

public final class GiftUpgradeMath {

    private static final double GAIN_FACTOR = 0.8;

    public static double priceMultiplier(double percent) {
        if (!Double.isFinite(percent) || percent < 0.01 || percent > 99.99) {
            throw new IllegalArgumentException("Upgrade chance must be between 0.01 and 99.99");
        }

        return 1.0 + (100.0 / percent - 1.0) * GAIN_FACTOR;
    }
}
