package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.event.gui.ScreenDisplay;
import dev.xdark.clientapi.event.input.KeyPress;
import dev.xdark.clientapi.gui.ingame.InventoryCreativeScreen;
import dev.xdark.clientapi.gui.ingame.InventorySurvivalScreen;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import org.lwjgl.input.Keyboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Everything the arena games show the same way, from the briefing and the countdown to the results. A game adds its own things and fills
 * the cards at the bottom of the screen with {@link #setAbilities} and the cards at the left with {@link #setEffects}.
 */
public final class ArenaHudManager implements Bean {

    private final BriefingMenu briefingMenu = new BriefingMenu();
    private final TopHud topHud = new TopHud();
    private final StandingsHud standingsHud = new StandingsHud();
    private final AbilityHud abilityHud = new AbilityHud();
    private final EffectHud effectHud = new EffectHud();
    private final ControlsHud controlsHud = new ControlsHud();
    private final BannerHud bannerHud = new BannerHud();
    private final LaunchHud launchHud = new LaunchHud();
    private final BriefingHint briefingHint = new BriefingHint();
    private final ResultsHud resultsHud = new ResultsHud();

    private ArenaPayload.Briefing briefing;
    private long phaseEnd;
    private ArenaPayload.Hud hud;
    private long hudAt;
    private ArenaPayload.Results results;
    private long returnAt;
    private List<Ability> abilities = Collections.emptyList();
    private List<Effect> effects = Collections.emptyList();
    private boolean briefingShown;
    private boolean briefingReading;
    /**
     * The game is on, and the guide is read when the player asks for it.
     */
    private boolean guideReadable;
    private boolean reopenRequested;

    @Override
    public void init() {
        topHud.init();
        standingsHud.init();
        abilityHud.init(effectHud);
        controlsHud.init();
        bannerHud.init();
        launchHud.init();
        briefingHint.init();
        resultsHud.init();
        MessageService.registerListener(ArenaPayload.Briefing.class, ArenaPayload.BRIEFING,
                payload -> Enginex.getMinecraft().execute(() -> onBriefing(payload)));
        MessageService.registerListener(ArenaPayload.Hud.class, ArenaPayload.HUD,
                payload -> Enginex.getMinecraft().execute(() -> onHud(payload)));
        MessageService.registerListener(ArenaPayload.Banner.class, ArenaPayload.BANNER,
                payload -> Enginex.getMinecraft().execute(
                        () -> banner(payload.getText(), payload.getStyle(), payload.getMillis())));
        MessageService.registerListener(ArenaPayload.Feed.class, ArenaPayload.FEED,
                payload -> Enginex.getMinecraft().execute(
                        () -> standingsHud.post(ArenaElements.localize(payload.getText()), payload.getStyle())));
        MessageService.registerListener(ArenaPayload.Results.class, ArenaPayload.RESULTS,
                payload -> Enginex.getMinecraft().execute(() -> onResults(payload)));
        // There is nothing to keep in the inventory on the events, the hotbar is all there is: the screen of the
        // inventory is not shown, whatever the key it is opened with, in any game mode.
        Enginex.registerEvent(ScreenDisplay.class, event -> {
            if (event.getScreen() instanceof InventorySurvivalScreen || event.getScreen() instanceof InventoryCreativeScreen) {
                event.setCancelled(true);
            }
        });
        Enginex.registerEvent(KeyPress.class, event -> {
            if (event.getKey() != Keyboard.KEY_TAB || Enginex.getScreen() != null || briefing == null) {
                return;
            }
            if (briefingReading && briefingMenu.isClosedByPlayer()) {
                reopenRequested = true;
                event.setCancelled(true);
            } else if (guideReadable) {
                // The player list is not wanted here, TAB shows the controls while it is held.
                event.setCancelled(true);
            }
        });
        Enginex.registerEvent(GameTickPre.class, event -> tick());
    }

    /**
     * Shows a short message in the upper half of the screen.
     *
     * @param style one of the styles of {@link ArenaPayload}
     */
    public void banner(String text, String style, long millis) {
        bannerHud.banner(ArenaElements.localize(text), style, millis);
    }

    /**
     * Moves the messages down under a HUD of the game that takes the top of the screen.
     *
     * @param bottom where that HUD ends, from the top of the screen
     */
    public void placeBannersBelow(double bottom) {
        bannerHud.setTop(bottom + ArenaElements.GAP);
    }

    /**
     * Puts the messages back to their own place under the clock.
     */
    public void placeBannersAtTop() {
        bannerHud.setTop(BannerHud.TOP);
    }

    /**
     * The cards at the bottom of the screen, from the top. An empty list takes them away.
     */
    public void setAbilities(List<Ability> abilities) {
        this.abilities = new ArrayList<>(abilities);
    }

    /**
     * The squares on the line of the abilities, from the left: what is on the player for a while. An empty list takes them
     * away.
     */
    public void setEffects(List<Effect> effects) {
        this.effects = new ArrayList<>(effects);
    }

    private void onBriefing(ArenaPayload.Briefing payload) {
        briefing = payload;
        phaseEnd = System.currentTimeMillis() + payload.getMillisLeft();
        briefingMenu.render(payload);
        controlsHud.render(payload.getGuide().getControls());
        tick();
    }

    private void onHud(ArenaPayload.Hud payload) {
        hud = payload;
        hudAt = System.currentTimeMillis();
        standingsHud.render(payload.getStandings(), payload.getStats());
        tick();
    }

    private void onResults(ArenaPayload.Results payload) {
        results = payload;
        returnAt = System.currentTimeMillis() + payload.getReturnIn();
        resultsHud.show(payload);
        tick();
    }

    private void tick() {
        if (Enginex.getMinecraft().getPlayer() == null || briefing == null && results == null) {
            return;
        }

        long now = System.currentTimeMillis();
        String phase = results != null || briefing == null ? "" : briefing.getPhase();
        boolean reading = ArenaPayload.PHASE_WAITING.equals(phase) || ArenaPayload.PHASE_BRIEFING.equals(phase);
        boolean launching = ArenaPayload.PHASE_LAUNCH.equals(phase);
        boolean playing = ArenaPayload.PHASE_PLAYING.equals(phase);
        long left = Math.max(0, phaseEnd - now);
        guideReadable = launching || playing;
        controlsHud.setVisible(guideReadable && Enginex.getScreen() == null && Keyboard.isKeyDown(Keyboard.KEY_TAB));
        updateBriefing(reading, ArenaPayload.PHASE_WAITING.equals(phase), left);

        boolean watching = hud != null && hud.getNote() != null && !hud.getNote().isEmpty();
        topHud.setVisible(playing && hud != null);
        standingsHud.setVisible(playing && hud != null);
        standingsHud.tick();
        if (playing && hud != null) {
            topHud.render(hud.getTimeLeft() <= 0 ? 0 : Math.max(1, hud.getTimeLeft() - (now - hudAt)),
                    hud.getHeadline());
        }
        effectHud.setVisible(playing && !watching);
        if (playing) {
            effectHud.render(effects);
        }
        abilityHud.setVisible(playing);
        if (playing) {
            abilityHud.render(watching
                    ? Collections.singletonList(
                            new Ability(ArenaElements.localize(hud.getNote()), "", 0, AbstractMenu.TEXT_HOVER))
                    : abilities);
        }
        launchHud.tick(launching, left, briefing == null ? 0 : briefing.getMillisTotal());
        bannerHud.tick();
        if (results != null) {
            resultsHud.tick(Math.max(0, returnAt - now), results.getReturnIn());
        }
    }

    /**
     * The briefing stays on the screen while it is time to read it, unless the player closed it with its key: then the
     * time and the key that opens it again are shown at the top. Anything else that closes it, it comes back.
     */
    private void updateBriefing(boolean reading, boolean waiting, long left) {
        briefingReading = reading;
        if (reading) {
            briefingMenu.renderTimer(waiting, left, briefing.getMillisTotal());
            if (reopenRequested) {
                reopenRequested = false;
                briefingMenu.forgetClosed();
            }
            if (Enginex.getScreen() == null && !briefingMenu.isClosedByPlayer()) {
                briefingMenu.open();
                briefingShown = true;
            }
            briefingHint.tick(briefingMenu.isClosedByPlayer(), BriefingMenu.timerText(waiting, left),
                    briefing.getMillisTotal() <= 0 ? 0 : left / (double) briefing.getMillisTotal());
        } else {
            reopenRequested = false;
            briefingMenu.forgetClosed();
            briefingHint.tick(false, "", 0);
            if (briefingShown) {
                briefingShown = false;
                if (Enginex.getCurrentScreen() == briefingMenu) {
                    briefingMenu.close();
                }
            }
        }
    }

}
