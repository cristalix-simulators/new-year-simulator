package dev.jhonnik.newyear.paper;

import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import lombok.Data;

@Data
public class Paper implements NewYearResourceObject {

    public static final String TYPE = "paper";

    private String name;
    private String displayName;
    private String description;

    private ItemDisplay display;
    private BigNumber quantity;

    @Override
    public Display getDisplay() {
        return display;
    }
}
