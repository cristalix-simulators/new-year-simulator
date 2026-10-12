package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowSettings {

    private int chargeTicks;
    private double minSpeed;
    private double maxSpeed;
    private double gravity;
    private int maxFlightTicks;
}