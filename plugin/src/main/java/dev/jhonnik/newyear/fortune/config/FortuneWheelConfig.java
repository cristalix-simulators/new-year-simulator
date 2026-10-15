package dev.jhonnik.newyear.fortune.config;

import dev.matswuuu.simulator.reward.config.Reward;
import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class FortuneWheelConfig {

    private boolean enabled = true;

    @Valid
    @NotEmpty
    private Map<@NotBlank String, @NotNull @Valid Wheel> wheels = new LinkedHashMap<>();

    @Data
    public static class Wheel {

        @NotBlank
        private String title;

        @NotNull
        @DurationMin(seconds = 1)
        private Duration cooldown;

        @NotNull
        @DurationMin(seconds = 1)
        private Duration spinDuration = Duration.ofSeconds(5);

        @Valid
        @NotNull
        @Size(min = 2, max = 16)
        private List<@NotNull @Valid Section> sections;

        @AssertTrue(message = "Wheel section ids must be unique")
        public boolean isSectionIdsUnique() {
            if (sections == null) {
                return true;
            }

            Set<String> ids = new HashSet<>();

            for (Section section : sections) {
                if (section != null && !ids.add(section.getId())) {
                    return false;
                }
            }

            return true;
        }
    }

    @Data
    public static class Section {

        @NotBlank
        private String id;

        @NotBlank
        private String title;

        @Min(1)
        private int weight = 1;

        @Valid
        private Display display;

        @Valid
        @NotEmpty
        private List<@NotNull @Valid Reward> rewards;
    }
}