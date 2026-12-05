package dev.jhonnik.newyear.santa.config;

import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

@Data
public class SantaBagConfig {

    @Valid
    @NotNull
    private ModelDisplay modelDisplay;

    @DecimalMin("0.01")
    private double minScale = 1;

    @DecimalMin("0.01")
    private double maxScale = 2;

    @DecimalMin("0.0")
    private double progressOffsetY = 2.5;

    @DecimalMin("0.1")
    private double interactionDistance = 4;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration launchDuration = Duration.ofSeconds(3);

    @NotNull
    @DurationMin(seconds = 0)
    private Duration respawnDelay = Duration.ofSeconds(10);

    @NotNull
    @DurationMin(seconds = 1)
    private Duration targetUpdateInterval = Duration.ofMinutes(5);

    @Min(0)
    private int targetPerPlayer = 0;

    @NotNull
    private Map<Rarity, @NotNull @Min(1) Integer> giftWeights = new EnumMap<>(Rarity.class);

    public int calculateTarget(int baseTarget, int playerCount) {
        long target = baseTarget + (long) playerCount * targetPerPlayer;
        return (int) Math.min(Integer.MAX_VALUE, target);
    }

    @AssertTrue(message = "Bag maxScale must be greater than or equal to minScale")
    public boolean isScaleRangeValid() {
        return Double.isFinite(minScale) && Double.isFinite(maxScale) && maxScale >= minScale;
    }
}
