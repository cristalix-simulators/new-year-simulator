package dev.jhonnik.newyear.gift.upgrade;

import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.ArrayList;
import java.util.List;

public final class GiftUpgradeResultModal extends AbstractModal {

    private final Runnable onDismiss;

    private final Image rays = new Image(SimulatorTexture.SPIN)
            .setSize(new V3(340, 340))
            .setOrigin(Relative.CENTER)
            .setPos(new V3(300, 210))
            .setColor(Palette.WHITE)
            .setInteractive(false);

    private final CompoundDisplay giftDisplay = new CompoundDisplay()
            .setSize(new V3(210, 210))
            .setOrigin(Relative.CENTER)
            .setPos(new V3(300, 210))
            .setInteractive(false);

    private final Text title = text("", 300, 32)
            .setFont(Font.MINECRAFT_FIVE);

    private final Text giftName = text("", 300, 338);
    private final Text description = text("", 300, 374);

    private final Button continueButton = new Button()
            .setText("Продолжить")
            .setSize(new V3(240, 38))
            .setOrigin(Relative.CENTER)
            .setPos(new V3(300, 432))
            .setButtonColor(ButtonColor.BLUE);

    private final List<Rectangle> particles = new ArrayList<>();

    private boolean showing;
    private boolean success;
    private long shownAt;

    public GiftUpgradeResultModal(Runnable onDismiss) {
        this.onDismiss = onDismiss;

        disableCloseAnimation();

        Container content = new Container().setSize(new V3(600, 470));

        content.addChild(rays);

        for (int i = 0; i < 12; i++) {
            Rectangle particle = new Rectangle()
                    .setSize(new V3(5, 5))
                    .setOrigin(Relative.CENTER)
                    .setRotation(new V3(0, 0, 45))
                    .setInteractive(false);

            particles.add(particle);
            content.addChild(particle);
        }

        content.addChild(
                giftDisplay,
                title,
                giftName,
                description,
                continueButton
        );

        root.addChild(content);

        continueButton.registerEvent(
                ButtonLeftActionEvent.class,
                event -> close()
        );

        root.registerEvent(
                PreRenderEvent.class,
                event -> updateEffect()
        );
    }

    public void show(Gift gift, boolean success) {
        this.success = success;
        this.showing = true;
        this.shownAt = System.nanoTime();

        giftDisplay.reset();

        if (gift != null) {
            giftDisplay.apply(gift);
        }

        giftDisplay.setEnabled(gift != null);

        fitText(title, success ? "УСПЕХ!" : "НЕУДАЧА", 560, 1.8);
        title.setColor(success ? Palette.GREEN : Palette.RED);

        fitText(
                giftName,
                gift == null ? "" : gift.getDisplayName(),
                560,
                1.2
        );

        fitText(
                description,
                success
                        ? gift == null
                        ? "Подарок улучшен"
                        : "Новая цена " + gift.getFinalPrice().getFormatted()
                        : "Подарок потерян",
                560,
                1.1
        );

        description.setColor(success ? Palette.GREEN : Palette.RED);

        continueButton.setActiveInstant(false);

        updateEffect();
        open();
    }

    public void hide() {
        showing = false;
        super.closeInstant();
    }

    @Override
    public void close() {
        if (!showing) {
            return;
        }

        showing = false;
        super.close();

        onDismiss.run();
    }

    private void updateEffect() {
        if (!showing) {
            return;
        }

        double elapsed = (System.nanoTime() - shownAt) / 1_000_000_000.0;
        double appearance = clamp(elapsed / 0.4);
        double eased = 1 - Math.pow(1 - appearance, 3);

        continueButton.setActiveInstant(elapsed >= 0.8);

        rays.setColor(success ? Palette.WHITE : Palette.RED);
        rays.setRotation(new V3(0, 0, elapsed * 18));
        rays.setScale(0.8 + eased * 0.2);
        rays.setAlpha(eased);

        if (success) {
            giftDisplay.setAlpha(eased);
            giftDisplay.setScale(0.6 + eased * 0.4);
            giftDisplay.setPos(new V3(
                    300,
                    210 + Math.sin(elapsed * 2) * 3
            ));
        } else {
            double disappearance = clamp((elapsed - 0.2) / 0.7);

            giftDisplay.setAlpha(1 - disappearance);
            giftDisplay.setScale(1 - disappearance * 0.35);
            giftDisplay.setPos(new V3(
                    300 + Math.sin(elapsed * 45) * 4 * (1 - disappearance),
                    210 + disappearance * 24
            ));
        }

        double progress = clamp(elapsed / 1.2);
        double radius = 70 + progress * 120;
        double alpha = Math.sin(progress * Math.PI) * 0.85;

        for (int i = 0; i < particles.size(); i++) {
            double angle = Math.toRadians(i * 360.0 / particles.size());

            Rectangle particle = particles.get(i);
            particle.setColor(success ? Palette.GREEN : Palette.RED);
            particle.setAlpha(alpha);
            particle.setPos(new V3(
                    300 + Math.sin(angle) * radius,
                    210 - Math.cos(angle) * radius
            ));
        }
    }

    private static double clamp(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private static Text text(String value, double x, double y) {
        return new Text(value)
                .setOrigin(Relative.CENTER)
                .setPos(new V3(x, y));
    }

    private static void fitText(Text text, String value, double maxWidth, double preferredScale) {
        String singleLine = value == null
                ? ""
                : value.replace('\n', ' ').replace('\r', ' ');

        text.setScale(1);
        text.setValue(singleLine);

        double width = text.getSize().getX();

        text.setScale(width <= 0 ? preferredScale : Math.min(preferredScale, maxWidth / width));
    }
}