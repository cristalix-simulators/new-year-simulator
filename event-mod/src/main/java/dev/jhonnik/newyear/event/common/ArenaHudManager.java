package dev.jhonnik.newyear.event.common;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Everything the arena games show the same way, from the briefing to the results. A game adds its own things and fills
 * the cards at the bottom of the screen with {@link #setAbilities}.
 */
public final class ArenaHudManager implements Bean {

    private final BriefingMenu briefingMenu = new BriefingMenu();
    private final ControlsHud controlsHud = new ControlsHud();
    private final TopHud topHud = new TopHud();
    private final StandingsHud standingsHud = new StandingsHud();
    private final AbilityHud abilityHud = new AbilityHud();
    private final BannerHud bannerHud = new BannerHud();
    private final ResultsHud resultsHud = new ResultsHud();

    private ArenaPayload.Briefing briefing;
    private long phaseEnd;
    private ArenaPayload.Hud hud;
    private long hudAt;
    private ArenaPayload.Results results;
    private long returnAt;
    private List<Ability> abilities = Collections.emptyList();
    private boolean briefingShown;

    @Override
    public void init() {
        controlsHud.init();
        topHud.init();
        standingsHud.init();
        abilityHud.init();
        bannerHud.init();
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
                        () -> standingsHud.post(ArenaElements.localize(payload.getText()))));
        MessageService.registerListener(ArenaPayload.Results.class, ArenaPayload.RESULTS,
                payload -> Enginex.getMinecraft().execute(() -> onResults(payload)));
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
     * The cards at the bottom of the screen, from the top. An empty list takes them away.
     */
    public void setAbilities(List<Ability> abilities) {
        this.abilities = new ArrayList<>(abilities);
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
        updateBriefing(reading, ArenaPayload.PHASE_WAITING.equals(phase), left);

        boolean watching = hud != null && hud.getNote() != null && !hud.getNote().isEmpty();
        controlsHud.setVisible((launching || playing) && !watching);
        topHud.setVisible(playing && hud != null);
        standingsHud.setVisible(playing && hud != null);
        standingsHud.tick();
        if (playing && hud != null) {
            topHud.render(hud.getTimeLeft() <= 0 ? 0 : Math.max(1, hud.getTimeLeft() - (now - hudAt)),
                    hud.getHeadline());
        }
        abilityHud.setVisible(playing);
        if (playing) {
            abilityHud.render(watching
                    ? Collections.singletonList(
                            new Ability(ArenaElements.localize(hud.getNote()), "", 0, AbstractMenu.TEXT_HOVER, false))
                    : abilities);
        }
        bannerHud.tick(launching ? (left + 999) / 1000 : 0);
        if (results != null) {
            resultsHud.tick(Math.max(0, returnAt - now), results.getReturnIn());
        }
    }

    /**
     * The briefing stays on the screen while it is time to read it: whatever closes it, it comes back.
     */
    private void updateBriefing(boolean reading, boolean waiting, long left) {
        if (reading) {
            briefingMenu.renderTimer(waiting, left, briefing.getMillisTotal());
            if (Enginex.getScreen() == null) {
                briefingMenu.open();
                briefingShown = true;
            }
        } else if (briefingShown) {
            briefingShown = false;
            if (Enginex.getCurrentScreen() == briefingMenu) {
                briefingMenu.close();
            }
        }
    }

}
