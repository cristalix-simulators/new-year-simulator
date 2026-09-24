package dev.jhonnik.newyear.gift.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GiftLevelDefinition {

    @Min(1)
    private int level;

    @NotNull
    private BigNumber minPrice;

    @NotNull
    private BigNumber maxPrice;
}
