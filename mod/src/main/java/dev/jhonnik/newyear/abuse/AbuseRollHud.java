package dev.jhonnik.newyear.abuse;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.player.hud.TopHud;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.util.MathUtil;
import gg.cristalix.enginex.render.context.type.PostOverlay;
import gg.cristalix.enginex.util.TextUtil;

import java.util.List;

/**
 * Roulette shown to every player right below the top HUD: the card slides in, the reel flips fast and then slower
 * and lands on the winner, the winner settles in the accent color for a moment and the card slides out again.
 * Optional: a mod opts in by registering this bean.
 */
public class AbuseRollHud implements Bean {

    private static final double GAP_BELOW_TOP_HUD = 8;
    private static final double MIN_TOP = 48;
    private static final double SLIDE_DISTANCE = 220;
    private static final double SHOW_SECONDS = 0.35;
    private static final double HIDE_SECONDS = 0.3;
    private static final int FRAMES = 30;
    private static final long RESULT_HOLD_MILLIS = 3500;

    private final String headerKey;
    private final String anonymousHeaderKey;
    private final TopHud topHud;

    private Container container;
    private AbuseRollElement element;

    private List<String> titles;
    private List<String> banners;
    private int winnerIndex;
    private long startTime;
    private long durationMillis;
    private int shownFrame;
    private boolean finished;
    private boolean hiding;

    /**
     * @param headerKey          i18n key of the header, its argument is the player who spun
     * @param anonymousHeaderKey i18n key of the header when nobody is known
     * @param topHud             the top HUD, the card sits below it
     */
    public AbuseRollHud(String headerKey, String anonymousHeaderKey, TopHud topHud) {
        this.headerKey = headerKey;
        this.anonymousHeaderKey = anonymousHeaderKey;
        this.topHud = topHud;
    }

    @Override
    public void init() {
        container = new Container()
                .setSize(new V3(1, 1))
                .setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, MIN_TOP));
        container.setSkipRenderWhenDebugInfoOpen(true);
        container.setSkipRenderWhenPlayerListOpen(true);

        MessageService.registerListener(AbuseRollClientPayload.class, AbuseRollClientPayload.CHANNEL, this::onRoll);
        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.getMinecraft().execute(() -> PostOverlay.add(container));
    }

    private void onRoll(AbuseRollClientPayload payload) {
        remove();
        if (payload.getTitles() == null || payload.getTitles().isEmpty()
                || payload.getWinnerIndex() < 0 || payload.getWinnerIndex() >= payload.getTitles().size()) {
            return;
        }

        this.titles = payload.getTitles();
        this.banners = payload.getBanners();
        this.winnerIndex = payload.getWinnerIndex();
        this.durationMillis = Math.max(1, payload.getDurationMillis());
        this.startTime = System.currentTimeMillis();
        this.shownFrame = -1;
        this.finished = false;
        this.hiding = false;

        String name = payload.getInitiatorName();
        String header = name == null || name.isEmpty()
                ? SimulatorI18n.of(anonymousHeaderKey)
                : SimulatorI18n.of(headerKey, name);

        element = new AbuseRollElement(TextUtil.getLocalizedText(header));
        element.setPosY(-SLIDE_DISTANCE);
        container.addChild(element);
        showReel(0);
        element.startProgress(durationMillis / 1000.0);

        Animation.play(element, "show", SHOW_SECONDS, Animation.DEFAULT_OUT_ANIMATION,
                (card, progress) -> card.setPosY(MathUtil.lerp(-SLIDE_DISTANCE, 0, progress)));
    }

    private void tick() {
        if (element == null) {
            return;
        }

        double topHudBottom = topHud.getPos().getY() + topHud.getSizeY() + GAP_BELOW_TOP_HUD;
        container.setPos(new V3(0, Math.max(MIN_TOP, topHudBottom)));

        long elapsed = System.currentTimeMillis() - startTime;
        if (elapsed >= durationMillis) {
            if (!finished) {
                finished = true;
                showResult();
            }
            if (elapsed - durationMillis >= RESULT_HOLD_MILLIS && !hiding) {
                hideAnimated();
            }
            return;
        }

        // Frame times follow (i / FRAMES)^2 of the duration: fast flips first, slow flips at the end.
        int frame = (int) (FRAMES * Math.sqrt((double) elapsed / durationMillis));
        if (frame != shownFrame) {
            shownFrame = frame;
            showReel(frame);
        }
    }

    private void showResult() {
        int size = titles.size();
        String previous = size > 1 ? titles.get(Math.floorMod(winnerIndex - 1, size)) : null;
        String next = size > 1 ? titles.get(Math.floorMod(winnerIndex + 1, size)) : null;
        element.showWinner(titles.get(winnerIndex), previous, next, bannerAt(winnerIndex));
    }

    /**
     * The strip of the title with this index, {@code null} when the server sent none.
     */
    private String bannerAt(int index) {
        return banners != null && index < banners.size() ? banners.get(index) : null;
    }

    /**
     * The last frame lands on the winner, every earlier one steps one title back along the list.
     */
    private void showReel(int frame) {
        int size = titles.size();
        int index = Math.floorMod(winnerIndex - (FRAMES - frame), size);
        String previous = size > 1 ? titles.get(Math.floorMod(index - 1, size)) : null;
        String next = size > 1 ? titles.get(Math.floorMod(index + 1, size)) : null;
        element.showReel(previous, titles.get(index), next, bannerAt(index));
    }

    private void hideAnimated() {
        hiding = true;
        AbuseRollElement leaving = element;
        Animation.play(leaving, "hide", HIDE_SECONDS, Animation.DEFAULT_IN_ANIMATION,
                (card, progress) -> card.setPosY(MathUtil.lerp(0, -SLIDE_DISTANCE, progress))
        ).onComplete(card -> {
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
