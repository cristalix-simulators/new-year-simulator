package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The window with the results in the middle of the screen. The own place is what stands out, the winner is under it;
 * then the best players and the time until the way back. A victory is gold. An ending that concerns everybody, such
 * as a victory over the boss, is a line above the place.
 */
final class ResultsHud {

    private static final double WIDTH = 520;
    private static final double CONTENT_WIDTH = WIDTH - ArenaElements.INSET * 2;
    private static final double PLACE_SCALE = 3;
    private static final double LINE = 16;
    /**
     * The three first places and the own row of a player who is not among them.
     */
    private static final int ROWS = 4;

    private final HudAnchor root = new HudAnchor(Relative.CENTER, 0, 0);
    private final Text title = ArenaElements.caption()
            .setOriginAndAlign(Relative.CENTER);
    private final Container titleLine = new Container()
            .setSize(new V3(CONTENT_WIDTH, LINE))
            .addChild(title);
    private final Text place = ArenaElements.caption()
            .setScale(PLACE_SCALE)
            .setOriginAndAlign(Relative.CENTER);
    private final Text summary = ArenaElements.centered()
            .setColor(AbstractMenu.TEXT_HOVER);
    private final Text spectator = ArenaElements.centered()
            .setColor(AbstractMenu.TEXT_HOVER);
    /**
     * Stands over the values of the rows, as far from the edge as they are.
     */
    private final Text valueTitle = ArenaElements.caption()
            .setColor(AbstractMenu.TEXT_HOVER)
            .setOriginAndAlign(Relative.RIGHT)
            .setPos(new V3(-StandingRow.PADDING, 0));
    private final StandingRow[] rows = new StandingRow[ROWS];
    private final CountdownBar back = new CountdownBar(CONTENT_WIDTH);

    void init() {
        VerticalLayout list = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP)
                .setChildOrigin(Relative.TOP_LEFT);
        list.addChild(new Container()
                .setSize(new V3(CONTENT_WIDTH, LINE))
                .addChild(valueTitle));
        for (int index = 0; index < ROWS; index++) {
            rows[index] = new StandingRow(CONTENT_WIDTH);
            list.addChild(rows[index].getElement());
        }
        VerticalLayout window = new VerticalLayout()
                .setSpacing(ArenaElements.GAP)
                .setChildOrigin(Relative.TOP);
        window.addChild(titleLine, place, summary, spectator, list, back.getElement());
        root.addChild(ArenaPlate.around(window, ArenaElements.INSET).setOriginAndAlign(Relative.CENTER));
        root.attach();
    }

    void show(ArenaPayload.Results results) {
        String ending = ArenaElements.localize(results.getTitle());
        titleLine.setEnabled(!ending.isEmpty());
        if (!ending.isEmpty()) {
            title.setValue(ending);
            title.setColor(results.isVictory() ? Palette.YELLOW_LIGHT : AbstractMenu.ACCENT_HOVER);
        }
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
        String winner = ArenaElements.localize(results.getSummary());
        summary.setEnabled(!winner.isEmpty());
        ArenaElements.fit(summary, winner, CONTENT_WIDTH);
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
