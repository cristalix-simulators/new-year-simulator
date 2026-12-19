package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.color.Color;
import lombok.AllArgsConstructor;
import lombok.Value;

/**
 * Something the player can do or that is going on with them, for the plates at the bottom of the screen: its name and
 * value, already translated, the filled part of its bar from 0 to 1, its color and a point on the bar to look at.
 */
@Value
@AllArgsConstructor
public class Ability {

    String title;
    String value;
    double progress;
    Color color;
    /**
     * A point on the bar from 0 to 1, such as a limit not to pass; below 0 for none.
     */
    double mark;

    public Ability(String title, String value, double progress, Color color) {
        this(title, value, progress, color, -1);
    }

}
