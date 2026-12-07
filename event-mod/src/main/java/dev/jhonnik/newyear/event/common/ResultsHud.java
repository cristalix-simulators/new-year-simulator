package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The window with the results in the middle of the screen: how it ended, the own place, the best players and the time
 * until the way back. A victory is gold.
 */
final class ResultsHud {

    private static final double WIDTH = 520;
    private static final double CONTENT_WIDTH = WIDTH - ArenaElements.INSET * 2;
    private static final double HEADER_HEIGHT = 56;
    private static final double TITLE_SCALE = 2;
    private static final double TITLE_PADDING = 12;
    private static final double PLACE_SCALE = 3;
    private static final double LIST_WIDTH = CONTENT_WIDTH - ArenaElements.CARD_INSET * 2;
    private static final double CAPTION_HEIGHT = 16;
    private static final int ROWS = 5;

    private final HudAnchor root = new HudAnchor(Relative.CENTER, 0, 0);
    private final CarvedRectangle header = ArenaElements.plate(CONTENT_WIDTH, HEADER_HEIGHT, ArenaElements.CARVE,
            AbstractMenu.SURFACE_DIM);
    private final Text title = ArenaElements.caption()
            .setScale(TITLE_SCALE)
            .setOriginAndAlign(Relative.CENTER);
    private final Text summary = ArenaElements.centered()
            .setColor(AbstractMenu.TEXT_HOVER);
    private final Text place = ArenaElements.caption()
            .setScale(PLACE_SCALE)
            .setOriginAndAlign(Relative.CENTER);
    private final Text spectator = ArenaElements.centered()
            .setColor(AbstractMenu.TEXT_HOVER);
    private final Text valueTitle = ArenaElements.caption()
            .setColor(AbstractMenu.TEXT_MUTED)
            .setOriginAndAlign(Relative.RIGHT);
    private final StandingRow[] rows = new StandingRow[ROWS];
    private final CountdownBar back = new CountdownBar(CONTENT_WIDTH);

    void init() {
        header.addChild(title);
        VerticalLayout list = ArenaElements.card();
        list.addChild(new Container()
                .setSize(new V3(LIST_WIDTH, CAPTION_HEIGHT))
                .addChild(valueTitle));
        for (int index = 0; index < ROWS; index++) {
            rows[index] = new StandingRow(LIST_WIDTH);
            list.addChild(rows[index].getElement());
        }
        VerticalLayout window = new VerticalLayout()
                .setInset(ArenaElements.INSET)
                .setSpacing(ArenaElements.GAP)
                .setOriginAndAlign(Relative.CENTER);
        window.setCarveSize(ArenaElements.WINDOW_CARVE);
        window.setColor(AbstractMenu.BACKGROUND_COLOR);
        window.addChild(header, summary, place, spectator, list, back.getElement());
        root.addChild(window);
        root.attach();
    }

    void show(ArenaPayload.Results results) {
        ArenaElements.fit(title, ArenaElements.localize(results.getTitle()),
                (CONTENT_WIDTH - TITLE_PADDING * 2) / TITLE_SCALE);
        header.setSize(new V3(CONTENT_WIDTH, Math.max(HEADER_HEIGHT,
                ArenaElements.even(title.getSizeY() * TITLE_SCALE + TITLE_PADDING * 2))));
        title.setColor(results.isVictory() ? Palette.YELLOW_LIGHT : AbstractMenu.ACCENT_HOVER);
        ArenaElements.fit(summary, ArenaElements.localize(results.getSummary()), CONTENT_WIDTH);
        boolean played = results.getPlace() > 0;
        place.setEnabled(played);
        spectator.setEnabled(!played);
        if (played) {
            place.setValue(ArenaElements.localize(
                    SimulatorI18n.of(NewYearI18n.ARENA_RESULTS_PLACE, results.getPlace())));
            place.setColor(results.getPlace() == 1 ? Palette.YELLOW_LIGHT : AbstractMenu.TEXT_PRIMARY);
        } else {
            ArenaElements.fit(spectator, ArenaElements.localize(NewYearI18n.ARENA_RESULTS_SPECTATOR), CONTENT_WIDTH);
        }
        valueTitle.setValue(ArenaElements.localize(results.getValueTitle()));
        for (int index = 0; index < ROWS; index++) {
            rows[index].render(index < results.getRows().size() ? results.getRows().get(index) : null, false);
        }
        root.setShown(true);
    }

    void tick(long millisLeft, long millisTotal) {
        back.render(ArenaElements.localize(
                        SimulatorI18n.of(NewYearI18n.ARENA_RESULTS_RETURN, (millisLeft + 999) / 1000)),
                millisTotal <= 0 ? 0 : millisLeft / (double) millisTotal);
    }

}
