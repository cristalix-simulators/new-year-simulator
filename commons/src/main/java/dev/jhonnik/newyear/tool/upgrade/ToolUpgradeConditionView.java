package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.requirement.RequirementDescription;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ToolUpgradeConditionView {

    private RequirementDescription description;
    private boolean completed;
    private double progress;
    private String progressText;

}