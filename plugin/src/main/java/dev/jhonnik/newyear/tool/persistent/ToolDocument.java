package dev.jhonnik.newyear.tool.persistent;

import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.HashMap;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = true)
public class ToolDocument extends GameObjectDocument<Tool> {

    private Map<String, Integer> upgradeLevels = new HashMap<>();

    @Override
    protected Tool read() {
        return new Tool();
    }

    @Override
    protected void write(Tool tool) {
        super.write(tool);

        setUpgradeLevels(new HashMap<>(tool.getUpgradeLevels()));
    }

    @Override
    protected void bind(Tool tool) {
        tool.setName(getName());
        tool.setUpgradeLevels(
                upgradeLevels == null
                        ? new HashMap<>()
                        : new HashMap<>(upgradeLevels)
        );
        tool.getUpgradeLevels().remove("artifact-drop");
    }
}
