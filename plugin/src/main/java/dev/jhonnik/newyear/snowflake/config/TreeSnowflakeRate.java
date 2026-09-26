package dev.jhonnik.newyear.snowflake.config;

import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TreeSnowflakeRate {

    @NotNull
    private BigNumber woodRequired;

    @NotNull
    private BigNumber snowflakesPerReward;

    @AssertTrue
    public boolean isValidRate() {
        return woodRequired != null
                && snowflakesPerReward != null
                && woodRequired.greaterThan(BigNumber.ZERO)
                && snowflakesPerReward.greaterThan(BigNumber.ZERO);
    }
}
