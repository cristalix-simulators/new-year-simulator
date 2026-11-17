package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.xdark.clientapi.render.font.Font;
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

    private static final double WIDTH = 380;
    private static final double CONTENT = WIDTH - 24;
    private final Text title = new Text().setFont(Font.MINECRAFT_FIVE).setScale(0.8)
            .setColor(Palette.WHITE).setPos(new V3(12, 10));
    private final Text gift = text(12, 29, 0.7);
    private final Text instruction = text(12, 47, 0.7);
    private final Text controls = text(12, 113, 0.65);
    private final Container timing = new Container().setSize(new V3(CONTENT, 16)).setPos(new V3(12, 67));
    private final Rectangle zone = new Rectangle().setSize(new V3(60, 10)).setColor(Palette.GREEN);
    private final Rectangle pointer = new Rectangle().setSize(new V3(3, 16)).setColor(Palette.WHITE);
    private final ProgressBar fuel = new ProgressBar().setSize(new V3(CONTENT - 76, 16))
            .setCarveSize(2).setInset(2).setPos(new V3(88, 89));
    private String error = "";
    private long errorUntil;

    SleighFlightHud() {
        setSize(new V3(WIDTH, 132));
        setOriginAndAlign(Relative.BOTTOM);
        setPos(new V3(0, -116));
        setInteractive(false);
        setEnabled(false);
        addChild(new CarvedRectangle().setCarveSize(2).setSize(new V3(WIDTH, 132))
                .setColor(Palette.BLACK_62),
                title, gift, instruction, timing, fuel,
                text(12, 92, 0.7).setValue(NewYearI18n.SLEIGH_FUEL), controls,
                new Rectangle().setSize(new V3(CONTENT, 1)).setPos(new V3(12, 25))
                .setColor(Palette.GRAY_62));
        timing.addChild(new CarvedRectangle().setCarveSize(2).setSize(new V3(CONTENT, 10))
                .setPos(new V3(0, 3)).setColor(Palette.GRAY_DARK_62), zone, pointer);
        fuel.setColor(Palette.GRAY_DARK_62);
        fuel.getBar().setColor(Palette.BLUE);
        controls.setValue(NewYearI18n.SLEIGH_CONTROLS);
    }

    private static Text text(double x, double y, double scale) {
        return new Text().setScale(scale).setColor(Palette.WHITE).setPos(new V3(x, y));
    }

    private static void setLine(Text text, String value) {
        String clean = value == null ? "" : value.replace('\u0451', '\u0435').replace('\u0401', '\u0415')
                .replace('\u2014', '-').replace('\u2013', '-').replace('\n', ' ');
        text.setValue(TextUtil.truncateMessage(clean, (int) (CONTENT / (2 * text.getScale().getX())), false));
    }

    void showError(String message) {
        error = message;
        errorUntil = System.nanoTime() + 5_000_000_000L;
    }

    void update(SleighPayload.View view, long elapsed, boolean submitted) {
        boolean window = view.isWindow() && !submitted;
        timing.setEnabled(window);
        setLine(gift, view.isReturning() ? NewYearI18n.SLEIGH_RETURNING_DETAIL : view.getGiftName());
        title.setValue(view.isReturning() ? NewYearI18n.SLEIGH_RETURNING : submitted ? NewYearI18n.SLEIGH_GIFT_DROPPED
                : window ? NewYearI18n.SLEIGH_GIFT_DELIVERY : NewYearI18n.SLEIGH_IN_FLIGHT);
        setLine(instruction, view.isReturning() ? NewYearI18n.SLEIGH_AWAIT_LANDING
                : submitted ? NewYearI18n.SLEIGH_AWAIT_DELIVERY_RESULT
                : window ? NewYearI18n.SLEIGH_PRESS_SPACE
                : NewYearI18n.SLEIGH_AUTOPILOT);
        if (window) {
            double progress = Math.max(0, Math.min(1, elapsed / (double) Math.max(1, view.getDurationMillis())));
            zone.setPos(new V3(CONTENT * (view.getTargetCenter() - view.getTargetWidth() / 2), 3));
            zone.setSizeX(CONTENT * view.getTargetWidth());
            pointer.setPos(new V3((CONTENT - 3) * progress, 0));
            boolean inside = Math.abs(progress - view.getTargetCenter()) <= view.getTargetWidth() / 2;
            pointer.setColor(inside ? Palette.GREEN_LIGHT : Palette.WHITE);
        }
        boolean hasError = System.nanoTime() < errorUntil;
        String message = hasError ? error : view.getMessage();
        if (hasError || (!window && message != null && !message.isEmpty())) {
            setLine(instruction, message);
        }
        instruction.setColor(hasError ? Palette.RED_LIGHT : Palette.WHITE);
        long sinceSnapshot = Math.max(0, elapsed - view.getElapsedMillis());
        long remainingLeg = Math.max(0, view.getDurationMillis() - view.getElapsedMillis());
        double currentFuel = Math.max(0, view.getFuel() - Math.min(sinceSnapshot, remainingLeg) * view.getFuelPerMillis());
        double fraction = view.getCapacity() <= 0 ? 0 : Math.max(0, Math.min(1, currentFuel / view.getCapacity()));
        fuel.setProgressInstant(view.isUnlimitedFuel() ? 1 : fraction);
        fuel.setText(view.isUnlimitedFuel() ? NewYearI18n.SLEIGH_UNLIMITED_FUEL
                : String.format(Locale.ROOT, "%.1f / %.0f", currentFuel, view.getCapacity()));
        fuel.getBar().setColor(!view.isUnlimitedFuel() && fraction < 0.2 ? Palette.YELLOW : Palette.BLUE);
        controls.setValue(view.isReturning() ? NewYearI18n.SLEIGH_AUTO_RETURN : NewYearI18n.SLEIGH_CONTROLS);
    }
}
