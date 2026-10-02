package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.requirement.RequirementDescription;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ToolUpgradeConditionView {

    private RequirementDescription description;
    private boolean completed;
    private double progress;
    private String progressText;

}