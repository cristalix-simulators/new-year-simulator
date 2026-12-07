package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The top of the screen in the hydra fight, under the clock: a card with the name of the hydra, its health cut into the
 * phases and the phase it is in. Under the card is what protects the hydra now or what to do about it.
 */
final class FrostHydraBossHud {

    private static final double TOP = 52;
    private static final double WIDTH = 480;
    private static final double HEIGHT = 70;
    private static final double PADDING = 12;
    private static final double NAME_Y = 8;
    private static final double BAR_Y = 28;
    private static final double BAR_HEIGHT = 16;
    private static final double PHASE_Y = 48;
    private static final double BAR_WIDTH = WIDTH - PADDING * 2;
    private static final double MARK_WIDTH = 2;
    private static final double STATUS_Y = HEIGHT + ArenaElements.ROW_GAP;
    private static final double STATUS_HEIGHT = 26;
    private static final double STATUS_PADDING = 12;
    private static final double CHARGE_WIDTH = 240;
    private static final double CHARGE_Y = STATUS_Y + STATUS_HEIGHT + ArenaElements.ROW_GAP;
    private static final Color[] PHASE_COLORS = {AbstractMenu.ACCENT, Palette.PURPLE_LIGHT, AbstractMenu.DANGER};
    /**
     * How fast the bar slides to a new value, a second.
     */
    private static final double SLIDE_RATE = 8;

    private final HudAnchor root = new HudAnchor(Relative.TOP, 0, TOP);
    private final Text name = ArenaElements.caption()
            .setPos(new V3(PADDING, NAME_Y));
    private final Text percent = ArenaElements.caption()
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-PADDING, NAME_Y));
    private final ProgressBar health = ArenaElements.bar(BAR_WIDTH, AbstractMenu.ACCENT);
    private final Rectangle secondMark = mark();
    private final Rectangle thirdMark = mark();
    private final Text phaseText = new Text()
            .setPos(new V3(PADDING, PHASE_Y));
    private final CarvedRectangle statusPlate =
            ArenaElements.plate(0, STATUS_HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
    private final Text status = ArenaElements.centered();
    private final ProgressBar charge = ArenaElements.bar(CHARGE_WIDTH, AbstractMenu.DANGER);

    private boolean shown;
    /**
     * Whether the bar has just come up: it shows the health at once instead of sliding to it.
     */
    private boolean fresh;
    private double target;
    private double drawn;

    /**
     * Puts the elements on the screen, hidden until a fight starts.
     */
    void init() {
        health.setSize(new V3(BAR_WIDTH, BAR_HEIGHT));
        health.setPos(new V3(PADDING, BAR_Y));
        CarvedRectangle card = ArenaElements.plate(WIDTH, HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
        card.addChild(name, percent, health, secondMark, thirdMark, phaseText);
        card.setOriginAndAlign(Relative.TOP);
        statusPlate.setOriginAndAlign(Relative.TOP);
        statusPlate.setPos(new V3(0, STATUS_Y));
        statusPlate.addChild(status);
        charge.setOriginAndAlign(Relative.TOP);
        charge.setPos(new V3(0, CHARGE_Y));
        root.addChild(card, statusPlate, charge);
        root.attach();
    }

    private static Rectangle mark() {
        Rectangle mark = new Rectangle();
        mark.setSize(new V3(MARK_WIDTH, BAR_HEIGHT));
        mark.setColor(AbstractMenu.TEXT_HOVER);
        return mark;
    }

    void setVisible(boolean visible) {
        if (visible != shown) {
            shown = visible;
            fresh = visible;
            root.setShown(visible);
        }
    }

    /**
     * @param part       the health left, 0 to 1
     * @param statusText what protects the hydra or what to do, empty for nothing
     * @param charged    how much of the gathered attack is broken off, 0 to 1, negative when nothing is gathered
     */
    void render(String title, String phaseName, double part, int phase, double secondPhase, double thirdPhase,
                String statusText, Color statusColor, double charged) {
        Color color = PHASE_COLORS[Math.max(0, Math.min(PHASE_COLORS.length - 1, phase - 1))];
        name.setValue(title);
        percent.setValue((int) Math.ceil(part * 100) + "%");
        phaseText.setValue(phaseName);
        phaseText.setColor(AbstractMenu.TEXT_HOVER);
        health.getBar().setColor(color);
        target = Math.max(0, Math.min(1, part));
        if (fresh) {
            fresh = false;
            drawn = target;
        }
        secondMark.setPos(markPosition(secondPhase));
        thirdMark.setPos(markPosition(thirdPhase));

        boolean told = !statusText.isEmpty();
        statusPlate.setEnabled(told);
        if (told) {
            status.setValue(statusText);
            status.setColor(statusColor);
            statusPlate.setSize(new V3(ArenaElements.even(status.getSizeX() + STATUS_PADDING * 2), STATUS_HEIGHT));
        }
        charge.setEnabled(charged >= 0);
        if (charged >= 0) {
            charge.setProgressInstant(Math.min(1, charged));
        }
    }

    private static V3 markPosition(double share) {
        return new V3(PADDING + ArenaElements.even(BAR_WIDTH * share) - MARK_WIDTH / 2, BAR_Y);
    }

    /**
     * Where the lowest part of what is shown ends, from the top of the screen: the card, the status line and the bar
     * of the attack that is broken off, as far as they are there. Whatever is hung under the HUD of the hydra starts
     * here.
     */
    double bottom() {
        if (!shown) {
            return 0;
        }
        if (charge.isEnabled()) {
            return TOP + CHARGE_Y + ArenaElements.BAR_HEIGHT;
        }
        return TOP + (statusPlate.isEnabled() ? STATUS_Y + STATUS_HEIGHT : HEIGHT);
    }

    /**
     * Every frame: the bar slides to the health.
     */
    void frame(double seconds) {
        drawn += (target - drawn) * Math.min(1, seconds * SLIDE_RATE);
        health.setProgressInstant(drawn);
    }

}
