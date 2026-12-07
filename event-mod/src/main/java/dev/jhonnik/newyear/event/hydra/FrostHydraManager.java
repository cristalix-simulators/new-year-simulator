package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.ArenaHudManager;
import dev.jhonnik.newyear.event.common.Effect;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.event.render.OrientCamera;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;
import gg.cristalix.enginex.util.TextUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The client side of the hydra fight: the turning of the hydra, the bars of the player, the map, the bar of the health of
 * the hydra and the zones of its attacks. The server sends the state, the times are counted down and the movements are smoothed here in between.
 */
public final class FrostHydraManager implements Bean {

    /**
     * How fast the hydra comes to the yaw of the server, a second.
     */
    private static final double TURN_RATE = 8;
    private static final double MAX_FRAME = 0.1;
    /**
     * The model is huge, it is drawn from as far as the arena reaches.
     */
    private static final double MODEL_DISTANCE = 1024;
    private static final long BANNER_MILLIS = 3500;
    private static final String[] PHASES = {
            NewYearI18n.FROST_HYDRA_PHASE_1, NewYearI18n.FROST_HYDRA_PHASE_2, NewYearI18n.FROST_HYDRA_PHASE_3
    };

    private static final String[] BUFFS = {"SWEATER", "VOLLEY", "SLED", "WARMTH", "FLURRY"};
    private static final String[] BUFF_INFO = {
            NewYearI18n.FROST_HYDRA_HUD_SWEATER_INFO, NewYearI18n.FROST_HYDRA_HUD_VOLLEY_INFO,
            NewYearI18n.FROST_HYDRA_HUD_SLED_INFO, NewYearI18n.FROST_HYDRA_HUD_WARMTH_INFO,
            NewYearI18n.FROST_HYDRA_HUD_FLURRY_INFO
    };
    private static final String[] BUFF_NAMES = {
            NewYearI18n.FROST_HYDRA_HUD_SWEATER, NewYearI18n.FROST_HYDRA_HUD_VOLLEY, NewYearI18n.FROST_HYDRA_HUD_SLED,
            NewYearI18n.FROST_HYDRA_HUD_WARMTH, NewYearI18n.FROST_HYDRA_HUD_FLURRY
    };

    private final ArenaHudManager arenaHud;
    private final FrostHydraBossHud bossHud = new FrostHydraBossHud();
    private final FrostHud frostHud = new FrostHud();
    private final FrostVignette vignette = new FrostVignette();
    private final FrostHydraZones zones = new FrostHydraZones(() -> this.yaw, () -> this.bossHud.bottom());
    private final FrostHydraRadar radar = new FrostHydraRadar(zones, () -> this.yaw);
    private FrostHydraPayload.Hud state;
    private long receivedAt;
    private FrostHydraPayload.Boss boss;
    private float yaw;
    private WorldBedrockModel model;
    private ModelDisplay shown;
    private long frameAt;

    public FrostHydraManager(ArenaHudManager arenaHud) {
        this.arenaHud = arenaHud;
    }

    @Override
    public void init() {
        vignette.init();
        radar.init();
        bossHud.init();
        frostHud.init();
        zones.init();
        MessageService.registerListener(FrostHydraPayload.Zone.class, FrostHydraPayload.ZONE,
                payload -> Enginex.getMinecraft().execute(() -> zones.apply(payload)));
        MessageService.registerListener(FrostHydraPayload.Boss.class, FrostHydraPayload.BOSS,
                payload -> Enginex.getMinecraft().execute(() -> onBoss(payload)));
        MessageService.registerListener(FrostHydraPayload.Radar.class, FrostHydraPayload.RADAR,
                payload -> Enginex.getMinecraft().execute(() -> radar.render(state == null ? null : payload)));
        Enginex.registerEvent(OrientCamera.class, event -> frame());
        MessageService.registerListener(FrostHydraPayload.Hud.class, FrostHydraPayload.HUD,
                payload -> Enginex.getMinecraft().execute(() -> onHud(payload)));
        Enginex.registerEvent(GameTickPre.class, event -> {
            render();
            zones.tick(state != null && state.getFrozenFor() > System.currentTimeMillis() - receivedAt);
        });
    }

    private void onHud(FrostHydraPayload.Hud payload) {
        state = payload.isActive() ? payload : null;
        receivedAt = System.currentTimeMillis();
        if (state == null) {
            radar.render(null);
            frostHud.setVisible(false);
            vignette.setFrost(0);
            arenaHud.setAbilities(Collections.emptyList());
            arenaHud.setEffects(Collections.emptyList());
        }
        render();
    }

