package dev.jhonnik.newyear.gift.config;

import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

@Data
public class GiftWeightBonusDefinition {

    @PositiveOrZero
    private double bonusPerKg;
}