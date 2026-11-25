package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

final class SleighDeliveryToast extends Container {

    private static final double WIDTH = 410;
    private static final double HEIGHT = 44;
    private static final double GAP = 10;
    private static final double REWARD_WIDTH = 138;

    private final SleighFlightHud flightHud;

    private final Text reward = new Text()
            .setScale(1.4)
            .setShadow(true)
            .setColor(AbstractMenu.SUCCESS_HOVER)
            .setOriginAndAlign(Relative.CENTER)
            .setInteractive(false);
    private final Text title;
    private long appearedAt;

    SleighDeliveryToast(SleighFlightHud flightHud) {
        this.flightHud = flightHud;
        setSize(new V3(WIDTH, HEIGHT));
        setOriginAndAlign(Relative.BOTTOM);
        setPos(new V3(0, anchorY()));
        setInteractive(false);
        setEnabled(false);

        CarvedRectangle plate = new CarvedRectangle()
                .setSize(new V3(WIDTH, HEIGHT))
                .setCarveSize(2)
                .setColor(AbstractMenu.SURFACE_DIM)
                .setOutlineColor(AbstractMenu.SUCCESS)
                .setInteractive(false);

        Rectangle accent = new Rectangle()
                .setSize(new V3(3, HEIGHT - 16))
                .setPos(new V3(8, 8))
                .setColor(AbstractMenu.SUCCESS)
                .setInteractive(false);

        title = new Text(NewYearI18n.SLEIGH_GIFT_DELIVERED)
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.5)
                .setShadow(true)
                .setColor(AbstractMenu.TEXT_PRIMARY)
                .setOrigin(Relative.LEFT)
                .setPos(new V3(48, HEIGHT / 2))
                .setInteractive(false);

        CarvedRectangle rewardChip = new CarvedRectangle()
                .setSize(new V3(REWARD_WIDTH, HEIGHT - 14))
                .setOriginAndAlign(Relative.RIGHT)
                .setPos(new V3(-7, 0))
                .setCarveSize(2)
                .setColor(AbstractMenu.SURFACE_RAISED)
                .setOutlineColor(AbstractMenu.OUTLINE_SUBTLE)
                .setInteractive(false)
                .addChild(reward);
        Text giftIcon = new Text("\uE0B5").setOrigin(Relative.LEFT)
                .setPos(new V3(22, HEIGHT / 2)).setInteractive(false);
        addChild(plate, accent, giftIcon, title, rewardChip);

        registerEvent(PreTransformEvent.class, event -> animate());
    }

    void show(String amount) {
        title.setScale(Math.min(1.25, (WIDTH - REWARD_WIDTH - 70) / Math.max(1, title.getSizeX())));
        reward.setValue("+" + amount);
        reward.setScale(Math.min(1.4, (REWARD_WIDTH - 16) / Math.max(1, reward.getSizeX())));
        setPos(new V3(0, anchorY()));
        appearedAt = System.nanoTime();
        setAlpha(0.01);
        setEnabled(true);
    }

    private double anchorY() {
        return flightHud.getPos().getY() - flightHud.getSizeY() - GAP;
    }

    private void animate() {
        double seconds = (System.nanoTime() - appearedAt) / 1_000_000_000.0;

        if (seconds >= 2.8) {
            setEnabled(false);
            return;
        }

        double enter = Math.min(1, seconds / 0.2);
        double leave = Math.max(0, (seconds - 2.3) / 0.5);

        setAlpha(enter * (1 - leave));
        setPos(new V3(0, anchorY() + (1 - enter) * GAP - leave * 14));
    }
}
