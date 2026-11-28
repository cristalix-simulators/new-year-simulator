package dev.jhonnik.newyear.snow.config;

import dev.jhonnik.newyear.tool.zone.config.ZoneToolConfig;
import dev.matswuuu.simulator.number.BigNumber;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class SnowMiningConfig implements ZoneToolConfig {

    @NotBlank
    private String zone = "snow-zone";

    @NotBlank
    private String toolCategory = "shovel";

    @Min(1)
    private int maxActivePiles = 24;

    @Min(1)
    @Max(8)
    private int minLayers = 1;

    @Min(1)
    @Max(8)
    private int maxLayers = 8;

    @Min(1)
    private int healthPerLayer = 2;

    private float hardness = 0.8f;

    @Min(1)
    @Max(8)
    private int reach = 4;

    @NotNull
    @DurationMin(millis = 50)
    private Duration respawnDelay = Duration.ofSeconds(3);

    @NotNull
    private BigNumber moneyPerLayer = new BigNumber(1);

    @NotNull
    private BigNumber snowflakesPerLayer = new BigNumber(1);

    @AssertTrue(message = "Snow layers, health and rewards must form a valid positive range")
    public boolean isMiningSettingsValid() {
        return minLayers <= maxLayers
                && healthPerLayer <= Integer.MAX_VALUE / 8
                && hardness >= 0.1f && hardness <= 10.0f
                && moneyPerLayer != null
                && moneyPerLayer.compareTo(BigNumber.ZERO) > 0
                && snowflakesPerLayer != null
                && snowflakesPerLayer.compareTo(BigNumber.ZERO) >= 0;
    }
}
