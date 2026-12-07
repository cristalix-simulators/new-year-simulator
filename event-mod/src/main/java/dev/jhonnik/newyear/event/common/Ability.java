package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.color.Color;
import lombok.Value;

/**
 * Something the player can do or that is going on with them, for the plates at the bottom of the screen: its name and
 * value, already translated, the filled part of its bar from 0 to 1 and its color.
 */
@Value
public class Ability {

    String title;
    String value;
    double progress;
    Color color;

}
