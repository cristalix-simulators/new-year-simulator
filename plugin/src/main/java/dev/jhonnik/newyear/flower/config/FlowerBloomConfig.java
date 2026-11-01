package dev.jhonnik.newyear.flower.config;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class FlowerBloomConfig {

    private boolean enabled = true;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration interval = Duration.ofSeconds(30);

    @NotNull
    @DurationMin(seconds = 1)
    private Duration duration = Duration.ofSeconds(15);

    @DecimalMin("0.1")
    private double searchRadius = 12;
}
