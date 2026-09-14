package dev.jhonnik.newyear.flower.tool.persistent;

import dev.jhonnik.newyear.flower.tool.FlowerTool;
import dev.matswuuu.simulator.game.persistent.GameObjectDocument;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class FlowerToolDocument extends GameObjectDocument<FlowerTool> {

    private int efficiencyLevel;
    private int doubleDropLevel;

    @Override
    protected FlowerTool read() {
        return new FlowerTool();
    }

    @Override
    protected void write(FlowerTool tool) {
        super.write(tool);

        setEfficiencyLevel(tool.getEfficiencyLevel());
        setDoubleDropLevel(tool.getDoubleDropLevel());
    }

    @Override
    protected void bind(FlowerTool tool) {
        tool.setName(getName());
        tool.setEfficiencyLevel(getEfficiencyLevel());
        tool.setDoubleDropLevel(getDoubleDropLevel());
    }
}
