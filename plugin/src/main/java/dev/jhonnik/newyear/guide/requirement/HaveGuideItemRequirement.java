package dev.jhonnik.newyear.guide.requirement;

import dev.matswuuu.simulator.requirement.config.BigNumberRequirement;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class HaveGuideItemRequirement extends BigNumberRequirement {

    public static final String TYPE = "nye-have-guide-item";

    @NotBlank
    private String itemName;

    @NotBlank
    private String displayName;
}
