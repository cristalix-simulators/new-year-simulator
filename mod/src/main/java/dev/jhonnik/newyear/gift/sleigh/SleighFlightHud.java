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

    private static final double WIDTH = 440;
    private static final double INSET = 12;
    private static final double CONTENT = WIDTH - INSET * 2;
    private static final double BOTTOM_OFFSET = -116;

    private static final double HEADER_Y = 10;
    private static final double RULE_Y = 34;
    private static final double INSTRUCTION_Y = 42;
    private static final double FIRST_ROW_Y = 70;
    private static final double TIMING_HEIGHT = 22;
    private static final double KEYS_HEIGHT = 24;
    private static final double FUEL_WIDTH = 24;
    private static final double FUEL_BORDER = 1;
    static final String FUEL_ICON = "\ue3bb";
    private static final double ROW_GAP = 8;

    private final CarvedRectangle background = new CarvedRectangle()
            .setCarveSize(2)
            .setColor(NewYearMenuTheme.PANEL.alpha(0.92))
            .setOutlineColor(NewYearMenuTheme.BORDER)
            .setInteractive(false);

    private final Text phase = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setColor(NewYearMenuTheme.TITLE)
            .setPos(new V3(INSET, HEADER_Y))
            .setInteractive(false);

    private final Text gift = new Text()
            .setColor(NewYearMenuTheme.MUTED)
            .setOrigin(Relative.TOP_RIGHT)
            .setPos(new V3(WIDTH - INSET, HEADER_Y + 2))
            .setInteractive(false);

    private final Rectangle rule = new Rectangle()
            .setSize(new V3(CONTENT, 1))
            .setPos(new V3(INSET, RULE_Y))
            .setColor(NewYearMenuTheme.BORDER)
            .setInteractive(false);

    private final Text instruction = new Text()
            .setPos(new V3(INSET, INSTRUCTION_Y))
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

    private final Text dropLabel = new Text(NewYearI18n.SLEIGH_DROP_CONTROL).setInteractive(false);
    private final Text returnLabel = new Text(NewYearI18n.SLEIGH_RETURN_CONTROL).setInteractive(false);
    private final HorizontalLayout keys = new HorizontalLayout()
            .setSpacing(6)
            .setOrigin(Relative.TOP)
            .setChildOrigin(Relative.CENTER)
            .setInteractive(false);

    private Boolean layoutWithTiming;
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

        keys.addChild(
                keycap("SPACE"), dropLabel,
                new Container().setSize(new V3(14, KEYS_HEIGHT)).setInteractive(false),
                keycap("R"), returnLabel
        );

        addChild(background, phase, gift, rule, instruction, timing, keys);
        layout(false);
    }

    private static CarvedRectangle keycap(String key) {
        Text text = new Text(key).setScale(0.85).setOriginAndAlign(Relative.CENTER).setInteractive(false);
        double width = Math.max(20, text.getSizeX() * 0.85 + 12);
        return new CarvedRectangle()
                .setSize(new V3(width, KEYS_HEIGHT))
                .setCarveSize(2)
                .setColor(NewYearMenuTheme.CARD)
                .setOutlineColor(NewYearMenuTheme.BORDER)
                .setInteractive(false)
                .addChild(text);
    }

    /** Строка в одну линию: если не помещается, уменьшается масштаб, текст не обрезается. */
    private static void fit(Text text, String value, double width, double maxScale) {
        String clean = value == null ? "" : value.replace('\n', ' ');
        text.setValue(TextUtil.getLocalizedText(clean));
        text.setScale(Math.min(maxScale, width / Math.max(1, text.getSizeX())));
    }

    private void layout(boolean withTiming) {
        if (layoutWithTiming != null && layoutWithTiming == withTiming) {
            return;
        }
        layoutWithTiming = withTiming;
        timing.setEnabled(withTiming);

        double keyRowHeight = Math.max(KEYS_HEIGHT, keys.getSizeY());
        double bottomPadding = INSET + 4;
        double y = FIRST_ROW_Y;
        fuelGauge.setSize(new V3(FUEL_WIDTH, FIRST_ROW_Y + keyRowHeight + bottomPadding));

        if (withTiming) {
            timing.setPos(new V3(INSET, y));
            y += TIMING_HEIGHT + ROW_GAP;
        }

        keys.setPos(new V3(WIDTH / 2, y));
        y += keyRowHeight + bottomPadding;

        setSize(new V3(WIDTH, y));
        background.setSize(new V3(WIDTH, y));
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
        layout(window);

        // шапка: фаза слева, подарок справа — каждой половина ширины
        fit(phase, view.isReturning() ? NewYearI18n.SLEIGH_RETURNING : submitted ? NewYearI18n.SLEIGH_GIFT_DROPPED
                : window ? NewYearI18n.SLEIGH_GIFT_DELIVERY : NewYearI18n.SLEIGH_IN_FLIGHT, CONTENT / 2 - 6, 1.3);
        phase.setColor(window ? AbstractMenu.SUCCESS_HOVER : NewYearMenuTheme.TITLE);
        fit(gift, view.isReturning() ? "" : " " + TextUtil.getLocalizedText(view.getGiftName()), CONTENT / 2 - 6, 1);
        background.setOutlineColor(window ? AbstractMenu.SUCCESS : NewYearMenuTheme.BORDER);

        // инструкция / сообщение сервера / ошибка
        boolean hasError = System.nanoTime() < errorUntil;
        String message = hasError ? error : view.getMessage();
        String line = view.isReturning() ? NewYearI18n.SLEIGH_AWAIT_LANDING
                : submitted ? NewYearI18n.SLEIGH_AWAIT_DELIVERY_RESULT
                : window ? NewYearI18n.SLEIGH_PRESS_SPACE
                : NewYearI18n.SLEIGH_AUTOPILOT;
        if (hasError || (!window && message != null && !message.isEmpty())) {
            line = message;
        }
        fit(instruction, line, CONTENT, 1);
        instruction.setColor(hasError ? AbstractMenu.DANGER_HOVER : Palette.WHITE);

        // шкала сброса
        if (window) {
            double progress = Math.max(0, Math.min(1, elapsed / (double) Math.max(1, view.getDurationMillis())));
            zone.setPos(new V3(CONTENT * (view.getTargetCenter() - view.getTargetWidth() / 2), 6));
            zone.setSize(new V3(CONTENT * view.getTargetWidth(), TIMING_HEIGHT - 12));
            pointer.setPos(new V3((CONTENT - 4) * progress, 0));
            boolean inside = Math.abs(progress - view.getTargetCenter()) <= view.getTargetWidth() / 2;
            pointer.setColor(inside ? AbstractMenu.SUCCESS_HOVER : Palette.WHITE);
        }

        updateFuel(view, elapsed);

        // клавиши: доступная — белая, недоступная — приглушённая
        dropLabel.setColor(window ? Palette.WHITE : NewYearMenuTheme.MUTED);
        returnLabel.setColor(view.isReturning() ? NewYearMenuTheme.MUTED : Palette.WHITE);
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
