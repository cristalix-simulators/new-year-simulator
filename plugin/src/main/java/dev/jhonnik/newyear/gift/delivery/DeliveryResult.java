package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.number.BigNumber;

public record DeliveryResult(
        boolean success,
        String message,
        Chimney nextTarget,
        BigNumber reward
) {

    public DeliveryResult(boolean success, String message, Chimney nextTarget) {
        this(success, message, nextTarget, null);
    }

    public static DeliveryResult rejected(String message) {
        return new DeliveryResult(false, message, null, null);
    }
}