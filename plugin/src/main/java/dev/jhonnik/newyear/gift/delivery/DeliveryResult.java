package dev.jhonnik.newyear.gift.delivery;

public record DeliveryResult(
        boolean success,
        String message,
        Chimney nextTarget
) {

    public static DeliveryResult rejected(String message) {
        return new DeliveryResult(false, message, null);
    }
}
