package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

/**
 * The column in the top right corner: the best players with the own numbers under them, and under that the feed of what
 * happens in the game. One column, so nothing in it covers anything else.
 */
final class StandingsHud {

    private static final double WIDTH = 260;
    private static final double CONTENT_WIDTH = WIDTH - ArenaElements.CARD_INSET * 2;
    private static final double LINE_HEIGHT = 18;
    private static final double FEED_PADDING = 10;
    private static final double FEED_SLIDE = 40;
    private static final int ROWS = 5;
    private static final int STATS = 2;
    private static final int FEED = 3;
    private static final long FEED_MILLIS = 6000;

    /**
     * A message of the feed. It slides in, stays and fades away.
     */
    private static final class Line {

        private final Container slot;
        private final CarvedRectangle plate;
        private final long until = System.currentTimeMillis() + FEED_MILLIS;
        private boolean leaving;

        private Line(String value) {
            Text text = new Text()
                    .setAutoSkip(WIDTH - FEED_PADDING * 2)
                    .setOriginAndAlign(Relative.LEFT)
                    .setPos(new V3(FEED_PADDING, 0));
            text.setValue(value);
            double height = ArenaElements.even(text.getSizeY() + FEED_PADDING);
            plate = ArenaElements.plate(WIDTH, height, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
            plate.addChild(text);
            plate.setAlpha(0);
            slot = new Container()
                    .setSize(new V3(WIDTH, height))
                    .addChild(plate);
        }
    }

    private final HudAnchor root = new HudAnchor(Relative.TOP_RIGHT, -ArenaElements.MARGIN, ArenaElements.MARGIN);
    private final Text title = ArenaElements.caption()
            .setColor(AbstractMenu.ACCENT_HOVER)
            .setOriginAndAlign(Relative.CENTER);
    private final StandingRow[] rows = new StandingRow[ROWS];
    private final Container[] statSlots = new Container[STATS];
    private final Text[] stats = new Text[STATS];
    private final VerticalLayout feed = new VerticalLayout()
            .setSpacing(ArenaElements.ROW_GAP);
    private final List<Line> lines = new ArrayList<>();

    void init() {
        VerticalLayout card = ArenaElements.card();
        card.addChild(new Container()
                .setSize(new V3(CONTENT_WIDTH, LINE_HEIGHT))
                .addChild(title));
        for (int index = 0; index < ROWS; index++) {
            rows[index] = new StandingRow(CONTENT_WIDTH);
            card.addChild(rows[index].getElement());
        }
        for (int index = 0; index < STATS; index++) {
            stats[index] = ArenaElements.centered()
                    .setColor(AbstractMenu.TEXT_HOVER);
            statSlots[index] = new Container()
                    .setSize(new V3(CONTENT_WIDTH, LINE_HEIGHT))
                    .addChild(stats[index])
                    .setEnabled(false);
            card.addChild(statSlots[index]);
        }
        VerticalLayout column = new VerticalLayout()
                .setSpacing(ArenaElements.GAP)
                .setOriginAndAlign(Relative.TOP_RIGHT);
        column.addChild(card, feed);
        root.addChild(column);
        root.avoidSocials();
        root.attach();
    }

    void render(List<ArenaPayload.Row> standings, List<String> own) {
        title.setValue(ArenaElements.localize(NewYearI18n.ARENA_HUD_STANDINGS));
        for (int index = 0; index < ROWS; index++) {
            rows[index].render(index < standings.size() ? standings.get(index) : null, true);
        }
        for (int index = 0; index < STATS; index++) {
            boolean present = index < own.size();
            statSlots[index].setEnabled(present);
            if (present) {
                ArenaElements.fit(stats[index], ArenaElements.localize(own.get(index)), CONTENT_WIDTH);
                statSlots[index].setSize(new V3(CONTENT_WIDTH,
                        Math.max(LINE_HEIGHT, ArenaElements.even(stats[index].getSizeY() + 2))));
            }
        }
    }

    /**
     * @param text already translated
     */
    void post(String text) {
        Line line = new Line(text);
        lines.add(line);
        feed.addChild(line.slot);
        ArenaElements.fade(line.plate, 1, null);
        ArenaElements.slide(line.plate, FEED_SLIDE);
        int staying = 0;
        for (int index = lines.size() - 1; index >= 0; index--) {
            if (!lines.get(index).leaving && ++staying > FEED) {
                leave(lines.get(index));
            }
        }
    }

    void tick() {
        long now = System.currentTimeMillis();
        new ArrayList<>(lines).stream()
                .filter(line -> !line.leaving && line.until <= now)
                .forEach(this::leave);
    }

    private void leave(Line line) {
        line.leaving = true;
        ArenaElements.fade(line.plate, 0, () -> {
            if (lines.remove(line)) {
                feed.removeChild(line.slot);
            }
        });
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}
