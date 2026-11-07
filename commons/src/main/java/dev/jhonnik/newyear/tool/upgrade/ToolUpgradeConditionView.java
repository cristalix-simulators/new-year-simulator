package dev.jhonnik.newyear.tool.upgrade;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("description")
    private RequirementDescription description;
    @SerializedName("completed")
    private boolean completed;
    @SerializedName("progress")
    private double progress;
    @SerializedName("progressText")
    private String progressText;

}