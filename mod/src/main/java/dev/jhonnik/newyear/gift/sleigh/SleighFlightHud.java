package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.Locale;

final class SleighFlightHud extends Container {

    /** Wide enough for the key hints of every phase in one row. */
    private static final double WIDTH = 520;
    private static final double INSET = 14;
    private static final double CONTENT = WIDTH - INSET * 2;
    private static final double BOTTOM_OFFSET = -116;

    private static final double PHASE_SCALE = 1.3;
    private static final double HEADER_GAP = 12;
    private static final double LINE_GAP = 4;
    private static final double RULE_GAP = 8;
    private static final double BLOCK_GAP = 10;
    private static final double TIMING_HEIGHT = 22;
    private static final double KEYS_HEIGHT = 24;
    private static final double KEY_LABEL_GAP = 6;
    private static final double KEY_GROUP_GAP = 14;
    private static final double FUEL_WIDTH = 24;
    private static final double FUEL_BORDER = 2;
    static final String FUEL_ICON = "\ue3bb";
    private static final double ROW_GAP = 8;

    private final CarvedRectangle background = new CarvedRectangle()
            .setCarveSize(4)
            .setColor(NewYearMenuTheme.PANEL.alpha(0.92))
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .setInteractive(false);

    private final Text phase = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(PHASE_SCALE)
            .setColor(NewYearMenuTheme.TITLE)
            .setInteractive(false);

    private final Text gift = new Text()
            .setColor(NewYearMenuTheme.MUTED)
            .setInteractive(false);

    private final Rectangle rule = new Rectangle()
            .setSize(new V3(CONTENT, 2))
            .setColor(NewYearMenuTheme.BORDER)
            .setInteractive(false);

    private final Text instruction = new Text()
            .setClientAutoSkip(CONTENT / 2)
            .setInteractive(false);

    private final Text flightBonus = new Text()
            .setClientAutoSkip(CONTENT / 2)
            .setColor(AbstractMenu.SUCCESS_HOVER)
            .setInteractive(false);

    private final Container timing = new Container()
            .setSize(new V3(CONTENT, TIMING_HEIGHT))
            .setInteractive(false);
    private final CarvedRectangle track = new CarvedRectangle()
            .setSize(new V3(CONTENT, TIMING_HEIGHT - 8))
            .setPos(new V3(0, 4))
            .setCarveSize(2)
            .setColor(Palette.BLACK_62)
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .setInteractive(false);
    private final Rectangle zone = new Rectangle()
            .setColor(AbstractMenu.SUCCESS)
            .setInteractive(false);
    private final Rectangle pointer = new Rectangle()
            .setSize(new V3(4, TIMING_HEIGHT))
            .setColor(Palette.WHITE)
            .setInteractive(false);

