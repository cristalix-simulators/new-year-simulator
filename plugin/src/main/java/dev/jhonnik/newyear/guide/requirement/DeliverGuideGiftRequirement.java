package dev.jhonnik.newyear.guide.requirement;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.tutorial.hint.LocationHint;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public final class DeliverGuideGiftRequirement extends Requirement {

    public static final String TYPE = "nye-deliver-guide-gift";

    @NotBlank
    private String worldId;

    @NotBlank
    private String chimneyId;

    @Valid
    private LocationHint sleighHint;
}
