package dev.jhonnik.newyear.resource;

import dev.matswuuu.simulator.game.CountableItem;
import dev.matswuuu.simulator.game.GameObject;

public interface NewYearResourceObject extends GameObject, CountableItem {

    int getOrder();

    String SECTION = "resources";
}
