package dev.jhonnik.newyear.abuse;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The card of the event roulette: who spins on top and under it a reel of events that scrolls smoothly through a frame
 * in its middle and fades toward its ends. Then the won event stays in the frame in gold, the others step back and what
 * the event does appears under the reel.
 */
final class AbuseRollElement extends VerticalLayout {

    // A row is exactly as big as the strips behind the titles, so they cover it whole and are not stretched.
    private static final double WIDTH = 256;
    private static final double ROW_HEIGHT = 32;
    private static final double ROW_STEP = 38;
    /**
     * Rows seen over and under the frame.
     */
    private static final int SIDE = 2;
    /**
     * One row more than is seen, it comes in while another leaves.
     */
    private static final int ROWS = SIDE * 2 + 2;
    private static final double CENTER_Y = SIDE * ROW_STEP;
    private static final double REEL_HEIGHT = CENTER_Y * 2 + ROW_HEIGHT;
    private static final double FRAME_PADDING = 4;
    private static final double FADE_PER_ROW = 0.47;
    private static final double PASSED_ALPHA = 0.4;
    private static final double RESULT_SECONDS = 0.35;
    /**
     * How many events pass before the reel stops.
     */
    private static final int STEPS = 30;
    private static final double TITLE_ROOM = WIDTH - 8;

    private final List<String> titles;
    private final List<String> banners;
    private final int winner;
    private final Row[] rows = new Row[ROWS];
    private final CarvedRectangle frame = new CarvedRectangle()
            .setSize(new V3(WIDTH + FRAME_PADDING * 2, ROW_HEIGHT + FRAME_PADDING * 2))
            .setCarveSize(4)
            .setPos(new V3(-FRAME_PADDING, CENTER_Y - FRAME_PADDING));
    private final Text description = new Text()
            .setAutoSkip(WIDTH)
            .setColor(AbstractMenu.TEXT_HOVER)
            .setOriginAndAlign(Relative.TOP)
            .setEnabled(false);

    /**
     * @param header  already translated
     * @param banners the strips behind the titles in the order of {@code titles}, may be {@code null}
     */
    AbuseRollElement(String header, List<String> titles, List<String> banners, int winner) {
        this.titles = titles;
        this.banners = banners;
        this.winner = winner;

        setInset(14);
        setSpacing(10);
        setCarveSize(4);
        setColor(AbstractMenu.SURFACE_DIM);
        setOriginAndAlign(Relative.TOP);

        Text headerText = new Text()
                .setAutoSkip(WIDTH)
                .setColor(AbstractMenu.TEXT_PRIMARY)
                .setOriginAndAlign(Relative.CENTER);
        headerText.setValue(header);
        Container headerRow = new Container()
                .setSize(new V3(WIDTH, Math.max(16, headerText.getSizeY())))
                .addChild(headerText);

        frame.setColor(AbstractMenu.SURFACE_RAISED);
        frame.setOutlineColor(AbstractMenu.ACCENT_HOVER);
        Container reel = new Container()
                .setSize(new V3(WIDTH, REEL_HEIGHT))
                .addChild(frame);
        for (int index = 0; index < ROWS; index++) {
            rows[index] = new Row();
            reel.addChild(rows[index].element);
        }

        addChild(headerRow, reel, description);
        spin(0, 1);
    }

    /**
     * @param part how much of the time of the roll has passed, 0 to 1
     */
    void update(double part) {
        double left = 1 - Math.max(0, Math.min(1, part));
        // Fast at first and slower and slower toward the stop.
        spin(STEPS * (1 - left * left * left * left), 1);
    }

    /**
     * Stops the reel on the won event.
     *
     * @param text what the event does, {@code null} for nothing
     */
    void showWinner(String text) {
        spin(STEPS, PASSED_ALPHA);
        frame.setOutlineColor(Palette.YELLOW_LIGHT);
        rows[SIDE].title.setColor(Palette.YELLOW_LIGHT);
        if (text != null && !text.isEmpty()) {
            description.setValue(TextUtil.getLocalizedText(text));
            description.setEnabled(true);
            description.setAlpha(0);
            Animation.play(description, "abuseResult", RESULT_SECONDS,
                    (shown, progress) -> shown.setAlpha(progress));
        }
    }

    /**
     * @param position how many events have passed through the frame, the last one of {@link #STEPS} is the winner
     * @param others   what is left of the rows out of the frame
     */
    private void spin(double position, double others) {
        int passed = (int) position;
        double part = position - passed;
        for (int index = 0; index < ROWS; index++) {
            double distance = index - SIDE - part;
            Row row = rows[index];
            double alpha = Math.max(0, 1 - Math.abs(distance) * FADE_PER_ROW);
            boolean seen = alpha > 0 && Math.abs(distance) <= SIDE;
            row.element.setEnabled(seen);
            if (!seen) {
                continue;
            }
            row.show(Math.floorMod(winner - STEPS + passed + index - SIDE, titles.size()));
            row.element.setPos(new V3(0, Math.rint(CENTER_Y + distance * ROW_STEP)));
            row.element.setAlpha(Math.abs(distance) < 0.5 ? alpha : alpha * others);
        }
    }

    /**
     * A row of the reel. Rows are reused while the reel turns, and so are the strips once made.
     */
    private final class Row {

        private final Container element = new Container()
                .setSize(new V3(WIDTH, ROW_HEIGHT));
        private final Container bannerSlot = new Container()
                .setSize(new V3(WIDTH, ROW_HEIGHT));
        /**
         * Darkens the strip, so the title reads over it.
         */
        private final Rectangle shade = new Rectangle()
                .setSize(new V3(WIDTH, ROW_HEIGHT))
                .setColor(Palette.BLACK_62);
        private final Text title = new Text()
                .setColor(AbstractMenu.TEXT_PRIMARY)
                .setOriginAndAlign(Relative.CENTER);
        private final Map<String, Image> images = new HashMap<>();
        private int shown = -1;

        private Row() {
            CarvedRectangle plate = new CarvedRectangle()
                    .setSize(new V3(WIDTH, ROW_HEIGHT))
                    .setCarveSize(2);
            plate.setColor(AbstractMenu.SURFACE_DIVIDER);
            element.addChild(plate, bannerSlot, shade, title);
        }

        private void show(int index) {
            if (shown == index) {
                return;
            }
            shown = index;

            String name = TextUtil.getLocalizedText(titles.get(index));
            title.setFont(Font.MINECRAFT_FIVE);
            title.setValue(name);
            if (title.getSizeX() > TITLE_ROOM) {
                title.setFont(Font.DEFAULT);
                title.setValue(name);
            }

            bannerSlot.clearChildren();
            String banner = banners != null && index < banners.size() ? banners.get(index) : null;
            boolean pictured = banner != null && !banner.trim().isEmpty();
            shade.setEnabled(pictured);
            if (pictured) {
                bannerSlot.addChild(images.computeIfAbsent(banner, path ->
                        SimulatorTexture.image(SimulatorTexture.register(path))
                                .setSize(new V3(WIDTH, ROW_HEIGHT, 1))));
            }
        }

    }

}
