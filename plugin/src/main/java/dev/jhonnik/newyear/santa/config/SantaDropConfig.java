package dev.jhonnik.newyear.santa.config;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class SantaDropConfig {

    @Valid
    @NotNull
    private ModelDisplay modelDisplay;

    @NotNull
    @DurationMin(millis = 100)
    private Duration minInterval = Duration.ofMillis(1000);

    @NotNull
    @DurationMin(millis = 100)
    private Duration maxInterval = Duration.ofMillis(2500);

    @NotNull
    @DurationMin(millis = 100)
    private Duration fallDuration = Duration.ofSeconds(2);

    @NotNull
    @DurationMin(seconds = 1)
    private Duration lifetime = Duration.ofSeconds(60);

    @DecimalMin("0.0")
    private double horizontalScatter = 3;

    @DecimalMin("0.1")
    private double interactionDistance = 3;

    @Min(1)
    private int landingSelectionAttempts = 20;

    @Min(1)
    private int maxPerPlayerPerCycle = 20;

    @NotNull
    private SantaPickupMode pickupMode = SantaPickupMode.RIGHT_CLICK;

    @AssertTrue(message = "Drop maxInterval must be greater than or equal to minInterval")
    public boolean isIntervalRangeValid() {
        return minInterval == null || maxInterval == null || maxInterval.compareTo(minInterval) >= 0;
    }
}
