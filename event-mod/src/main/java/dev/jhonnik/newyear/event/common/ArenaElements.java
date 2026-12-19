package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.Collections;

/**
 * Small things the screens of the arena games are made of.
 */
public final class ArenaElements {

    public static final double INSET = 14;
    public static final double GAP = 10;
    public static final double ROW_GAP = 4;
    public static final double SMALL_CARVE = 2;
    /**
     * The caps are drawn like the keys of the platform: dark, with a gray edge and gold letters.
     */
    private static final Color CAP_COLOR = Palette.BLACK_62;
    private static final Color CAP_EDGE = Palette.GRAY_MIDDLE;
    private static final Color CAP_TEXT = Palette.YELLOW;
    private static final double CAP_OUTLINE = 2;
    /**
     * The distance of a HUD card from the edge of the screen.
     */
    public static final double MARGIN = 10;
    /**
     * Where the clock at the top of the screen ends, from the top: whatever hangs under it starts lower.
     */
    public static final double CLOCK_BOTTOM = MARGIN + TopHud.HEIGHT;
    public static final double KEY_HEIGHT = 24;
    public static final double BAR_HEIGHT = 12;
    /**
     * The space inside a card of the HUD.
     */
    public static final double CARD_INSET = 8;
    public static final double FADE_SECONDS = 0.25;

    /**
     * The space inside a plate that holds several lines: they keep clear of the ornaments in its corners.
     */
    public static final double PLATE_INSET = 12;
    private static final String FADE = "arena_fade";
    private static final String SLIDE = "arena_slide";
    private static final double KEY_PADDING = 8;
    private static final double KEY_GAP = 6;

    private ArenaElements() {
    }

    /**
     * Sizes are even, an odd one blurs half a pixel.
     */
    public static double even(double value) {
        return Math.ceil(value / 2) * 2;
    }

    public static String localize(String text) {
        return text == null || text.isEmpty() ? "" : TextUtil.getLocalizedText(text);
    }

    /**
     * Seconds with one digit after the point, rounded up so it never shows 0.0 while waiting.
     */
    public static String tenths(double seconds) {
        long tenths = (long) Math.ceil(seconds * 10);
        return tenths / 10 + "." + tenths % 10;
    }

    /**
     * A line that stands in the middle of its parent.
     */
    public static Text centered() {
        return new Text()
                .setOriginAndAlign(Relative.CENTER);
    }

    /**
     * A caption in capitals.
     */
    public static Text caption() {
        return new Text()
                .setFont(Font.MINECRAFT_FIVE);
    }

    /**
     * Puts the value into a text and breaks it into lines so none is wider than the room. The color of a line goes on
     * to the next one.
     *
     * @param value already translated
     * @param room  in the units of the text, the room on the screen divided by the scale of the text
     */
    public static void fit(Text text, String value, double room) {
        StringBuilder lines = new StringBuilder();
        String line = "";
        for (String word : value.split(" ")) {
            String longer = line.isEmpty() ? word : line + " " + word;
            text.setValue(longer);
            if (!line.isEmpty() && text.getSizeX() > room) {
                lines.append(line).append('\n');
                line = lastColor(line) + word;
            } else {
                line = longer;
            }
        }
        text.setValue(lines + line);
    }

    private static String lastColor(String line) {
        int at = line.lastIndexOf('\u00a7');
        return at < 0 || at + 1 >= line.length() ? "" : line.substring(at, at + 2);
    }

    /**
     * A plate with cut corners.
     */
    public static CarvedRectangle plate(double width, double height, double carve, Color color) {
        CarvedRectangle plate = new CarvedRectangle()
                .setSize(new V3(width, height))
                .setCarveSize(carve);
        plate.setColor(color);
        return plate;
    }

    /**
     * A plate of the HUD around a part of a fixed size, with the space of a card inside.
     */
    public static ArenaPlate hudCard(AbstractElement<?> content) {
        ArenaPlate card = new ArenaPlate(ArenaTexture.PLATE, content.getSizeX() + CARD_INSET * 2,
                content.getSizeY() + CARD_INSET * 2);
        content.setPos(new V3(CARD_INSET, CARD_INSET));
        card.addChild(content);
        return card;
    }

