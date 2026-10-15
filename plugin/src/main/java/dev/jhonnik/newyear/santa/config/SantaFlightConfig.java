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
public class SantaFlightConfig {

    @Valid
    @NotNull
    private ModelDisplay modelDisplay;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration duration = Duration.ofSeconds(40);

    @DecimalMin("0.1")
    private double minSpeed = 6;

    @DecimalMin("0.1")
    private double maxSpeed = 10;

    @DecimalMin("0.1")
    private double minTargetDistance = 8;

    @Min(1)
    private int targetSelectionAttempts = 30;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration takeoffDuration = Duration.ofMillis(2500);

    @DecimalMin("1.0")
    private double takeoffHeight = 3;

    @DecimalMin("0.0")
    private double takeoffRadius = 3;

    @DecimalMin("0.25")
    private double takeoffTurns = 1.25;

    private boolean particlesEnabled = true;

    @AssertTrue(message = "Flight speed range must be finite and ordered")
    public boolean isSpeedRangeValid() {
        return Double.isFinite(minSpeed) && Double.isFinite(maxSpeed) && maxSpeed >= minSpeed;
    }
}
