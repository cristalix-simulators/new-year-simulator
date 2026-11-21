package dev.jhonnik.newyear.snowflake.config;

import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.Map;

@Data
public class SnowflakesConfig {

    @NotBlank
    private String resourceName;

    @NotEmpty
    private Map<Integer, Map<Rarity, @Valid SnowflakeRange>> flowers;

    @NotEmpty
    private Map<Integer, @Valid TreeSnowflakeRate> trees;

    public SnowflakeRange requireFlowerRange(int level, Rarity rarity) {
        Map<Rarity, SnowflakeRange> ranges = flowers.get(level);
        SnowflakeRange range = ranges == null ? null : ranges.get(rarity);

        if (range == null) {
            throw new IllegalArgumentException(
                    "Missing snowflake reward for flower level " + level + ", rarity " + rarity
            );
        }

        return range;
    }

    public TreeSnowflakeRate requireTreeRate(int level) {
        TreeSnowflakeRate rate = trees.get(level);

        if (rate == null) {
            throw new IllegalArgumentException("Missing snowflake reward for tree level " + level);
        }

        return rate;
    }
}
