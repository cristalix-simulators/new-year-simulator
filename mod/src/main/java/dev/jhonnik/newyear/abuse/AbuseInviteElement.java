package dev.jhonnik.newyear.abuse;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.util.TextUtil;

/**
 * Registration card, built like the other HUDs of the project (see the guide HUD): the title, what it is about, a
 * divider, the key with what it does and the time left on one row, and a progress line that runs out with the
 * registration.
 *
 * <p>A registered player sees it clearly: the frame and the progress line turn green, the title turns green with a
 * check mark, and the key now says what it does next, leaving the list.
 */
public class AbuseInviteElement extends VerticalLayout {

    private static final int INNER_WIDTH = 250;
    // The client wraps text by its own units, which are half of the element units.
    private static final int TEXT_WIDTH = INNER_WIDTH / 2;
    private static final int PROGRESS_HEIGHT = 2;
    // The banner textures are 512x256, twice as wide as tall.
    private static final double BANNER_RATIO = 2;
    private static final double NUDGE_DISTANCE = 14;
    private static final double NUDGE_SECONDS = 0.3;

    private final Text secondsText = new Text()
            .setColor(AbstractMenu.TEXT_PRIMARY)
            .setOriginAndAlign(Relative.RIGHT);
    private int shownSeconds = -1;

    /**
     * @param registered      whether the player is registered
     * @param registeredText  the line that says so, shown when registered
     * @param playersText      how many are registered and how many places there are, {@code null} when unknown
     * @param remainingSeconds time left of the registration
     * @param totalSeconds     whole length of the registration, the progress line starts at the part that is left
     * @param banner           picture on top of the card, 512x256, {@code null} or empty for none
     */
    public AbuseInviteElement(String title, String description, boolean registered, String registeredText,
                              String playersText, String keyName, String hint, double remainingSeconds, double totalSeconds,
                              String banner) {
        setInset(14);
        setSpacing(10);
        setCarveSize(2);
        setColor(AbstractMenu.SURFACE_DIM);
        setOutlineColor(registered ? AbstractMenu.SUCCESS : AbstractMenu.OUTLINE_MUTED);
        setOriginAndAlign(Relative.RIGHT);

        if (banner != null && !banner.trim().isEmpty()) {
            addChild(SimulatorTexture.image(SimulatorTexture.register(banner))
                    .setSize(new V3(INNER_WIDTH, INNER_WIDTH / BANNER_RATIO, 1)));
        }

        Text titleText = new Text(TextUtil.getLocalizedText(title))
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.16)
                .setClientAutoSkip(TEXT_WIDTH)
                .setColor(registered ? AbstractMenu.SUCCESS_HOVER : AbstractMenu.ACCENT_HOVER);
        addChild(titleText);

        if (description != null && !description.isEmpty()) {
            addChild(new Text(TextUtil.getLocalizedText(description))
                    .setClientAutoSkip(TEXT_WIDTH)
                    .setColor(AbstractMenu.TEXT_PRIMARY));
        }

        addChild(new Rectangle()
                .setColor(registered ? AbstractMenu.SUCCESS_MUTED : AbstractMenu.SURFACE_DIVIDER)
                .setSize(new V3(INNER_WIDTH, 1)));

        if (playersText != null) {
            addChild(new Text(playersText)
                    .setClientAutoSkip(TEXT_WIDTH)
                    .setColor(AbstractMenu.TEXT_PRIMARY));
        }

        if (registered) {
            addChild(new Text("\uE3F2 " + registeredText)
                    .setClientAutoSkip(TEXT_WIDTH)
                    .setColor(AbstractMenu.SUCCESS_HOVER));
        }

        // The key name already comes as a key icon, no extra frame around it, and it stays quiet.
        Text keyText = new Text(keyName)
                .setColor(AbstractMenu.TEXT_HOVER);

        Text hintText = new Text(hint)
                .setColor(AbstractMenu.TEXT_PRIMARY);
        HorizontalLayout keyAndHint = new HorizontalLayout()
                .setSpacing(8)
                .addChild(keyText, hintText);
        keyAndHint.setOriginAndAlign(Relative.LEFT);

        Container keyRow = new Container()
                .setSize(new V3(INNER_WIDTH, 24))
                .addChild(keyAndHint, secondsText);
        addChild(keyRow);

        // Registering or leaving builds the card again, the line must continue where it was and not start over.
        double leftPart = totalSeconds <= 0 ? 1 : Math.max(0, Math.min(1, remainingSeconds / totalSeconds));
        Rectangle progress = new Rectangle()
                .setColor(registered ? AbstractMenu.SUCCESS : AbstractMenu.ACCENT)
                .setSize(new V3(INNER_WIDTH * leftPart, PROGRESS_HEIGHT));
        addChild(progress);
        SimpleAnimation.playSize(progress, new V3(0, PROGRESS_HEIGHT), remainingSeconds, EasingFunc.LINEAR);

        setSecondsLeft((int) Math.ceil(remainingSeconds));
    }

    /**
     * A short slide in from the right, played when the player has just registered.
     */
    public void playRegisteredEffect() {
        Animation.play(this, "registered", NUDGE_SECONDS, Animation.DEFAULT_OUT_ANIMATION,
                (card, progress) -> card.setPosX(MathUtil.lerp(NUDGE_DISTANCE, 0, progress)));
    }

    public void setSecondsLeft(int seconds) {
        if (seconds == shownSeconds) {
            return;
        }
        shownSeconds = seconds;
        secondsText.setValue(seconds / 60 + ":" + String.format("%02d", seconds % 60));
    }

}
