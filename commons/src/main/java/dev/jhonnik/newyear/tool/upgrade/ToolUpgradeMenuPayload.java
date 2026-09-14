package dev.jhonnik.newyear.tool.upgrade;

import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.simulator.game.resource.GameResource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ToolUpgradeMenuPayload {

    private Tool tool;
    private List<GameResource> balances;
    private List<ToolUpgradeView> upgrades;
}
