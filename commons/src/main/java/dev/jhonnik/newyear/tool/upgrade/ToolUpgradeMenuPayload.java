package dev.jhonnik.newyear.tool.upgrade;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.simulator.game.resource.GameResource;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ToolUpgradeMenuPayload {

    @SerializedName("tool")
    private Tool tool;
    @SerializedName("balances")
    private List<GameResource> balances;
    @SerializedName("upgrades")
    private List<ToolUpgradeView> upgrades;
}