    private void onBoss(FrostHydraPayload.Boss payload) {
        FrostHydraPayload.Boss before = boss;
        boss = payload.isActive() ? payload : null;
        showModel(boss);
        if (boss == null) {
            bossHud.setVisible(false);
            zones.clear();
            return;
        }
        if (before == null) {
            yaw = boss.getYaw();
        } else if (boss.getPhase() > before.getPhase()) {
            arenaHud.banner(SimulatorI18n.of(NewYearI18n.FROST_HYDRA_BOSS_PHASE, boss.getPhase(),
                    phaseName(boss.getPhase())), ArenaPayload.STYLE_DANGER, BANNER_MILLIS);
        }
        bossHud.setVisible(boss.isBar());

        String status = "";
        Color statusColor = AbstractMenu.TEXT_PRIMARY;
        double charged = -1;
        if (boss.isStunned()) {
            status = text(NewYearI18n.FROST_HYDRA_BOSS_STUNNED);
            statusColor = Palette.YELLOW_LIGHT;
        } else if (boss.getInterruptNeed() > 0) {
            status = text(NewYearI18n.FROST_HYDRA_BOSS_INTERRUPT, boss.getInterruptHits(), boss.getInterruptNeed());
            statusColor = AbstractMenu.DANGER_HOVER;
            charged = (double) boss.getInterruptHits() / boss.getInterruptNeed();
        } else if (boss.isShielded()) {
            status = text(NewYearI18n.FROST_HYDRA_BOSS_SHIELD);
            statusColor = AbstractMenu.ACCENT_HOVER;
        }
        bossHud.render(text(NewYearI18n.FROST_HYDRA_BOSS_NAME), phaseName(boss.getPhase()), boss.getHealth(),
                boss.getPhase(), boss.getSecondPhase(), boss.getThirdPhase(), status, statusColor, charged);
    }

    /**
     * The hydra is a model of the client and not an entity: a model of this size would be cut away as soon as the box
     * around its feet is out of the view, and an entity that stands still does not turn.
     */
    private void showModel(FrostHydraPayload.Boss payload) {
        if (payload == null || payload.getModel() == null || payload.getPos() == null) {
            removeModel();
            return;
        }
        ModelDisplay display = payload.getModel();
        if (model != null && shown != null && Objects.equals(shown.getPath(), display.getPath())
                && Objects.equals(shown.getTexturePath(), display.getTexturePath())
                && shown.getScale() == display.getScale()) {
            if (!Objects.equals(shown.getAnimation(), display.getAnimation())) {
                model.setAnimation(display.getAnimation());
            }
        } else {
            removeModel();
            model = WorldCompoundDisplay.createModel(display);
            model.setInteractive(false);
            model.setEnableFrustumCulling(false);
            model.setWorldRenderDistance(MODEL_DISTANCE);
            WorldContext.get().addChild(model);
        }
        shown = display;
        model.setPos(new V3(payload.getPos()[0], payload.getPos()[1], payload.getPos()[2]));
    }

    private void removeModel() {
        if (model == null) {
            return;
        }
        WorldContext.get().removeChild(model);
        if (model.getModel() != null) {
            model.getModel().resetContext(model.getRenderId());
        }
        model = null;
        shown = null;
    }

    private static String phaseName(int phase) {
        return TextUtil.getLocalizedText(PHASES[Math.max(0, Math.min(PHASES.length - 1, phase - 1))]);
    }

    /**
     * Every frame: the hydra and the arrow of the radar turn smoothly.
     */
    private void frame() {
        long now = System.currentTimeMillis();
        double seconds = Math.min(MAX_FRAME, (now - frameAt) / 1000.0);
        frameAt = now;
        vignette.frame(seconds);
        if (boss == null) {
            return;
        }

        bossHud.frame(seconds);

        float difference = ((boss.getYaw() - yaw) % 360 + 540) % 360 - 180;
        yaw += (float) (difference * Math.min(1, seconds * TURN_RATE));
        if (model != null) {
            model.setRotation(new V3(0, yaw + boss.getModelYaw(), 0));
        }
    }

    private static String text(String key, Object... arguments) {
        return TextUtil.getLocalizedText(SimulatorI18n.of(key, arguments));
    }

    private static String tenths(long millis) {
        return ArenaElements.tenths(millis / 1000.0);
    }

    private void render() {
        if (state == null) {
            return;
        }
        long passed = System.currentTimeMillis() - receivedAt;

        List<Effect> effects = new ArrayList<>();
        if (state.getBuffs() != null) {
            for (FrostHydraPayload.Buff buff : state.getBuffs()) {
                for (int i = 0; i < BUFFS.length; i++) {
                    long left = buff.getEndsIn() - passed;
                    if (BUFFS[i].equals(buff.getBuff()) && left > 0) {
                        effects.add(new Effect(text(BUFF_NAMES[i]),
                                (double) left / Math.max(1, buff.getDuration()), AbstractMenu.ACCENT_HOVER, buff.getTexture() == null ? "" : buff.getTexture(),
                                text(BUFF_INFO[i])));
                    }
                }
            }
        }
        arenaHud.setEffects(effects);
        arenaHud.setAbilities(Collections.emptyList());
        frostHud.setVisible(true);
        showFrost(passed);
    }

    /**
     * The cold of the player; for an ice block it is the way to being set free.
     */
    private void showFrost(long passed) {
        if (state.getFrozenFor() > passed) {
            vignette.setFrost(1);
            frostHud.frozen(text(NewYearI18n.FROST_HYDRA_HUD_FROZEN, tenths(state.getFrozenFor() - passed)),
                    state.getRevive() / 100.0);
            return;
        }
        double part = (double) state.getFrost() / Math.max(1, state.getFrostLimit());
        vignette.setFrost(part);
        frostHud.freezing(text(NewYearI18n.FROST_HYDRA_HUD_FROST), part);
    }

}
