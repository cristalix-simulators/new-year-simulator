package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

/**
 * The column in the top right corner: the best players with the own numbers under them, and under that the feed of what
 * happens in the game. One column, so nothing in it covers anything else.
 */
final class StandingsHud {

    private static final double WIDTH = 260;
    private static final double CONTENT_WIDTH = WIDTH - ArenaElements.PLATE_INSET * 2;
    private static final double LINE_HEIGHT = 16;
    private static final double FEED_WIDTH = 320;
    private static final double FEED_SLIDE = 40;
    private static final int ROWS = 5;
    private static final int STATS = 2;
    private static final int FEED = 3;
    private static final long FEED_MILLIS = 6000;

    private final HudAnchor root = new HudAnchor(Relative.TOP_RIGHT, -ArenaElements.MARGIN, ArenaElements.MARGIN);
    private final TitleElement title = AbstractMenu.getTitleElement("", CONTENT_WIDTH);
    private final StandingRow[] rows = new StandingRow[ROWS];
    private final Container[] statSlots = new Container[STATS];
    private final Text[] stats = new Text[STATS];
    private final NoticeColumn feed = new NoticeColumn(FEED, FEED_WIDTH, Relative.TOP_RIGHT,
            new V3(FEED_SLIDE, 0));

    void init() {
        VerticalLayout card = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP)
                .setChildOrigin(Relative.TOP_LEFT);
        card.addChild(title);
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
        column.addChild(ArenaPlate.around(card, ArenaElements.PLATE_INSET), feed.getElement());
        root.addChild(column);
        root.avoidSocials();
        root.attach();
    }

    void render(List<ArenaPayload.Row> standings, List<String> own) {
        title.setTitle(NewYearI18n.ARENA_HUD_STANDINGS);
        for (int index = 0; index < ROWS; index++) {
            rows[index].render(index < standings.size() ? standings.get(index) : null, true);
        }
        for (int index = 0; index < STATS; index++) {
            boolean present = index < own.size();
            statSlots[index].setEnabled(present);
            if (present) {
                ArenaElements.fit(stats[index], ArenaElements.localize(own.get(index)), CONTENT_WIDTH);
                statSlots[index].setSize(new V3(CONTENT_WIDTH,
                        Math.max(LINE_HEIGHT, ArenaElements.even(stats[index].getSizeY()))));
            }
        }
    }

    /**
     * @param text  already translated
     * @param style one of the styles of {@link ArenaPayload}
     */
    void post(String text, String style) {
        feed.post(text, style, FEED_MILLIS);
    }

    void tick() {
        feed.tick();
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}
