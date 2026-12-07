package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.settings.KeyBind;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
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
    public static final double WINDOW_CARVE = 6;
    public static final double CARVE = 4;
    public static final double SMALL_CARVE = 2;
    /**
     * The distance of a HUD card from the edge of the screen.
     */
    public static final double MARGIN = 10;
    public static final double KEY_HEIGHT = 24;
    public static final double BAR_HEIGHT = 12;
    /**
     * The space inside a card of the HUD.
     */
    public static final double CARD_INSET = 8;
    public static final double FADE_SECONDS = 0.25;

    private static final String FADE = "arena_fade";
    private static final String SLIDE = "arena_slide";
    private static final double KEY_PADDING = 12;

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
     * A card of the HUD that grows with what is put into it, one thing under another.
     */
    public static VerticalLayout card() {
        VerticalLayout card = new VerticalLayout()
                .setInset(CARD_INSET)
                .setSpacing(ROW_GAP)
                .setChildOrigin(Relative.TOP_LEFT);
        card.setCarveSize(CARVE);
        card.setColor(AbstractMenu.SURFACE_DIM);
        return card;
    }

    /**
     * A thin bar with no text on it, the words go next to it.
     */
    public static ProgressBar bar(double width, Color color) {
        ProgressBar bar = new ProgressBar()
                .setSize(new V3(width, BAR_HEIGHT))
                .setCarveSize(SMALL_CARVE)
                .setInset(2);
        bar.setColor(AbstractMenu.SURFACE_DIM);
        bar.getBar().setColor(color);
        bar.setText("");
        return bar;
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
     * Lets an element that has just appeared come into its place from the right.
     */
    public static <T extends AbstractElement<T>> void slide(T element, double distance) {
        element.setPosX(distance);
        Animation.play(element, SLIDE, FADE_SECONDS, (slid, progress) -> slid.setPosX(distance * (1 - progress)));
    }

    /**
     * The keys of a control side by side: a key of the keyboard on a cap, the picture of a mouse button as it is.
     */
    public static HorizontalLayout keys(ArenaPayload.Control control) {
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(ROW_GAP)
                .setChildOrigin(Relative.CENTER);
        for (String key : control.getKeys()) {
            layout.addChild(keyCap(keyName(key)));
        }
        return layout;
    }

    /**
     * A key of the keyboard on a cap with the words next to it. The key is fixed, the player cannot change it.
     *
     * @param label the words, the caller sets their value
     */
    public static HorizontalLayout keyHint(int code, Text label) {
        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(GAP)
                .setChildOrigin(Relative.CENTER);
        layout.addChild(keys(new ArenaPayload.Control(Collections.singletonList(ArenaPayload.KEY_CODE + code), "")),
                label);
        return layout;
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

    private static AbstractElement<?> keyCap(String name) {
        Text text = centered();
        text.setValue(name);
        boolean picture = name.length() == 1 && Character.getType(name.charAt(0)) == Character.PRIVATE_USE;
        double width = Math.max(KEY_HEIGHT, even(text.getSizeX() + KEY_PADDING));
        if (picture) {
            return new Container()
                    .setSize(new V3(width, KEY_HEIGHT))
                    .addChild(text);
        }
        return new CarvedRectangle()
                .setSize(new V3(width, KEY_HEIGHT))
                .setCarveSize(SMALL_CARVE)
                .setColor(AbstractMenu.SURFACE_RAISED)
                .addChild(text);
    }

}
