package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.Locale;

final class SleighFlightHud extends Container {

    private static final double WIDTH = 500;
    private static final double INSET = 14;
    private static final double CONTENT = WIDTH - INSET * 2;
    private static final double BOTTOM_OFFSET = -116;

    private static final double TIMING_Y = 65;
    private static final double TIMING_HEIGHT = 22;
    private static final double ROW_GAP = 10;
    private static final double FUEL_HEIGHT = 18;
    private static final double FUEL_WIDTH = 156;
    private static final double HEADER_LINE_WIDTH = (CONTENT - 16) / 2;

    private static final Color PANEL = AbstractMenu.SURFACE_DIM;
    private static final Color BORDER = AbstractMenu.OUTLINE_SUBTLE;
    private static final Color RULE = AbstractMenu.SURFACE_DIVIDER;
    private static final Color TITLE = AbstractMenu.TEXT_PRIMARY;
    private static final Color MUTED = AbstractMenu.TEXT_HINT;
    private static final Color FILL = AbstractMenu.ACCENT;

    private final CarvedRectangle background = new CarvedRectangle()
            .setCarveSize(2)
            .setColor(PANEL)
            .setOutlineColor(BORDER)
            .setInteractive(false);

    private final Text title = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(1.4)
            .setColor(TITLE)
            .setPos(new V3(INSET, 10))
            .setInteractive(false);

    private final Rectangle rule = new Rectangle()
            .setSize(new V3(CONTENT, 2))
            .setPos(new V3(INSET, 36))
            .setColor(RULE)
            .setInteractive(false);

    private final Text gift = text(WIDTH - INSET, 12).setOrigin(Relative.TOP_RIGHT).setColor(MUTED);
    private final Text instruction = text(INSET, 46);

    private final Container timing = new Container()
            .setSize(new V3(CONTENT, TIMING_HEIGHT))
            .setPos(new V3(INSET, TIMING_Y))
            .setInteractive(false);
    private final CarvedRectangle track = new CarvedRectangle()
            .setCarveSize(2)
            .setSize(new V3(CONTENT, 14))
            .setPos(new V3(0, 4))
            .setColor(AbstractMenu.SURFACE_DIM)
            .setOutlineColor(BORDER)
            .setInteractive(false);
    private final Rectangle zone = new Rectangle()
            .setSize(new V3(60, 10))
            .setColor(AbstractMenu.SUCCESS)
            .setInteractive(false);
    private final Rectangle pointer = new Rectangle()
            .setSize(new V3(4, TIMING_HEIGHT))
            .setColor(AbstractMenu.TEXT_PRIMARY)
            .setInteractive(false);

    private final Text fuelLabel = text(INSET, 0).setColor(MUTED).setValue(NewYearI18n.SLEIGH_FUEL);
    private final ProgressBar fuel = new ProgressBar()
            .setSize(new V3(FUEL_WIDTH, FUEL_HEIGHT))
            .setCarveSize(2)
            .setInset(2);

    private static final double DROP_CONTROL_WIDTH = 212;
    private static final double RETURN_CONTROL_WIDTH = 126;
    private final Container dropControl = keyHint("SPACE", 52, DROP_CONTROL_WIDTH, NewYearI18n.SLEIGH_DROP_CONTROL);
    private final Container returnControl = keyHint("R", 22, RETURN_CONTROL_WIDTH, NewYearI18n.SLEIGH_RETURN_CONTROL);

    private Boolean layoutWithTiming;
    private String error = "";
    private long errorUntil;

    SleighFlightHud() {
        setOriginAndAlign(Relative.BOTTOM);
        setPos(new V3(0, BOTTOM_OFFSET));
        setInteractive(false);
        setEnabled(false);

        timing.addChild(track, zone, pointer);

        fuel.setColor(AbstractMenu.SURFACE_DIM);
        fuel.setOutlineColor(BORDER);
        fuel.getBar().setColor(FILL);

        addChild(background, title, rule, gift, instruction, timing, fuelLabel, fuel, dropControl, returnControl);
        layout(false);
    }

    private static Container keyHint(String key, double keyWidth, double width, String description) {
        CarvedRectangle keycap = new CarvedRectangle()
                .setSize(new V3(keyWidth, 18))
                .setCarveSize(2)
                .setColor(AbstractMenu.SURFACE_RAISED)
                .setOutlineColor(AbstractMenu.OUTLINE_SUBTLE)
                .setInteractive(false)
                .addChild(new Text(key).setScale(0.8).setOriginAndAlign(Relative.CENTER).setInteractive(false));
        Text label = new Text(description).setScale(0.85).setColor(MUTED)
                .setOrigin(Relative.LEFT).setPos(new V3(keyWidth + 7, 9)).setInteractive(false);
        label.setScale(Math.min(0.85, (width - keyWidth - 7) / Math.max(1, label.getSizeX())));
        return new Container().setSize(new V3(width, 18)).setInteractive(false).addChild(keycap, label);
    }

