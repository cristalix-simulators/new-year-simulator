package dev.jhonnik.newyear.abuse;

import dev.jhonnik.newyear.ui.HudContainer;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.util.TextUtil;

/**
 * Roulette shown to every player right below the top HUD: the card slides in, the reel runs fast and then slower and
 * stops on the won event. A moment later the card slides out and the won event is shown in the middle of the screen
 * with its sound.
 * Optional: a mod opts in by registering this bean.
 */
public class AbuseRollHud implements Bean {

    private static final double GAP_BELOW_TOP_HUD = 8;
    private static final double MIN_TOP = 48;
    private static final double SLIDE_DISTANCE = 120;
    private static final double SHOW_SECONDS = 0.35;
    private static final double HIDE_SECONDS = 0.3;
    /**
     * How long the stopped reel is seen before the card makes way for the splash of the won event.
     */
    private static final long RESULT_HOLD_MILLIS = 800;

    private final String headerKey;
    private final String anonymousHeaderKey;
    private final TopHud topHud;
    private final HudContainer container = new HudContainer();
    private final AbuseStartSplash splash;

    private AbuseRollElement element;
    private String winnerTitle;
    private String winnerBanner;
    private String description;
    private String sound;
    private long startTime;
    private long durationMillis;
    private boolean finished;
    private boolean hiding;

    /**
     * @param headerKey          i18n key of the header, its argument is the player who spun
     * @param anonymousHeaderKey i18n key of the header when nobody is known
     * @param splashLabelKey     i18n key of the label over the won event in the middle of the screen
     * @param topHud             the top HUD, the card sits below it
     */
    public AbuseRollHud(String headerKey, String anonymousHeaderKey, String splashLabelKey, TopHud topHud) {
        this.headerKey = headerKey;
        this.anonymousHeaderKey = anonymousHeaderKey;
        this.topHud = topHud;
        this.splash = new AbuseStartSplash(splashLabelKey);
    }

    @Override
    public void init() {
        container.setSize(new V3(1, 1));
        container.setOriginAndAlign(Relative.TOP);
        container.setPos(new V3(0, MIN_TOP));
        container.registerEvent(PreTransformEvent.class, event -> frame());
        splash.init();

        MessageService.registerListener(AbuseRollClientPayload.class, AbuseRollClientPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> onRoll(payload)));
        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.getMinecraft().execute(() -> PostOverlay.add(container));
    }

    private void onRoll(AbuseRollClientPayload payload) {
        remove();
        splash.clear();
        if (payload.getTitles() == null || payload.getTitles().isEmpty()
                || payload.getWinnerIndex() < 0 || payload.getWinnerIndex() >= payload.getTitles().size()) {
            return;
        }

        int winner = payload.getWinnerIndex();
        winnerTitle = payload.getTitles().get(winner);
        winnerBanner = payload.getBanners() != null && winner < payload.getBanners().size()
                ? payload.getBanners().get(winner) : null;
        description = payload.getWinnerDescription();
        sound = payload.getWinnerSound();
        durationMillis = Math.max(1, payload.getDurationMillis());
        startTime = System.currentTimeMillis();
        finished = false;
        hiding = false;

        String name = payload.getInitiatorName();
        String header = name == null || name.isEmpty()
                ? SimulatorI18n.of(anonymousHeaderKey)
                : SimulatorI18n.of(headerKey, name);

        element = new AbuseRollElement(TextUtil.getLocalizedText(header), payload.getTitles(), payload.getBanners(),
                payload.getWinnerIndex());
        element.setPosY(-SLIDE_DISTANCE);
        element.setAlpha(0);
        container.addChild(element);

        Animation.play(element, "show", SHOW_SECONDS, Animation.DEFAULT_OUT_ANIMATION, (card, progress) -> {
            card.setPosY(MathUtil.lerp(-SLIDE_DISTANCE, 0, progress));
            card.setAlpha(progress);
        });
    }

    /**
     * Every drawn frame: the reel moves smoothly.
     */
    private void frame() {
        if (element != null && !finished) {
            element.update((System.currentTimeMillis() - startTime) / (double) durationMillis);
        }
    }

    private void tick() {
        if (element == null) {
            return;
        }

        double topHudBottom = topHud.getPos().getY() + topHud.getSizeY() + GAP_BELOW_TOP_HUD;
        container.setPos(new V3(0, Math.max(MIN_TOP, topHudBottom)));

        long over = System.currentTimeMillis() - startTime - durationMillis;
        if (over >= 0 && !finished) {
            finished = true;
            element.showWinner();
        }
        if (over >= RESULT_HOLD_MILLIS && !hiding) {
            hideAnimated();
            splash.show(winnerTitle, winnerBanner, description, sound);
        }
    }

    private void hideAnimated() {
        hiding = true;
        AbuseRollElement leaving = element;
        Animation.play(leaving, "hide", HIDE_SECONDS, Animation.DEFAULT_IN_ANIMATION, (card, progress) -> {
            card.setPosY(MathUtil.lerp(0, -SLIDE_DISTANCE, progress));
            card.setAlpha(1 - progress);
        }).onComplete(card -> {
            if (element == leaving) {
                remove();
            }
        });
    }

    private void remove() {
        if (element != null) {
            container.removeChild(element);
        }
        element = null;
    }

}
