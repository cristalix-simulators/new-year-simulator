package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

final class SleighDeliveryToast extends Container {

    private static final double BASE_Y = -266;
    private final Text reward = new Text().setScale(1.2).setShadow(true).setColor(Palette.GREEN_LIGHT)
            .setOriginAndAlign(Relative.TOP).setPos(new V3(0, 28));
    private final Rectangle[] sparks = new Rectangle[4];
    private long appearedAt;

    SleighDeliveryToast() {
        setSize(new V3(320, 58));
        setOriginAndAlign(Relative.BOTTOM);
        setPos(new V3(0, BASE_Y));
        setInteractive(false);
        setEnabled(false);
        addChild(new Text(NewYearI18n.SLEIGH_GIFT_DELIVERED).setFont(Font.MINECRAFT_FIVE).setScale(0.8)
                .setShadow(true).setColor(Palette.WHITE).setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, 8)), reward);
        for (int i = 0; i < sparks.length; i++) {
            sparks[i] = new Rectangle().setSize(new V3(3, 3)).setColor(Palette.YELLOW_LIGHT)
                    .setOriginAndAlign(Relative.CENTER).setRotation(new V3(0, 0, 45));
            addChild(sparks[i]);
        }
        registerEvent(PreTransformEvent.class, event -> animate());
    }

    void show(String amount) {
        reward.setValue(TextUtil.truncateMessage("+" + amount, 130, false));
        appearedAt = System.nanoTime();
        setAlpha(0.01);
        setEnabled(true);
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
        setPos(new V3(0, BASE_Y + (1 - enter) * 10 - leave * 14));
        reward.setScale(1.2 + Math.sin(Math.min(1, seconds / 0.35) * Math.PI) * 0.12);
        double burst = Math.min(1, seconds / 0.65);
        for (int i = 0; i < sparks.length; i++) {
            double side = i < 2 ? -1 : 1;
            double vertical = i % 2 == 0 ? -1 : 1;
            sparks[i].setPos(new V3(side * (90 + burst * 24), 8 + vertical * (4 + burst * 14)));
            sparks[i].setAlpha(1 - burst);
        }
    }
}
