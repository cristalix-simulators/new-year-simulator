package dev.jhonnik.newyear.santa.config;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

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

    @AssertTrue(message = "Bag maxScale must be greater than or equal to minScale")
    public boolean isScaleRangeValid() {
        return Double.isFinite(minScale) && Double.isFinite(maxScale) && maxScale >= minScale;
    }
}
