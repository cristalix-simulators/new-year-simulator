package dev.jhonnik.newyear.wrappingpaper.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class WrappingPaperCraftRecipeDefinition {

    @NotBlank
    private String resultName;

    @Min(1)
    private int paintAmount = 1;

    @Min(1)
    private int paperAmount;

    @NotNull
    @DurationMin(millis = 100)
    private Duration duration;
}
