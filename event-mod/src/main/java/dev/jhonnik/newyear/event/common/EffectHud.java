package dev.jhonnik.newyear.event.common;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

/**
 * The effects of the player, like the potions of the game: squares with the picture of the effect in a row, on the
 * line of the abilities above the hotbar. The frame round the square runs out along its edge back to the middle of the
 * top while the time passes, and its color goes from green to red. With the cursor over a square (in the chat) the
 * words about the effect show.
 */
final class EffectHud {

    private static final int SLOTS = 4;
    /**
     * As high as the card of an ability, the two stand on one line.
     */
    private static final double SIZE = Meter.HEIGHT;
    private static final double FRAME = 2;
    private static final double CORNER = ArenaElements.SMALL_CARVE;
    private static final double ICON = 32;

    /**
     * One square: the dark plate, the frame of the time, the picture.
     */
    private static final class Card {

        private final CarvedRectangle plate =
                ArenaElements.plate(SIZE, SIZE, ArenaElements.SMALL_CARVE, AbstractMenu.SURFACE_DIM);
        /**
         * The frame from the middle of the top round the square: the right half of the top, the right side, the bottom,
         * the left side and the left half of the top. The corners stay carved.
         */
        private final Rectangle[] edges = new Rectangle[5];
        private final Image icon = new Image();
        private final Text letter = ArenaElements.centered();
        private String texture = "";

        private Card() {
            icon.setSize(new V3(ICON, ICON));
            icon.setOriginAndAlign(Relative.CENTER);
            for (int index = 0; index < edges.length; index++) {
                edges[index] = new Rectangle();
                plate.addChild(edges[index]);
            }
            plate.addChild(icon, letter);
            plate.setEnabled(false);
        }

        private void render(Effect effect) {
            plate.setEnabled(effect != null);
            if (effect == null) {
                return;
            }

            double part = Math.max(0, Math.min(1, effect.getProgress()));
            Color color = fade(part);
            renderFrame(part, color);

            String url = effect.getTexture();
            boolean pictured = url != null && !url.isEmpty();
            if (pictured && !url.equals(texture)) {
                texture = url;
                icon.setTexture(SimulatorTexture.resolve(url));
            }
            icon.setEnabled(pictured);
            letter.setEnabled(!pictured);
            if (!pictured) {
                letter.setValue(effect.getTitle().isEmpty() ? "" : effect.getTitle().substring(0, 1));
                letter.setColor(color);
            }
            plate.setTooltip(effect.getTitle() + "\n§7" + effect.getDescription());
        }

        /**
         * Lays the frame from the middle of the top round the square, as long as the time that is left.
         */
        private void renderFrame(double part, Color color) {
            double side = SIZE - CORNER * 2;
            double left = Math.ceil(side * 4 * part / 2) * 2;
            double[] lengths = {side / 2, side, side, side, side / 2};
            for (int index = 0; index < edges.length; index++) {
                double length = Math.min(left, lengths[index]);
                left -= length;
                Rectangle edge = edges[index];
                edge.setEnabled(length > 0);
                if (length <= 0) {
                    continue;
                }
                edge.setColor(color);
                switch (index) {
                    case 0:
                        place(edge, SIZE / 2, 0, length, FRAME);
                        break;
                    case 1:
                        place(edge, SIZE - FRAME, CORNER, FRAME, length);
                        break;
                    case 2:
                        place(edge, SIZE - CORNER - length, SIZE - FRAME, length, FRAME);
                        break;
                    case 3:
                        place(edge, 0, SIZE - CORNER - length, FRAME, length);
                        break;
                    default:
                        place(edge, CORNER, 0, length, FRAME);
                        break;
                }
            }
        }

        private static void place(Rectangle edge, double x, double y, double width, double height) {
            edge.setPos(new V3(x, y));
            edge.setSize(new V3(width, height));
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

    private final HorizontalLayout row = new HorizontalLayout()
            .setSpacing(ArenaElements.ROW_GAP)
            .setChildOrigin(Relative.BOTTOM);
    private final Card[] cards = new Card[SLOTS];

    EffectHud() {
        for (int index = 0; index < SLOTS; index++) {
            cards[index] = new Card();
            row.addChild(cards[index].plate);
        }
    }

    /**
     * The row of the squares, the HUD of the abilities puts it on its line.
     */
    HorizontalLayout getElement() {
        return row;
    }

    void render(List<Effect> effects) {
        for (int index = 0; index < SLOTS; index++) {
            cards[index].render(index < effects.size() ? effects.get(index) : null);
        }
    }

    void setVisible(boolean visible) {
        row.setEnabled(visible);
    }

}