    private static Text text(double x, double y) {
        return new Text().setColor(AbstractMenu.TEXT_PRIMARY).setPos(new V3(x, y)).setInteractive(false);
    }

    /** Текст в одну строку по ширине плиты; ширина плиты рассчитана на самые длинные строки i18n саней. */
    private static void setLine(Text text, String value, double width) {
        String clean = value == null ? "" : value.replace('ё', 'е').replace('Ё', 'Е')
                .replace('—', '-').replace('–', '-').replace('\n', ' ');
        text.setValue(TextUtil.getLocalizedText(clean));
        text.setScale(Math.min(1, width / Math.max(1, text.getSizeX())));
    }

    /** Раскладка снизу вверх от шкалы: шкала (если есть) → топливо → управление → низ плиты. */
    private void layout(boolean withTiming) {
        if (layoutWithTiming != null && layoutWithTiming == withTiming) {
            return;
        }
        layoutWithTiming = withTiming;
        timing.setEnabled(withTiming);

        double y = withTiming ? TIMING_Y + TIMING_HEIGHT + ROW_GAP : TIMING_Y;
        fuelLabel.setPos(new V3(INSET, y));
        y += 17;
        fuel.setPos(new V3(INSET, y));
        y += FUEL_HEIGHT + ROW_GAP;
        returnControl.setPos(new V3(WIDTH - INSET - RETURN_CONTROL_WIDTH, y));
        dropControl.setPos(new V3(WIDTH - INSET - RETURN_CONTROL_WIDTH - ROW_GAP - DROP_CONTROL_WIDTH, y));
        double height = y + 18 + INSET;

        setSize(new V3(WIDTH, height));
        background.setSize(new V3(WIDTH, height));
    }

    void showError(String message) {
        error = message;
        errorUntil = System.nanoTime() + 5_000_000_000L;
    }

    void update(SleighPayload.View view, long elapsed, boolean submitted) {
        boolean window = view.isWindow() && !submitted;
        layout(window);

        setLine(gift, view.isReturning() ? "" : view.getGiftName(), HEADER_LINE_WIDTH);
        title.setValue(view.isReturning() ? NewYearI18n.SLEIGH_RETURNING : submitted ? NewYearI18n.SLEIGH_GIFT_DROPPED
                : window ? NewYearI18n.SLEIGH_GIFT_DELIVERY : NewYearI18n.SLEIGH_IN_FLIGHT);
        title.setScale(Math.min(1.25, HEADER_LINE_WIDTH / Math.max(1, title.getSizeX())));
        title.setColor(window ? AbstractMenu.SUCCESS_HOVER : TITLE);
        setLine(instruction, view.isReturning() ? NewYearI18n.SLEIGH_AWAIT_LANDING
                : submitted ? NewYearI18n.SLEIGH_AWAIT_DELIVERY_RESULT
                : window ? NewYearI18n.SLEIGH_PRESS_SPACE
                : NewYearI18n.SLEIGH_AUTOPILOT, CONTENT);

        if (window) {
            double progress = Math.max(0, Math.min(1, elapsed / (double) Math.max(1, view.getDurationMillis())));
            zone.setPos(new V3(CONTENT * (view.getTargetCenter() - view.getTargetWidth() / 2), 6));
            zone.setSizeX(CONTENT * view.getTargetWidth());
            pointer.setPos(new V3((CONTENT - 4) * progress, 0));
            boolean inside = Math.abs(progress - view.getTargetCenter()) <= view.getTargetWidth() / 2;
            pointer.setColor(inside ? AbstractMenu.SUCCESS_HOVER : AbstractMenu.TEXT_PRIMARY);
        }

        boolean hasError = System.nanoTime() < errorUntil;
        String message = hasError ? error : view.getMessage();
        if (hasError || (!window && message != null && !message.isEmpty())) {
            setLine(instruction, message, CONTENT);
        }
        instruction.setColor(hasError ? AbstractMenu.DANGER_HOVER : AbstractMenu.TEXT_PRIMARY);

        long sinceSnapshot = Math.max(0, elapsed - view.getElapsedMillis());
        long remainingLeg = Math.max(0, view.getDurationMillis() - view.getElapsedMillis());
        double currentFuel = Math.max(0, view.getFuel() - Math.min(sinceSnapshot, remainingLeg) * view.getFuelPerMillis());
        double fraction = view.getCapacity() <= 0 ? 0 : Math.max(0, Math.min(1, currentFuel / view.getCapacity()));
        fuel.setProgressInstant(view.isUnlimitedFuel() ? 1 : fraction);
        fuel.setText(view.isUnlimitedFuel() ? "\u221e"
                : String.format(Locale.ROOT, "%.1f / %.0f", currentFuel, view.getCapacity()));
        fuel.getBar().setColor(!view.isUnlimitedFuel() && fraction < 0.2 ? Palette.YELLOW : FILL);
        dropControl.setAlpha(window ? 1 : 0.65);
        returnControl.setAlpha(view.isReturning() ? 0.65 : 1);
    }
}
