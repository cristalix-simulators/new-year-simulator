package dev.jhonnik.newyear.guide.requirement;

import dev.matswuuu.simulator.requirement.config.BigNumberRequirement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class HaveGuideItemRequirement extends BigNumberRequirement {

    public static final String TYPE = "nye-have-guide-item";

    @NotBlank
    private String itemName;

    @Min(1)
    private Integer level;

    @NotBlank
    private String displayName;
}
