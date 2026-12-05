package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.common.HudAnchor;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Value;

import java.util.ArrayList;
import java.util.List;

/**
 * The bonuses of the player: a row of icons right of the hotbar.
 */
final class SnowSumoHud {

    private static final int SLOTS = 4;
    /**
     * Half of the hotbar and a gap from the middle of the screen, then one icon after another.
     */
    private static final double START = 91 + 8 + BonusIcon.SIZE / 2.0;
    private static final double STEP = BonusIcon.SIZE + 8;
    private static final double BOTTOM = -9;

    private final HudAnchor root = new HudAnchor(Relative.BOTTOM, 0, 0);
    private final List<BonusIcon> icons = new ArrayList<>();

    /**
     * Puts the HUD on the screen, hidden until a round starts.
     */
    void init() {
        for (int i = 0; i < SLOTS; i++) {
            BonusIcon icon = new BonusIcon();
            icon.setOriginAndAlign(Relative.BOTTOM);
            icon.setPos(new V3(START + i * STEP, BOTTOM));
            icon.setEnabled(false);
            icons.add(icon);
            root.addChild(icon);
        }
        root.attach();
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

    /**
     * A bonus of the player: its texture or {@code null}, the color it has without one and the time it has left.
     */
    @Value
    static class Shown {

        String texture;
        Color color;
        String time;

    }

    void renderBonuses(List<Shown> bonuses) {
        for (int i = 0; i < icons.size(); i++) {
            BonusIcon icon = icons.get(i);
            icon.setEnabled(i < bonuses.size());
            if (i < bonuses.size()) {
                Shown bonus = bonuses.get(i);
                icon.show(bonus.getTexture(), bonus.getColor(), bonus.getTime());
            }
        }
    }

}
