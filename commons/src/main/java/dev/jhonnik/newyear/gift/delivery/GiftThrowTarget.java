package dev.jhonnik.newyear.gift.delivery;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GiftThrowTarget {

    private double x;
    private double y;
    private double z;

    private double hitRadius;
    private double perfectRadius;
}