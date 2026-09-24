package dev.jhonnik.newyear.daynight.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class DayNightConfig {

    @NotNull
    @DurationMin(seconds = 5)
    private Duration dayDuration;

    @NotNull
    @DurationMin(seconds = 5)
    private Duration nightDuration;

    @NotBlank
    private String dayTexturePath;

    @NotBlank
    private String nightTexturePath;
}
