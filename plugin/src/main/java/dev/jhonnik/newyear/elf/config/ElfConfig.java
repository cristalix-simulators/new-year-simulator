package dev.jhonnik.newyear.elf.config;

import dev.jhonnik.newyear.NewYearResource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Data
public class ElfConfig {

    @NotBlank
    private String currencyResourceName = NewYearResource.SNOWFLAKES;

    @Valid
    @NotNull
    private ElfMenuConfig menu = new ElfMenuConfig();

    @Valid
    @NotNull
    private ElfEnergyConfig energy = new ElfEnergyConfig();

    @Valid
    @NotNull
    private ElfDonateConfig donate = new ElfDonateConfig();

    @NotNull
    @DurationMin(millis = 50)
    private Duration tickInterval = Duration.ofSeconds(1);

    @Min(1)
    private int maximumCompletionsPerTick = 100;

    @NotEmpty
    private List<@Valid ElfLocationConfig> locations = new ArrayList<>();

    public Optional<ElfLocationConfig> getLocation(String worldId) {
        return locations.stream()
                .filter(location -> location.getWorldId().equals(worldId))
                .findFirst();
    }

    public ElfLocationConfig requireLocation(String worldId) {
        return getLocation(worldId)
                .orElseThrow(() -> new IllegalStateException("Elf location is not configured: " + worldId));
    }
}
