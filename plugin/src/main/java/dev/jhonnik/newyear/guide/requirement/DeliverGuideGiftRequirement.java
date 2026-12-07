package dev.jhonnik.newyear.guide.requirement;

import dev.matswuuu.simulator.requirement.config.Requirement;
import dev.matswuuu.simulator.tutorial.hint.LocationHint;
import jakarta.validation.Valid;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Deliver the guide gift by sleigh. The target chimney is {@code guideTarget} of the gift delivery config.
 */
@Data
@EqualsAndHashCode(callSuper = true)
public final class DeliverGuideGiftRequirement extends Requirement {

    public static final String TYPE = "nye-deliver-guide-gift";

    @Valid
    private LocationHint sleighHint;
}
