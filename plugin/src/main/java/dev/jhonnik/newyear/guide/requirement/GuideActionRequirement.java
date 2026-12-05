package dev.jhonnik.newyear.guide.requirement;

import dev.matswuuu.simulator.requirement.config.BigNumberRequirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public final class GuideActionRequirement extends BigNumberRequirement {
    public static final String TYPE = "nye-guide-action";
    public static final String TOY_MACHINE_USES = "nye:toy-machine-uses";
    public static final String GIFTS_CRAFTED = "nye:gifts-crafted";
    public static final String SNOW_ARTIFACTS = "nye:guide-snow-artifacts";

    @NotBlank
    private String statistic;
    @NotBlank
    private String displayName;
}
