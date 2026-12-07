package dev.jhonnik.newyear.event.common;

import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.mask.ScissorMask;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

/**
 * The effects of the player, like the potions of the game: a square with the picture of the effect, one under another at the left of the screen. The rounded frame around the square goes away from
 * the top down while the time passes, and its color goes from green to red. With the cursor over a square (in the chat)
 * the words about the effect show.
 */
final class EffectHud {

    private static final int SLOTS = 4;
    private static final double WIDTH = 56;
    private static final double HEIGHT = 56;
    private static final double FRAME = 2;
    private static final double ICON = 32;
    private static final double ICON_Y = 12;

    /**
     * One square: the dark plate, the frame that is cut away from the top, the picture and the time.
     */
    private static final class Card {

        private final CarvedRectangle plate =
                ArenaElements.plate(WIDTH, HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
        private final ScissorMask cut = new ScissorMask();
        private final CarvedRectangle frame =
                ArenaElements.plate(WIDTH, HEIGHT, ArenaElements.CARVE, AbstractMenu.SURFACE_DIM);
        private final Image icon = new Image();
        private final Text letter = new Text()
                .setOriginAndAlign(Relative.TOP);
        private String texture = "";

        private Card() {
            icon.setSize(new V3(ICON, ICON));
            icon.setOriginAndAlign(Relative.TOP);
            icon.setPos(new V3(0, ICON_Y));
            letter.setPos(new V3(0, ICON_Y + 8));
            // Only the edge of the frame has a color: the plate inside it stays see-through.
            frame.setColorAlpha(0);
            frame.setOutline(FRAME);
            frame.setOriginAndAlign(Relative.BOTTOM);
            cut.setSize(new V3(WIDTH, HEIGHT));
            cut.setOriginAndAlign(Relative.BOTTOM);
            cut.addChild(frame);
            plate.addChild(cut, icon, letter);
            plate.setEnabled(false);
        }

        private void render(Effect effect) {
            plate.setEnabled(effect != null);
            if (effect == null) {
                return;
            }

            double part = Math.max(0, Math.min(1, effect.getProgress()));
            Color color = fade(part);
            // The frame is lost from the top, what is left of it stays at the bottom.
            double left = Math.ceil(HEIGHT * part / 2) * 2;
            cut.setEnabled(left > 0);
            cut.setSize(new V3(WIDTH, left));
            frame.setOutlineColor(color);

            String url = effect.getTexture();
            boolean pictured = url != null && !url.isEmpty();
            if (pictured && !url.equals(texture)) {
                texture = url;
                icon.setTexture(url);
            }
            icon.setEnabled(pictured);
            letter.setEnabled(!pictured);
            if (!pictured) {
                letter.setValue(effect.getTitle().isEmpty() ? "" : effect.getTitle().substring(0, 1));
                letter.setColor(color);
            }
            plate.setTooltip(effect.getTitle() + "§7" + effect.getDescription());
        }

        /**
         * Green while there is time, then yellow, red when it is nearly over.
         */
        private static Color fade(double part) {
            Color from = part >= 0.5 ? Palette.GREEN_LIGHT : Palette.YELLOW_LIGHT;
            Color to = part >= 0.5 ? Palette.YELLOW_LIGHT : Palette.RED_LIGHT;
            double mix = part >= 0.5 ? (part - 0.5) * 2 : part * 2;
            return new Color(to.getR() + (from.getR() - to.getR()) * mix,
                    to.getG() + (from.getG() - to.getG()) * mix,
                    to.getB() + (from.getB() - to.getB()) * mix);
        }
    }

    private final HudAnchor root = new HudAnchor(Relative.LEFT, ArenaElements.MARGIN, 0);
    private final Card[] cards = new Card[SLOTS];

    void init() {
        VerticalLayout column = new VerticalLayout()
                .setSpacing(ArenaElements.ROW_GAP)
                .setChildOrigin(Relative.TOP_LEFT)
                .setOriginAndAlign(Relative.LEFT);
        for (int index = 0; index < SLOTS; index++) {
            cards[index] = new Card();
            column.addChild(cards[index].plate);
        }
        root.addChild(column);
        root.attach();
    }

    void render(List<Effect> effects) {
        for (int index = 0; index < SLOTS; index++) {
            cards[index].render(index < effects.size() ? effects.get(index) : null);
        }
    }

    void setVisible(boolean visible) {
        root.setShown(visible);
    }

}
