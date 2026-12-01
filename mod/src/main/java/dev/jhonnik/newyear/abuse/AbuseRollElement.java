package dev.jhonnik.newyear.abuse;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.util.TextUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The roulette card, built like the other HUDs of the project (see the guide HUD): a dark carved layout with the
 * name of who rolls on top, a vertical reel in the middle (the previous abuse dim above, the current one in a
 * highlighted row, the next one dim below) and a progress line that runs out with the animation.
 * Every row is centered in a fixed width, so nothing overlaps whatever the titles say.
 */
public class AbuseRollElement extends VerticalLayout {

    // The strips behind the titles are 256x32, exactly the size of the highlighted row.
    private static final int INNER_WIDTH = 256;
    // The client wraps text by its own units, which are half of the element units.
    private static final int TEXT_WIDTH = INNER_WIDTH / 2;
    private static final int HIGHLIGHT_HEIGHT = 32;
    private static final int PROGRESS_HEIGHT = 2;

    private final Text previous = dim();
    private final Text current = new Text()
            .setFont(Font.MINECRAFT_FIVE)
            .setScale(1.16)
            .setClientAutoSkip(TEXT_WIDTH)
            .setColor(AbstractMenu.TEXT_PRIMARY)
            .setOriginAndAlign(Relative.CENTER);
    private final Text next = dim();
    // Sits between the highlight and the text, so the strip is above the background and under the title.
    private final Container bannerSlot = new Container()
            .setSize(new V3(INNER_WIDTH, HIGHLIGHT_HEIGHT));
    private final Map<String, Image> banners = new HashMap<>();
    private String shownBanner;
    private final Rectangle progress = new Rectangle()
            .setColor(AbstractMenu.ACCENT)
            .setSize(new V3(INNER_WIDTH, PROGRESS_HEIGHT));

    public AbuseRollElement(String header) {
        setInset(14);
        setSpacing(8);
        setCarveSize(2);
        setColor(AbstractMenu.SURFACE_DIM);
        setOriginAndAlign(Relative.TOP);

        Text headerText = new Text(header)
                .setClientAutoSkip(TEXT_WIDTH)
                .setColor(AbstractMenu.TEXT_PRIMARY)
                .setOriginAndAlign(Relative.CENTER);
        Container headerRow = new Container()
                .setSize(new V3(INNER_WIDTH, Math.max(16, headerText.getScaledSizeY())))
                .addChild(headerText);

        Rectangle highlight = new Rectangle()
                .setColor(AbstractMenu.SURFACE_RAISED)
                .setSize(new V3(INNER_WIDTH, HIGHLIGHT_HEIGHT));
        Rectangle leftMark = new Rectangle()
                .setColor(AbstractMenu.ACCENT)
                .setSize(new V3(2, HIGHLIGHT_HEIGHT))
                .setOriginAndAlign(Relative.LEFT);
        Rectangle rightMark = new Rectangle()
                .setColor(AbstractMenu.ACCENT)
                .setSize(new V3(2, HIGHLIGHT_HEIGHT))
                .setOriginAndAlign(Relative.RIGHT);
        Container currentRow = new Container()
                .setSize(new V3(INNER_WIDTH, HIGHLIGHT_HEIGHT))
                .addChild(highlight, bannerSlot, leftMark, rightMark, current);

        addChild(headerRow, row(previous), currentRow, row(next), progress);
    }

    private static Text dim() {
        return new Text()
                .setClientAutoSkip(TEXT_WIDTH)
                .setColor(AbstractMenu.TEXT_HOVER)
                .setOriginAndAlign(Relative.CENTER);
    }

    private static Container row(Text text) {
        return new Container()
                .setSize(new V3(INNER_WIDTH, 18))
                .addChild(text);
    }

    /**
     * Runs the progress line out over the given time.
     */
    public void startProgress(double seconds) {
        SimpleAnimation.playSize(progress, new V3(0, PROGRESS_HEIGHT), seconds, EasingFunc.LINEAR);
    }

    /**
     * One step of the reel.
     */
    public void showReel(String previousTitle, String currentTitle, String nextTitle, String currentBanner) {
        previous.setValue(localize(previousTitle));
        current.setValue(localize(currentTitle));
        next.setValue(localize(nextTitle));
        showBanner(currentBanner);
    }

    /**
     * Puts the strip of the current title behind its text. Strips are created once and reused, the reel flips often.
     */
    private void showBanner(String banner) {
        String path = banner == null || banner.trim().isEmpty() ? null : banner;
        if (Objects.equals(path, shownBanner)) {
            return;
        }

        Image old = shownBanner == null ? null : banners.get(shownBanner);
        if (old != null) {
            bannerSlot.removeChild(old);
        }

        shownBanner = path;
        if (path != null) {
            bannerSlot.addChild(banners.computeIfAbsent(path, key ->
                    SimulatorTexture.image(SimulatorTexture.register(key))
                            .setSize(new V3(INNER_WIDTH, HIGHLIGHT_HEIGHT, 1))));
        }
    }

    /**
     * The result: the winner stays in the highlighted row in the accent color and the progress line is full.
     * It just settles, nothing flashes.
     */
    public void showWinner(String winner, String previousTitle, String nextTitle, String winnerBanner) {
        showReel(previousTitle, winner, nextTitle, winnerBanner);
        current.setColor(AbstractMenu.ACCENT_HOVER);
        progress.setColor(AbstractMenu.ACCENT_HOVER);
        progress.setSizeX(INNER_WIDTH);
    }

    private static String localize(String title) {
        return title == null ? "" : TextUtil.getLocalizedText(title);
    }

}
