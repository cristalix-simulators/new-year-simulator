package dev.jhonnik.newyear.tree.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class TreeDefinition {

    @NotBlank
    private String displayName;

    @Min(1)
    private int durability;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration respawnInterval;

    @Min(1)
    private int level = 1;
}
