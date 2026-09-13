package dev.jhonnik.newyear.player;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.resource.NewYearResourceObject;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;

public class NewYearPlayerInventory extends SimulatorPlayerInventory {

    @Override
    public String getSection(GameObject item) {
        if (item instanceof NewYearResourceObject) {
            return NewYearResourceObject.SECTION;
        }

        if (item instanceof Gift) {
            return Gift.SECTION;
        }

        return super.getSection(item);
    }
}
