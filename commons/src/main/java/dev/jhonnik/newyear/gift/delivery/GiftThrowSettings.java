package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowSettings {

    private int chargeTicks;
    private double minSpeed;
    private double maxSpeed;
    private double gravity;
    private int maxFlightTicks;
}