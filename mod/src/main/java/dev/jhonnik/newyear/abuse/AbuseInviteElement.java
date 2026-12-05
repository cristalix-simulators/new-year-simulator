package dev.jhonnik.newyear.abuse;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.render.font.Font;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.animation.easing.EasingFunc;
import gg.cristalix.enginex.animation.simple.SimpleAnimation;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.util.TextUtil;

/**
 * Registration card, built like the other HUDs of the project: the banner, the title, what it is about, a line that
 * runs out with the registration, how many are registered with the time left on one row, and the button with the key.
 *
 * <p>A registered player sees it clearly: the title gets a check mark, the frame and the line turn green, and the
 * button now offers what the key does next, leaving the list.
 */
public class AbuseInviteElement extends VerticalLayout {

    private static final String CHECK_MARK = "\uE3F2";
    private static final String PLAYERS_ICON = "\uE0F7";
    private static final String KEY_COLOR = "§6";
    private static final String RESET = "§r";
    private static final int INNER_WIDTH = 250;
    // The client wraps text by its own units, which are half of the element units.
    private static final int TEXT_WIDTH = INNER_WIDTH / 2;
    private static final int PROGRESS_HEIGHT = 2;
    private static final int ROW_HEIGHT = 16;
    private static final int BUTTON_HEIGHT = 38;
    // The banner textures are 512x256, twice as wide as tall.
    private static final double BANNER_RATIO = 2;
    private static final double NUDGE_DISTANCE = 14;
    private static final double NUDGE_SECONDS = 0.3;

    private final Text secondsText = new Text()
            .setColor(Palette.YELLOW_LIGHT)
            .setOriginAndAlign(Relative.RIGHT);
    private int shownSeconds = -1;

    /**
     * @param registered       whether the player is registered
     * @param playersCount     how many are registered
     * @param keyName          the name of the key that does what the button does
     * @param hint             what the button does
     * @param remainingSeconds time left of the registration
     * @param totalSeconds     whole length of the registration, the line starts at the part that is left
     * @param banner           picture on top of the card, 512x256, {@code null} or empty for none
     * @param onPress          the button was clicked
     */
    public AbuseInviteElement(String title, String description, boolean registered, int playersCount, String keyName,
                              String hint, double remainingSeconds, double totalSeconds, String banner,
                              Runnable onPress) {
        setInset(14);
        setSpacing(10);
        setCarveSize(4);
        setColor(AbstractMenu.SURFACE_DIM);
        setOutlineColor(registered ? AbstractMenu.SUCCESS : AbstractMenu.OUTLINE_MUTED);
        setOriginAndAlign(Relative.RIGHT);
        setChildOrigin(Relative.TOP_LEFT);

        if (banner != null && !banner.trim().isEmpty()) {
            addChild(SimulatorTexture.image(SimulatorTexture.register(banner))
                    .setSize(new V3(INNER_WIDTH, INNER_WIDTH / BANNER_RATIO, 1)));
        }

        String name = TextUtil.getLocalizedText(title);
        addChild(new Text(registered ? CHECK_MARK + " " + name : name)
                .setFont(Font.MINECRAFT_FIVE)
                .setScale(1.16)
                .setClientAutoSkip(TEXT_WIDTH)
                .setColor(registered ? AbstractMenu.SUCCESS_HOVER : AbstractMenu.ACCENT_HOVER));

        if (description != null && !description.isEmpty()) {
            addChild(new Text(TextUtil.getLocalizedText(description))
                    .setClientAutoSkip(TEXT_WIDTH)
                    .setColor(AbstractMenu.TEXT_PRIMARY));
        }

        addChild(progressLine(registered, remainingSeconds, totalSeconds));

        Text countText = new Text(PLAYERS_ICON + " " + playersCount)
                .setColor(AbstractMenu.TEXT_HOVER)
                .setOriginAndAlign(Relative.LEFT);
        addChild(new Container()
                .setSize(new V3(INNER_WIDTH, ROW_HEIGHT))
                .addChild(countText, secondsText));

        Button button = new Button(KEY_COLOR + "[" + keyName + "]" + RESET + "  " + hint,
                registered ? AbstractMenu.REMOVE_BUTTON : AbstractMenu.PRIMARY_BUTTON);
        button.setSize(new V3(INNER_WIDTH, BUTTON_HEIGHT));
        button.registerEvent(ButtonLeftActionEvent.class, event -> onPress.run());
        addChild(button);

        setSecondsLeft((int) Math.ceil(remainingSeconds));
    }

    /**
     * The divider of the card is also the time of the registration: the bright part runs out.
     */
    private static Container progressLine(boolean registered, double remainingSeconds, double totalSeconds) {
        // Registering or leaving builds the card again, the line must continue where it was and not start over.
        double leftPart = totalSeconds <= 0 ? 1 : Math.max(0, Math.min(1, remainingSeconds / totalSeconds));
        Rectangle track = new Rectangle()
                .setColor(registered ? AbstractMenu.SUCCESS_MUTED : AbstractMenu.SURFACE_DIVIDER)
                .setSize(new V3(INNER_WIDTH, PROGRESS_HEIGHT));
        Rectangle progress = new Rectangle()
                .setColor(registered ? AbstractMenu.SUCCESS : AbstractMenu.ACCENT)
                .setSize(new V3(INNER_WIDTH * leftPart, PROGRESS_HEIGHT));
        SimpleAnimation.playSize(progress, new V3(0, PROGRESS_HEIGHT), remainingSeconds, EasingFunc.LINEAR);
        return new Container()
                .setSize(new V3(INNER_WIDTH, PROGRESS_HEIGHT))
                .addChild(track, progress);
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
