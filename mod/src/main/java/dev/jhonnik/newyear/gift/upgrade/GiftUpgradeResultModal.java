package dev.jhonnik.newyear.gift.upgrade;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractModal;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import static dev.jhonnik.newyear.gift.upgrade.GiftUpgradeMenu.fitText;

import java.util.ArrayList;
import java.util.List;

public final class GiftUpgradeResultModal extends AbstractModal {

    private Color wrappingColor = Palette.RED;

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
            .setText(NewYearI18n.COMMON_CONTINUE)
            .setSize(new V3(240, 38))
            .setOrigin(Relative.CENTER)
            .setPos(new V3(300, 432))
            .setButtonColor(NewYearMenuTheme.PRIMARY);

    private final List<Rectangle> particles = new ArrayList<>();

    private boolean showing;
    private boolean success;
    private boolean protectedGift;
    private boolean giftTorn;
    private long shownAt;

    public GiftUpgradeResultModal(Runnable onDismiss) {
        this.onDismiss = onDismiss;

        disableCloseAnimation();

        Container content = new Container().setSize(new V3(600, 470));

        content.addChild(
                new CarvedRectangle()
                        .setSize(new V3(600, 470))
                        .setCarveSize(3)
                        .setColor(NewYearMenuTheme.PANEL)
                        .setOutlineColor(NewYearMenuTheme.BORDER)
                        .setInteractive(false),
                rays
        );

        for (int i = 0; i < 36; i++) {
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

    public void show(Gift gift, boolean success, boolean protectedGift) {
        this.success = success;
        this.protectedGift = protectedGift;
        this.showing = true;
        this.shownAt = System.nanoTime();
        giftTorn = false;

        giftDisplay.reset();

        Color rarityColor = gift == null ? null : HasRarityElement.fromRarity(gift.getRarity());
        wrappingColor = rarityColor == null ? Palette.WHITE_86.clone() : rarityColor.clone();

        giftDisplay.setRotation(new V3(0, 0, 0));
        giftDisplay.setPos(new V3(300, 210));
        giftDisplay.setScale(1);
        giftDisplay.setAlpha(1);

        if (gift != null) {
            giftDisplay.apply(gift);
        }

        giftDisplay.setEnabled(gift != null);

        fitText(title, success ? NewYearI18n.GIFT_GIFT_UPGRADE_MENU_SUCCESS : protectedGift ? NewYearI18n.GIFT_GIFT_SAVED : NewYearI18n.GIFT_GIFT_UPGRADE_MENU_FAILURE, 560, 1.8);
        title.setColor(success ? Palette.GREEN : protectedGift ? Palette.CYAN_LIGHT : Palette.RED);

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
                        ? NewYearI18n.GIFT_GIFT_UPGRADE_RESULT_MODAL_GIFT_UPGRADED
                        : SimulatorI18n.of(NewYearI18n.GIFT_GIFT_UPGRADE_RESULT_MODAL_NEW_PRICE, gift.getFinalPrice().getFormatted())
                        : protectedGift ? NewYearI18n.GIFT_PROTECTION_USED : NewYearI18n.GIFT_GIFT_UPGRADE_RESULT_MODAL_GIFT_LOST,
                560,
                1.1
        );

        description.setColor(success ? Palette.GREEN : protectedGift ? Palette.CYAN_LIGHT : Palette.RED);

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

        double elapsed = Math.max(0, (System.nanoTime() - shownAt) / 1_000_000_000.0);

        continueButton.setActiveInstant(elapsed >= (success ? 0.9 : 1.9));

        if (!success && !protectedGift) {
            updateFailureEffect(elapsed);
            return;
        }

        double appear = clamp(elapsed / 0.35);
        double eased = 1 - Math.pow(1 - appear, 3);

        double bounce = Math.sin(elapsed * 13) * Math.exp(-elapsed * 5);

        giftDisplay.setAlpha(eased);
        giftDisplay.setScale(0.72 + eased * 0.28 + bounce * 0.12);
        giftDisplay.setRotation(new V3(0, 0, bounce * 4));
        giftDisplay.setPos(new V3(
                300,
                210 - Math.sin(Math.min(1, elapsed / 0.55) * Math.PI) * 9 + Math.sin(elapsed * 2) * 2
        ));

        double flash = Math.pow(1 - clamp(elapsed / 0.45), 2);

        rays.setColor(wrappingColor.lerpRGB(Palette.WHITE, 0.7));
        rays.setRotation(new V3(0, 0, elapsed * 18));
        rays.setScale(0.8 + eased * 0.2 + flash * 0.12);
        rays.setAlpha(eased * (0.65 + flash * 0.35));

        for (int i = 0; i < particles.size(); i++) {
            Rectangle particle = particles.get(i);

            int wave = i / 18;
            int index = i % 18;

            double age = elapsed - 0.08 - wave * 0.22;
            double lifetime = 0.7 + index % 3 * 0.08;

            if (age < 0 || age >= lifetime) {
                particle.setEnabled(false);
                continue;
            }

            particle.setEnabled(true);

            double progress = clamp(age / lifetime);
            double travel = 1 - Math.pow(1 - progress, 3);
            double angle = index * Math.PI * 2 / 18 + wave * 0.17;
            double radius = 48 + travel * (85 + index % 4 * 9);

            boolean streak = index % 4 == 0;

            particle.setSize(streak ? new V3(2, 11) : new V3(3 + index % 2, 3 + index % 2));

            particle.setColor(index % 3 == 0
                    ? Palette.WHITE
                    : index % 3 == 1
                    ? Palette.YELLOW_LIGHT
                    : wrappingColor.lerpRGB(Palette.WHITE, 0.45));

            particle.setPos(new V3(300 + Math.sin(angle) * radius, 210 - Math.cos(angle) * radius + age * age * 30));

            particle.setRotation(new V3(0, 0, streak ? Math.toDegrees(angle) : 45 + age * 80));

            particle.setScale(1 - progress * 0.4);
            particle.setAlpha(clamp(age / 0.035) * Math.pow(1 - progress, 1.3));
        }
    }

    private void updateFailureEffect(double elapsed) {
        final double holdUntil = 0.35;
        final double tearAt = 0.72;

        double preparation = clamp((elapsed - holdUntil) / (tearAt - holdUntil));

        double tearTime = elapsed - tearAt;
        boolean tearing = tearTime >= 0;

        if (!tearing) {
            double tension = preparation * preparation;

            double shake = Math.sin(elapsed * 75) * tension;

            double snap = clamp((preparation - 0.82) / 0.18);

            double scaleX = 1 - tension * 0.08 + snap * 0.17;
            double scaleY = 1 - tension * 0.12 + snap * 0.05;

            giftDisplay.setScale(new V3(scaleX, scaleY, 1));
            giftDisplay.setRotation(new V3(0, 0, shake * 2.5));
            giftDisplay.setPos(new V3(
                    300 + shake * 2,
                    210
            ));
        } else if (!giftTorn) {
            giftTorn = true;

            if (giftDisplay.getModel() != null) {
                giftDisplay.getModel().setEnabled(false);
            }

            giftDisplay.setEnabled(false);
            giftDisplay.reset();
        }

        double flash = tearing ? Math.pow(1 - clamp(tearTime / 0.18), 2) : 0;

        rays.setColor(Palette.RED.lerpRGB(Palette.WHITE, flash * 0.8));
        rays.setRotation(new V3(0, 0, elapsed * 12));
        rays.setScale(tearing ? 0.65 + clamp(tearTime / 0.25) * 0.5 : 0.75);
        rays.setAlpha(tearing ? 0.1 + flash * 0.65 : preparation * 0.12);

        for (int i = 0; i < particles.size(); i++) {
            Rectangle piece = particles.get(i);

            double age = tearTime - (i % 3) * 0.008;
            double lifetime = 0.75 + (i % 5) * 0.08;

            if (!tearing || age < 0 || age >= lifetime) {
                piece.setEnabled(false);
                continue;
            }

            piece.setEnabled(true);

            double progress = clamp(age / lifetime);

            double startX = (i % 6 - 2.5) * 14;
            double startY = (i / 6 - 2.5) * 14;

            double angle = i * 2.399963229728653;
            double speed = 240 + (i * 47 % 190);

            double travel = (1 - Math.exp(-age * 2.8)) / 2.8;

            double velocityX = Math.cos(angle) * speed;
            double velocityY = Math.sin(angle) * speed * 0.75 - 75;

            double flutter = Math.sin(age * 17 + i) - Math.sin(i);

            piece.setPos(new V3(
                    300 + startX + velocityX * travel + flutter * progress * 4,
                    210 + startY + velocityY * travel + 160 * age * age
            ));

            boolean ribbon = i % 9 == 0;
            boolean crumb = i % 4 == 0;

            piece.setSize(ribbon
                    ? new V3(3, 23 + i % 3 * 4)
                    : crumb
                    ? new V3(3, 4)
                    : new V3(5 + i % 3 * 2, 6 + i % 4 * 2));

            piece.setColor(ribbon ? Palette.WHITE : wrappingColor.lerpRGB(Palette.WHITE, i % 4 * 0.1));

            double direction = i % 2 == 0 ? -1 : 1;

            piece.setRotation(new V3(
                    0,
                    0,
                    i * 31 + direction * age * (220 + i % 7 * 35)
            ));

            double flip = 0.25 + 0.75 * Math.abs(Math.cos(age * 12 + i * 0.6));
            double shrink = 1 - progress * 0.35;

            piece.setScale(new V3(
                    shrink * flip,
                    shrink,
                    1
            ));

            double fade = 1 - clamp((progress - 0.4) / 0.6);
            piece.setAlpha(fade);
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

}
