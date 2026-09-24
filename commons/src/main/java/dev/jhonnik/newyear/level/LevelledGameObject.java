package dev.jhonnik.newyear.level;

import dev.matswuuu.simulator.game.GameObject;

public interface LevelledGameObject extends GameObject {

    int getLevel();

    void setLevel(int level);

    @Override
    default String getStackKey() {
        return getName() + ":" + getLevel();
    }
}
