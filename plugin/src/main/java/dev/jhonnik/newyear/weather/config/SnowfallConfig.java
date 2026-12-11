package dev.jhonnik.newyear.weather.config;

import dev.jhonnik.newyear.weather.SnowfallPayload;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * The falling snow the client plays around each player who has it on in the settings.
 */
@Data
public class SnowfallConfig {

    /** The worlds without snow, by id. */
    private List<@NotBlank String> disabledWorlds = new ArrayList<>();

    @Min(1)
    @Max(4000)
    private int flakes = 900;

    @DecimalMin("4.0")
    @DecimalMax("64.0")
    private double radius = 24;

    @DecimalMin("4.0")
    @DecimalMax("64.0")
    private double height = 24;

    @DecimalMin(value = "0.0", inclusive = false)
    private double minSize = 0.05;

    @DecimalMin(value = "0.0", inclusive = false)
    private double maxSize = 0.1;

    @DecimalMin(value = "0.0", inclusive = false)
    private double minFallSpeed = 1.2;

    @DecimalMin(value = "0.0", inclusive = false)
    private double maxFallSpeed = 2.2;

    @DecimalMin("0.0")
    private double swayAmplitude = 0.3;

    @DecimalMin("0.0")
    private double swayFrequency = 0.5;

    private double windX = 0.25;

    private double windZ = 0.1;

    @DecimalMin(value = "0.0", inclusive = false)
    @DecimalMax("1.0")
    private double alpha = 0.85;

    /** Blocks the snow falls through, such as the barriers above a map. */
    private List<@NotNull @NotBlank String> ignoredBlocks = new ArrayList<>(List.of("minecraft:barrier"));

    @AssertTrue(message = "minSize must not exceed maxSize")
    public boolean isSizeRangeValid() {
        return minSize <= maxSize;
    }

    @AssertTrue(message = "minFallSpeed must not exceed maxFallSpeed")
    public boolean isFallSpeedRangeValid() {
        return minFallSpeed <= maxFallSpeed;
    }

    public SnowfallPayload.Settings toSettings() {
        SnowfallPayload.Settings settings = new SnowfallPayload.Settings();
        settings.setFlakes(flakes);
        settings.setRadius(radius);
        settings.setHeight(height);
        settings.setMinSize(minSize);
        settings.setMaxSize(maxSize);
        settings.setMinFallSpeed(minFallSpeed);
        settings.setMaxFallSpeed(maxFallSpeed);
        settings.setSwayAmplitude(swayAmplitude);
        settings.setSwayFrequency(swayFrequency);
        settings.setWindX(windX);
        settings.setWindZ(windZ);
        settings.setAlpha(alpha);
        settings.setIgnoredBlocks(new ArrayList<>(ignoredBlocks));
        return settings;
    }
}
