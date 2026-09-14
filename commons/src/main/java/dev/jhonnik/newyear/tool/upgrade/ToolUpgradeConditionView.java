package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.util.Description;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ToolUpgradeConditionView {

    private Description description;
    private boolean completed;
    private double progress;
    private String progressText;

}