    /**
     * Brings the transparency of an element smoothly to the target.
     *
     * @param done run when it got there, {@code null} for nothing; it may be run more than once
     */
    public static <T extends AbstractElement<T>> void fade(T element, double target, Runnable done) {
        double from = element.getAlpha();
        Animation.play(element, FADE, FADE_SECONDS, (faded, progress) -> {
            faded.setAlpha(from + (target - from) * progress);
            if (progress >= 1 && done != null) {
                done.run();
            }
        });
    }

    /**
     * Lets an element that has just appeared come into its place.
     *
     * @param from where it comes from, relative to its place
     */
    public static <T extends AbstractElement<T>> void slide(T element, V3 from) {
        element.setPos(from);
        Animation.play(element, SLIDE, FADE_SECONDS, (slid, progress) -> slid.setPos(from.multiply(1 - progress)));
    }

    /**
     * The keys of a control side by side: a key of the keyboard on its cap, a mouse button as its picture alone.
     */
    private static HorizontalLayout keys(ArenaPayload.Control control) {
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(ROW_GAP)
                .setChildOrigin(Relative.CENTER);
        for (String key : control.getKeys()) {
            boolean typed = key.startsWith(ArenaPayload.KEY_CODE) || key.startsWith(ArenaPayload.KEY_BIND);
            layout.addChild(typed ? cap("[" + keyName(key) + "]") : picture(localize(key)));
        }
        return layout;
    }

    /**
     * The keys of a control and what they do, right after them.
     *
     * @param room the width of the whole line, longer words go on below
     */
    static HorizontalLayout control(ArenaPayload.Control control, double room) {
        HorizontalLayout keys = keys(control);
        Text label = new Text();
        HorizontalLayout line = action(keys, label);
        label.setAutoSkip(room - line.getSizeX());
        label.setValue(localize(control.getText()));
        return line;
    }

    /**
     * A key of the keyboard and what it does. The key is fixed, the player cannot change it.
     *
     * @param label the words, the caller sets their value
     */
    public static HorizontalLayout keyHint(int code, Text label) {
        return action(keys(new ArenaPayload.Control(Collections.singletonList(ArenaPayload.KEY_CODE + code), "")),
                label);
    }

    private static HorizontalLayout action(HorizontalLayout keys, Text label) {
        Text dash = new Text()
                .setColor(label.getColor());
        dash.setValue("-");
        HorizontalLayout line = new HorizontalLayout()
                .setSpacing(KEY_GAP)
                .setChildOrigin(Relative.CENTER);
        line.addChild(keys, dash, label);
        return line;
    }

    private static String keyName(String key) {
        if (key.startsWith(ArenaPayload.KEY_CODE)) {
            return Enginex.getGameSettings()
                    .getKeyDisplayString(Integer.parseInt(key.substring(ArenaPayload.KEY_CODE.length())));
        }
        if (key.startsWith(ArenaPayload.KEY_BIND)) {
            return KeyBind.getDisplayString(key.substring(ArenaPayload.KEY_BIND.length()));
        }
        return localize(key);
    }

    /**
     * A picture of the font in its own colors, as high as a cap.
     */
    private static Container picture(String glyph) {
        Text text = centered();
        text.setValue(glyph);
        return new Container()
                .setSize(new V3(even(text.getSizeX()), KEY_HEIGHT))
                .addChild(text);
    }

    private static CarvedRectangle cap(String name) {
        Text text = centered()
                .setColor(CAP_TEXT);
        text.setValue(name);
        double width = Math.max(KEY_HEIGHT, even(text.getSizeX() + KEY_PADDING * 2));
        CarvedRectangle cap = plate(width, KEY_HEIGHT, SMALL_CARVE, CAP_COLOR);
        cap.setOutline(CAP_OUTLINE);
        cap.setOutlineColor(CAP_EDGE);
        cap.addChild(text);
        return cap;
    }

}
