package dev.jhonnik.newyear.santa.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class SantaRollConfig {

    @NotBlank
    private String title = "Подарок Санты";

    @NotNull
    @DurationMin(millis = 100)
    private Duration duration = Duration.ofSeconds(4);
}
