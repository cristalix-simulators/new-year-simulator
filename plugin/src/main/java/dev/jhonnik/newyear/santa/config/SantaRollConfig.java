package dev.jhonnik.newyear.santa.config;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class SantaRollConfig {

    @NotBlank
    private String title = NewYearI18n.SANTA_SANTA_ROLL_CONFIG_SANTA_GIFT;

    @NotNull
    @DurationMin(millis = 100)
    private Duration duration = Duration.ofMillis(4000);

    @NotNull
    @DurationMin(millis = 100)
    private Duration resultDuration = Duration.ofMillis(1500);
}
