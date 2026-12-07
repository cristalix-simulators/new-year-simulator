package dev.jhonnik.newyear.event.common;

import gg.cristalix.enginex.color.Color;
import lombok.Value;

/**
 * Something that is on the player for a while, like a bonus they picked up, for the cards at the left of the screen:
 * its name, already translated, the part of the time that is left from 0 to 1, its color and
 * the texture of its icon, empty for a card without an icon, and the words that tell what it does, shown over the
 * card when the cursor is on it. The color of the frame is not the color of the effect: it goes from green to red
 * while the time runs out.
 */
@Value
public class Effect {

    String title;
    double progress;
    Color color;
    String texture;
    String description;

}
