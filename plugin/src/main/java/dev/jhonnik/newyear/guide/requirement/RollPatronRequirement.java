package dev.jhonnik.newyear.guide.requirement;

import dev.matswuuu.simulator.requirement.config.Requirement;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public final class RollPatronRequirement extends Requirement {
    public static final String TYPE = "nye-roll-patron";
}
