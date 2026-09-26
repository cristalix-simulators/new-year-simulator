package dev.jhonnik.newyear.snowflake.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SnowflakeRange {

    @NotNull
    private BigNumber min;

    @NotNull
    private BigNumber max;

    @AssertTrue
    public boolean isValidRange() {
        return min != null && max != null && min.greaterThan(BigNumber.ZERO) && max.greaterThanOrEqual(min);
    }
}
