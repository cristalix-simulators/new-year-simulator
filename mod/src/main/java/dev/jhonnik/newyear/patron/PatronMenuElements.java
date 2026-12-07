package dev.jhonnik.newyear.patron;

import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.ui.NewYearMenuTheme;
import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.block.TitleElement;
import dev.matswuuu.simulator.rare.Rarity;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.List;

/**
 * Element factories and text helpers of the patron menu.
 */
final class PatronMenuElements {

    private PatronMenuElements() {
    }

    static CarvedRectangle panel(double width, double height) {
        return new CarvedRectangle().setSize(new V3(width, height)).setCarveSize(4).setColor(NewYearMenuTheme.PANEL).setOutlineColor(NewYearMenuTheme.BORDER);
    }

    static Rectangle separator(double width) {
        return new Rectangle().setSize(new V3(width, 2)).setColor(NewYearMenuTheme.BORDER).setInteractive(false);
    }

    static Rectangle effectRectangle() {
        return new Rectangle().setOrigin(Relative.CENTER).setColor(PatronMenu.FROST).setInteractive(false);
    }

    static Image effectImage(double size) {
        return new Image(SimulatorTexture.SPIN).setOrigin(Relative.CENTER).setSize(new V3(size, size)).setColor(PatronMenu.FROST).setInteractive(false);
    }

    static Button button(String value, double width) {
        return new Button(value).setSize(new V3(width, 38)).setButtonColor(NewYearMenuTheme.NEUTRAL);
    }

    static Text centered(String value, double scale) {
        return new Text(value).setOrigin(Relative.CENTER).setScale(scale);
    }

    static TitleElement heading(String value, double width, double x, double y) {
        TitleElement title = new TitleElement().setTitle(value).setMaxWidth(width);
        title.setPos(new V3(x, y));
        title.getText().setScale(1);
        return title;
    }

    static void configureScroll(VerticalScrollView<VerticalLayout> scroll, double width, double height) {
        scroll.setSize(new V3(width - scroll.getBar().getPosX() - scroll.getBar().getSizeX(), height));
        scroll.getLayout().setSpacing(10);
        scroll.getBar().setColor(NewYearMenuTheme.SCROLL_TRACK);
        scroll.getHandle().setColor(NewYearMenuTheme.SCROLL_HANDLE);
    }

    static Color rarityColor(PatronPayload.Patron patron) {
        if (patron == null) {
            return PatronMenu.FROST.clone();
        }

        for (Rarity rarity : Rarity.values()) {
            if (rarity.getColoredDisplayName().equals(patron.getRarity())) {
                Color color = HasRarityElement.fromRarity(rarity);
                return color == null ? Palette.WHITE_86.clone() : color.clone();
            }
        }

        return PatronMenu.FROST.clone();
    }

    static void renderStats(VerticalScrollView<VerticalLayout> scroll, List<String> values, String empty, double width) {
        scroll.clearChildren();

        if (values == null || values.isEmpty()) {
            if (empty != null && !empty.isEmpty()) {
                scroll.addChild(wrappedStat(empty, width, 0.95).setColor(NewYearMenuTheme.MUTED));
            }
            return;
        }

        for (String value : values) {
            scroll.addChild(wrappedStat(value, width, 1));
        }
    }

    static Text wrappedStat(String value, double width, double scale) {
        return new Text(value).setScale(scale)
                .setAutoSkip(Math.max(1, width / scale));
    }

    static int setWrappedName(Text text, String value, double width, double scale) {
        String content = value == null ? "" : value;
        text.setScale(scale);

        Text measure = new Text().setFont(Font.MINECRAFT_FIVE).setScale(1);

        double available = width / scale;
        StringBuilder result = new StringBuilder();
        StringBuilder line = new StringBuilder();
        int lines = 1;

        for (String word : content.split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            measure.setValue(candidate);

            if (line.length() > 0 && measure.getSize().getX() > available) {
                if (result.length() > 0) {
                    result.append('\n');
                }

                result.append(line);
                line.setLength(0);
                lines++;
            }

            if (line.length() > 0) {
                line.append(' ');
            }

            line.append(word);
        }

        if (line.length() > 0) {
            if (result.length() > 0) {
                result.append('\n');
            }

            result.append(line);
        }

        text.setValue(result.toString());
        text.setClientAutoSkip(available);

        return lines;
    }

    static void play(String sound, float volume, float pitch) {
        if (Enginex.getCurrentScreen() instanceof PatronMenu) {
            SoundPlayer.play(sound, volume * 0.5f, pitch);
        }
    }
}