    private final CarvedRectangle fuelGauge = new CarvedRectangle()
            .setOriginAndAlign(Relative.BOTTOM)
            .setPos(new V3(WIDTH / 2 + ROW_GAP + FUEL_WIDTH / 2, BOTTOM_OFFSET))
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.CARD)
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .setOutline(FUEL_BORDER)
            .setInteractive(true)
            .setEnabled(false);
    private final Rectangle fuelFill = new Rectangle()
            .setInteractive(false);
    private String fuelTooltip;

    private final KeyHint drop = new KeyHint("SPACE", NewYearI18n.SLEIGH_DROP_CONTROL);
    private final KeyHint back = new KeyHint("R", NewYearI18n.SLEIGH_RETURN_CONTROL);

    /** What the current layout was made for; a change of any of it lays the HUD out again. */
    private String layoutKey;
    private String error = "";
    private long errorUntil;

    SleighFlightHud() {
        setOriginAndAlign(Relative.BOTTOM);
        setPos(new V3(0, BOTTOM_OFFSET));
        setInteractive(false);
        setEnabled(false);

        timing.addChild(track, zone, pointer);

        fuelGauge.addChild(
                fuelFill,
                new Text(FUEL_ICON).setOriginAndAlign(Relative.TOP).setPos(new V3(0, 5))
                        .setShadow(true).setInteractive(false)
        );

        addChild(background, phase, gift, rule, instruction, flightBonus, timing, drop.group, back.group);
    }

    /** A key cap with what the key does next to it. */
    private static final class KeyHint {

        private final HorizontalLayout group = new HorizontalLayout()
                .setSpacing(KEY_LABEL_GAP)
                .setOrigin(Relative.TOP_LEFT)
                .setChildOrigin(Relative.CENTER)
                .setInteractive(false);
        private final double capWidth;
        private final Text label;

        private KeyHint(String key, String action) {
            Text text = new Text(key).setOriginAndAlign(Relative.CENTER).setInteractive(false);
            capWidth = Math.max(24, Math.ceil(text.getSizeX() / 2) * 2 + 12);
            CarvedRectangle cap = new CarvedRectangle()
                    .setSize(new V3(capWidth, KEYS_HEIGHT))
                    .setCarveSize(2)
                    .setColor(NewYearMenuTheme.CARD)
                    .setOutlineColor(NewYearMenuTheme.BORDER)
                    .setInteractive(false)
                    .addChild(text);
            label = new Text(action).setInteractive(false);
            group.addChild(cap, label);
        }

        private double width() {
            return capWidth + KEY_LABEL_GAP + label.getSizeX();
        }
    }

    /**
     * Sets the text at its own scale and wraps it by its real width: the Five font and a scale above one are
     * measured wrong by the automatic wrap.
     */
    private static void wrapScaled(Text text, String value, double width, double scale) {
        String localized = TextUtil.getLocalizedText(value == null ? "" : value);
        text.setValue(localized);
        if (text.getSizeX() * scale <= width) {
            return;
        }
        StringBuilder lines = new StringBuilder();
        String line = "";
        for (String word : localized.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            text.setValue(candidate);
            if (!line.isEmpty() && text.getSizeX() * scale > width) {
                lines.append(line).append('\n');
                line = word;
            } else {
                line = candidate;
            }
        }
        text.setValue(lines + line);
    }

    /**
     * Lays the HUD out from the top: the phase with the gift beside it, or under it when both do not fit, the rule,
     * the instruction and the flight bonus, which wrap, the timing bar while the window is open, and the key hints:
     * the drop at the left edge, the return at the right one.
     */
    private void layout(String phaseText, String giftText, String instructionText, String bonusText,
                        boolean withTiming) {
        double y = INSET;

        wrapScaled(phase, phaseText, CONTENT, PHASE_SCALE);
        phase.setPos(new V3(INSET, y));
        double phaseHeight = phase.getSizeY() * PHASE_SCALE;
        double phaseWidth = phase.getSizeX() * PHASE_SCALE;

        gift.setEnabled(!giftText.isEmpty());
        gift.setClientAutoSkip(-1);
        gift.setValue(giftText);
        if (giftText.isEmpty()) {
            y += phaseHeight;
        } else if (phaseWidth + HEADER_GAP + gift.getSizeX() <= CONTENT) {
            double rowHeight = Math.max(phaseHeight, gift.getSizeY());
            gift.setOrigin(Relative.TOP_RIGHT);
            gift.setPos(new V3(WIDTH - INSET, y + (rowHeight - gift.getSizeY()) / 2));
            phase.setPos(new V3(INSET, y + (rowHeight - phaseHeight) / 2));
            y += rowHeight;
        } else {
            y += phaseHeight + LINE_GAP;
            gift.setClientAutoSkip(CONTENT / 2);
            gift.setOrigin(Relative.TOP_LEFT);
            gift.setPos(new V3(INSET, y));
            y += gift.getSizeY();
        }

        y += RULE_GAP;
        rule.setPos(new V3(INSET, y));
        y += 2 + RULE_GAP;

        instruction.setValue(instructionText);
        instruction.setPos(new V3(INSET, y));
        y += instruction.getSizeY();

        flightBonus.setEnabled(!bonusText.isEmpty());
        if (!bonusText.isEmpty()) {
            flightBonus.setValue(bonusText);
            y += LINE_GAP;
            flightBonus.setPos(new V3(INSET, y));
            y += flightBonus.getSizeY();
        }
        y += BLOCK_GAP;

        // The fuel gauge stands beside the panel without the timing bar.
        double timingHeight = withTiming ? TIMING_HEIGHT + ROW_GAP : 0;
        timing.setEnabled(withTiming);
        if (withTiming) {
            timing.setPos(new V3(INSET, y));
            y += timingHeight;
        }

        y += layoutKeys(y);
        y += INSET;

        y = Math.ceil(y / 2) * 2;
        setSize(new V3(WIDTH, y));
        background.setSize(new V3(WIDTH, y));
        fuelGauge.setSize(new V3(FUEL_WIDTH, y - timingHeight));
    }

    /**
     * Places the drop key at the left edge and the return key at the right one, and returns the height they take.
     * When both do not fit in one row the return goes to a second one, still at the right edge.
     */
    private double layoutKeys(double top) {
        drop.group.setPos(new V3(INSET, top));
        boolean oneRow = drop.width() + KEY_GROUP_GAP + back.width() <= CONTENT;
        double backY = oneRow ? top : top + KEYS_HEIGHT + ROW_GAP;
        back.group.setPos(new V3(INSET + CONTENT - back.width(), backY));
        return backY - top + KEYS_HEIGHT;
    }

    CarvedRectangle getFuelGauge() {
        return fuelGauge;
    }

    void setFlightVisible(boolean visible) {
        setEnabled(visible);
        fuelGauge.setEnabled(visible);
    }

    void showError(String message) {
        error = message;
        errorUntil = System.nanoTime() + 5_000_000_000L;
    }

    void update(SleighPayload.View view, long elapsed, boolean submitted) {
        boolean window = view.isWindow() && !submitted;

        String phaseText = view.isReturning() ? NewYearI18n.SLEIGH_RETURNING
                : submitted ? NewYearI18n.SLEIGH_GIFT_DROPPED
                : window ? NewYearI18n.SLEIGH_GIFT_DELIVERY : NewYearI18n.SLEIGH_IN_FLIGHT;
        String giftText = view.isReturning() || view.getGiftName() == null ? "" : TextUtil.getLocalizedText(view.getGiftName());

        // instruction, server message or error
        boolean hasError = System.nanoTime() < errorUntil;
        String message = hasError ? error : view.getMessage();
        String line = view.isReturning() ? NewYearI18n.SLEIGH_AWAIT_LANDING
                : submitted ? NewYearI18n.SLEIGH_AWAIT_DELIVERY_RESULT
                : window ? NewYearI18n.SLEIGH_PRESS_SPACE
                : NewYearI18n.SLEIGH_AUTOPILOT;
        if (hasError || (!window && message != null && !message.isEmpty())) {
            line = message;
        }
        String instructionText = TextUtil.getLocalizedText(line);
        String bonusText = view.getFlightBonus() > 0 && !view.isReturning()
                ? TextUtil.getLocalizedText(SimulatorI18n.of(NewYearI18n.SLEIGH_FLIGHT_BONUS, Math.round(view.getFlightBonus() * 100)))
                : "";

        String key = phaseText + '\u0000' + giftText + '\u0000' + instructionText + '\u0000' + bonusText
                + '\u0000' + window;
        if (!key.equals(layoutKey)) {
            layoutKey = key;
            layout(phaseText, giftText, instructionText, bonusText, window);
        }

        phase.setColor(window ? AbstractMenu.SUCCESS_HOVER : NewYearMenuTheme.TITLE);
        background.setOutlineColor(window ? AbstractMenu.SUCCESS : NewYearMenuTheme.BORDER);
        instruction.setColor(hasError ? AbstractMenu.DANGER_HOVER : Palette.WHITE);

        // drop timing bar
        if (window) {
            double progress = Math.max(0, Math.min(1, elapsed / (double) Math.max(1, view.getDurationMillis())));
            zone.setPos(new V3(CONTENT * (view.getTargetCenter() - view.getTargetWidth() / 2), 6));
            zone.setSize(new V3(CONTENT * view.getTargetWidth(), TIMING_HEIGHT - 12));
            pointer.setPos(new V3((CONTENT - 4) * progress, 0));
            boolean inside = Math.abs(progress - view.getTargetCenter()) <= view.getTargetWidth() / 2;
            pointer.setColor(inside ? AbstractMenu.SUCCESS_HOVER : Palette.WHITE);
        }

        updateFuel(view, elapsed);

        // keys: available are white, unavailable are muted
        drop.label.setColor(window ? Palette.WHITE : AbstractMenu.TEXT_HOVER);
        back.label.setColor(view.isReturning() ? NewYearMenuTheme.MUTED : Palette.WHITE);
    }

    private void updateFuel(SleighPayload.View view, long elapsed) {
        long sinceSnapshot = Math.max(0, elapsed - view.getElapsedMillis());
        long remainingLeg = Math.max(0, view.getDurationMillis() - view.getElapsedMillis());
        double currentFuel = Math.max(0, view.getFuel() - Math.min(sinceSnapshot, remainingLeg) * view.getFuelPerMillis());
        double fraction = view.getCapacity() <= 0 ? 0 : Math.max(0, Math.min(1, currentFuel / view.getCapacity()));
        double fill = view.isUnlimitedFuel() ? 1 : fraction;
        fuelFill.setEnabled(fill > 0);
        double fillHeight = (fuelGauge.getSizeY() - FUEL_BORDER * 2) * fill;
        fuelFill.setSize(new V3(FUEL_WIDTH - FUEL_BORDER * 2, fillHeight));
        fuelFill.setPos(new V3(FUEL_BORDER, fuelGauge.getSizeY() - FUEL_BORDER - fillHeight));
        fuelFill.setColor(view.isUnlimitedFuel() ? Palette.PURPLE_LIGHT
                : Palette.RED.lerpRGB(Palette.YELLOW, Math.min(1, fraction * 2))
                        .lerpRGB(Palette.GREEN, Math.max(0, fraction * 2 - 1)));

        if (fuelGauge.isHover()) {
            String tooltip = view.isUnlimitedFuel() ? NewYearI18n.SLEIGH_UNLIMITED_FUEL
                    : SimulatorI18n.of(NewYearI18n.SLEIGH_FUEL_CAPACITY,
                            String.format(Locale.ROOT, "%.1f", currentFuel),
                            String.format(Locale.ROOT, "%.0f", view.getCapacity()));
            if (!tooltip.equals(fuelTooltip)) {
                fuelTooltip = tooltip;
                fuelGauge.setTooltip(tooltip);
            }
        }
    }

}
