package dev.jhonnik.newyear.gift.config;

import dev.jhonnik.newyear.toy.ToyCondition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.EnumMap;
import java.util.Map;

@Data
public class GiftPriceBonusesDefinition {

    @NotNull
    private Map<ToyCondition, Double> condition = new EnumMap<>(ToyCondition.class);

    @NotNull
    @Valid
    private GiftWeightBonusDefinition weight = new GiftWeightBonusDefinition();
}