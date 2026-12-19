package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.resource.ResourceLocation;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.mask.ScissorMask;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The top of the screen in the hydra fight, under the clock: a card with the head of the hydra over it, its name, its
 * health cut into the phases and the phase it is in. Under the card is what protects the hydra now or what to do about
 * it, on a plain dark strip. The rest is drawn with the textures of the hydra, one pixel of a texture is two units.
 */
final class FrostHydraBossHud {

    private static final String TEXTURES = SimulatorTexture.BASE + "hydra/";
    private static final ResourceLocation CARD = texture("boss_card");
    private static final ResourceLocation HEAD = texture("boss_head");
    private static final ResourceLocation BAR_TRACK = texture("boss_bar_track");
    private static final ResourceLocation[] BAR_FILLS = {
            texture("boss_bar_fill_1"), texture("boss_bar_fill_2"), texture("boss_bar_fill_3")
    };
    private static final ResourceLocation CHARGE_TRACK = texture("boss_charge_track");
    private static final ResourceLocation CHARGE_FILL = texture("boss_charge_fill");

    private static final double WIDTH = 480;
    private static final double HEIGHT = 70;
    private static final double HEAD_WIDTH = 64;
    private static final double HEAD_HEIGHT = 48;
    /**
     * How far the head stands out over the top of the card.
     */
    private static final double HEAD_OVERHANG = 28;
    /**
     * The head stands under the clock, the card under the head.
     */
    private static final double TOP = ArenaElements.CLOCK_BOTTOM + ArenaElements.ROW_GAP + HEAD_OVERHANG;
    private static final double PADDING = 12;
    /**
     * The lines of text keep clear of the ornaments in the corners of the card.
     */
    private static final double TEXT_INSET = 32;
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
    private static final double CHARGE_HEIGHT = 12;
    private static final double CHARGE_Y = STATUS_Y + STATUS_HEIGHT + ArenaElements.ROW_GAP;
    /**
     * How fast the bar slides to a new value, a second.
     */
    private static final double SLIDE_RATE = 8;

    private final HudAnchor root = new HudAnchor(Relative.TOP, 0, TOP);
    private final Text name = ArenaElements.caption()
            .setPos(new V3(TEXT_INSET, NAME_Y));
    private final Text percent = ArenaElements.caption()
            .setOriginAndAlign(Relative.TOP_RIGHT)
            .setPos(new V3(-TEXT_INSET, NAME_Y));
    private final ScissorMask healthCut = new ScissorMask();
    private final Image healthFill = SimulatorTexture.image(BAR_FILLS[0])
            .setSize(new V3(BAR_WIDTH, BAR_HEIGHT));
    private final Rectangle secondMark = mark();
    private final Rectangle thirdMark = mark();
    private final Text phaseText = new Text()
            .setColor(AbstractMenu.TEXT_HOVER)
            .setPos(new V3(TEXT_INSET, PHASE_Y));
    private final CarvedRectangle statusPlate =
            ArenaElements.plate(0, STATUS_HEIGHT, ArenaElements.SMALL_CARVE, AbstractMenu.SURFACE_DIM);
    private final Text status = ArenaElements.centered();
    private final Container charge = new Container();
    private final ScissorMask chargeCut = new ScissorMask();

    private ResourceLocation fill = BAR_FILLS[0];
    private boolean shown;
    /**
     * Whether the bar has just come up: it shows the health at once instead of sliding to it.
     */
    private boolean fresh;
    private double target;
    private double drawn;

    private static ResourceLocation texture(String name) {
        return SimulatorTexture.register(TEXTURES + name + ".png");
    }

    /**
     * Puts the elements on the screen, hidden until a fight starts.
     */
    void init() {
        Image card = SimulatorTexture.image(CARD)
                .setSize(new V3(WIDTH, HEIGHT))
                .setOriginAndAlign(Relative.TOP);
        Image track = SimulatorTexture.image(BAR_TRACK)
                .setSize(new V3(BAR_WIDTH, BAR_HEIGHT))
                .setPos(new V3(PADDING, BAR_Y));
        healthCut.setPos(new V3(PADDING, BAR_Y));
        healthCut.addChild(healthFill);
        card.addChild(track, healthCut, secondMark, thirdMark, name, percent, phaseText);

        Image head = SimulatorTexture.image(HEAD)
                .setSize(new V3(HEAD_WIDTH, HEAD_HEIGHT))
                .setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, -HEAD_OVERHANG));

        statusPlate.setOriginAndAlign(Relative.TOP);
        statusPlate.setPos(new V3(0, STATUS_Y));
        statusPlate.setOutline(0);
        statusPlate.addChild(status);

        Image chargeTrack = SimulatorTexture.image(CHARGE_TRACK)
                .setSize(new V3(CHARGE_WIDTH, CHARGE_HEIGHT));
        chargeCut.addChild(SimulatorTexture.image(CHARGE_FILL)
                .setSize(new V3(CHARGE_WIDTH, CHARGE_HEIGHT)));
        charge.setSize(new V3(CHARGE_WIDTH, CHARGE_HEIGHT));
        charge.setOriginAndAlign(Relative.TOP);
        charge.setPos(new V3(0, CHARGE_Y));
        charge.addChild(chargeTrack, chargeCut);

        root.addChild(card, head, statusPlate, charge);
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
     * @param statusText what protects the hydra or what to do, with its colors, empty for nothing
     * @param charged    how much of the gathered attack is broken off, 0 to 1, negative when nothing is gathered
     */
    void render(String title, String phaseName, double part, int phase, double secondPhase, double thirdPhase,
                String statusText, double charged) {
        ResourceLocation phaseFill = BAR_FILLS[Math.max(0, Math.min(BAR_FILLS.length - 1, phase - 1))];
        if (phaseFill != fill) {
            fill = phaseFill;
            healthFill.setTexture(phaseFill);
        }
        name.setValue(title);
        percent.setValue((int) Math.ceil(part * 100) + "%");
        phaseText.setValue(phaseName);
        target = Math.max(0, Math.min(1, part));
        if (fresh) {
            fresh = false;
            drawn = target;
            cut(healthCut, BAR_WIDTH, BAR_HEIGHT, drawn);
        }
        secondMark.setPos(markPosition(secondPhase));
        thirdMark.setPos(markPosition(thirdPhase));

        boolean told = !statusText.isEmpty();
        statusPlate.setEnabled(told);
        if (told) {
            status.setValue(statusText);
            double width = ArenaElements.even(status.getSizeX() + STATUS_PADDING * 2);
            statusPlate.setSize(new V3(width, STATUS_HEIGHT));
        }
        charge.setEnabled(charged >= 0);
        if (charged >= 0) {
            cut(chargeCut, CHARGE_WIDTH, CHARGE_HEIGHT, Math.min(1, charged));
        }
    }

    /**
     * Shows the filled part of a bar: the fill keeps its full width and is cut from the right, so its pattern stays.
     */
    private static void cut(ScissorMask mask, double width, double height, double part) {
        double shown = ArenaElements.even(width * part);
        mask.setEnabled(shown > 0);
        mask.setSize(new V3(shown, height));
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
            return TOP + CHARGE_Y + CHARGE_HEIGHT;
        }
        return TOP + (statusPlate.isEnabled() ? STATUS_Y + STATUS_HEIGHT : HEIGHT);
    }

    /**
     * Every frame: the bar slides to the health.
     */
    void frame(double seconds) {
        drawn += (target - drawn) * Math.min(1, seconds * SLIDE_RATE);
        cut(healthCut, BAR_WIDTH, BAR_HEIGHT, drawn);
    }

}
