package dev.jhonnik.newyear.tool.upgrade;

import dev.matswuuu.simulator.requirement.RequirementData;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ToolUpgradeView {

    @SerializedName("id")
    private String id;

    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;

    @SerializedName("currentLevel")
    private int currentLevel;
    @SerializedName("nextLevel")
    private int nextLevel;

    /**
     * Cписок стоимости и дополнительных требований
     */
    @SerializedName("conditions")
    private List<RequirementData> conditions;

    @SerializedName("currentValue")
    private String currentValue;
    @SerializedName("nextValue")
    private String nextValue;

    @SerializedName("maximumLevel")
    private boolean maximumLevel;
    /**
     * true, когда все conditions выполнены
     * и существует следующий уровень.
     */
    @SerializedName("purchasable")
    private boolean purchasable;
}
