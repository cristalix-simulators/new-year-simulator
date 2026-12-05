package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.common.Ability;
import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.ArenaHudManager;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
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

/**
 * The client side of the hydra fight: the model of the hydra, the bars of the player, the map, the bar of the health of
 * the hydra and the zones of its attacks. The server sends the state, the times are counted down and the movements are smoothed here in between.
 */
public final class FrostHydraManager implements Bean {

    /**
     * How fast the model comes to the yaw of the server, a second.
     */
    private static final double TURN_RATE = 8;
    private static final double MAX_FRAME = 0.1;
    private static final int MODEL_DISTANCE = 128;
    private static final long BANNER_MILLIS = 3500;
    private static final String[] PHASES = {
            NewYearI18n.FROST_HYDRA_PHASE_1, NewYearI18n.FROST_HYDRA_PHASE_2, NewYearI18n.FROST_HYDRA_PHASE_3
    };

    private static final String[] BUFFS = {"SWEATER", "VOLLEY", "SLED"};
    private static final String[] BUFF_NAMES = {
            NewYearI18n.FROST_HYDRA_HUD_SWEATER, NewYearI18n.FROST_HYDRA_HUD_VOLLEY, NewYearI18n.FROST_HYDRA_HUD_SLED
    };

    private final ArenaHudManager arenaHud;
    private final FrostHydraBossHud bossHud = new FrostHydraBossHud();
    private final FrostHydraZones zones = new FrostHydraZones(() -> this.yaw);
    private final FrostHydraRadar radar = new FrostHydraRadar(zones, () -> this.yaw);
    private FrostHydraPayload.Hud state;
    private long receivedAt;
    private FrostHydraPayload.Boss boss;
    private WorldBedrockModel model;
    private int animationId;
    private float yaw;
    private long frameAt;

    public FrostHydraManager(ArenaHudManager arenaHud) {
        this.arenaHud = arenaHud;
    }

    @Override
    public void init() {
        radar.init();
        bossHud.init();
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
            arenaHud.setAbilities(Collections.emptyList());
        }
        render();
    }

    private void onBoss(FrostHydraPayload.Boss payload) {
        FrostHydraPayload.Boss before = boss;
        boss = payload.isActive() ? payload : null;
        if (boss == null) {
            removeModel();
            bossHud.setVisible(false);
            zones.clear();
            return;
        }
        if (before == null || model == null) {
            showModel();
        } else {
            if (animationId != boss.getAnimationId()) {
                animate();
            }
            if (boss.getPhase() > before.getPhase()) {
                arenaHud.banner(SimulatorI18n.of(NewYearI18n.FROST_HYDRA_BOSS_PHASE, boss.getPhase(),
                        phaseName(boss.getPhase())), ArenaPayload.STYLE_DANGER, BANNER_MILLIS);
            }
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

    private static String phaseName(int phase) {
        return TextUtil.getLocalizedText(PHASES[Math.max(0, Math.min(PHASES.length - 1, phase - 1))]);
    }

    private void showModel() {
        removeModel();
        yaw = boss.getYaw();
        model = WorldCompoundDisplay.createModel(boss.getModel());
        model.setInteractive(false);
        model.setEnableFrustumCulling(false);
        model.setWorldRenderDistance(MODEL_DISTANCE);
        model.setPos(new V3(boss.getX(), boss.getY(), boss.getZ()));
        turnModel();
        animate();
        WorldContext.get().addChild(model);
    }

    /**
     * Starts the animation of the server from its beginning.
     */
    private void animate() {
        animationId = boss.getAnimationId();
        if (model.getModel() != null) {
            model.getModel().resetContext(model.getRenderId());
        }
        model.setAnimation(boss.getAnimation());
    }

    private void turnModel() {
        model.setRotation(new V3(0, yaw + boss.getModelYaw(), 0));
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
    }

    /**
     * Every frame: the model turns smoothly.
     */
    private void frame() {
        long now = System.currentTimeMillis();
        double seconds = Math.min(MAX_FRAME, (now - frameAt) / 1000.0);
        frameAt = now;
        if (boss == null) {
            return;
        }

        bossHud.frame(seconds);

        float difference = ((boss.getYaw() - yaw) % 360 + 540) % 360 - 180;
        yaw += (float) (difference * Math.min(1, seconds * TURN_RATE));
        if (model != null) {
            turnModel();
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

        List<Ability> abilities = new ArrayList<>();
        if (state.getBuffs() != null) {
            for (FrostHydraPayload.Buff buff : state.getBuffs()) {
                for (int i = 0; i < BUFFS.length; i++) {
                    long left = buff.getEndsIn() - passed;
                    if (BUFFS[i].equals(buff.getBuff()) && left > 0) {
                        abilities.add(new Ability(text(BUFF_NAMES[i]), text(NewYearI18n.ARENA_SECONDS, tenths(left)),
                                (double) left / Math.max(1, buff.getDuration()), AbstractMenu.ACCENT_HOVER, true));
                    }
                }
            }
        }
        abilities.add(frostAbility(passed));
        arenaHud.setAbilities(abilities);
    }

    /**
     * The frostbite plate; for an ice block it is the way to being set free.
     */
    private Ability frostAbility(long passed) {
        if (state.getFrozenFor() > passed) {
            return new Ability(text(NewYearI18n.FROST_HYDRA_HUD_FROZEN, tenths(state.getFrozenFor() - passed)),
                    state.getRevive() + "%", state.getRevive() / 100.0, Palette.BLUE_LIGHT, false);
        }
        int limit = Math.max(1, state.getFrostLimit());
        return new Ability(text(NewYearI18n.FROST_HYDRA_HUD_FROST), state.getFrost() + " / " + limit,
                (double) state.getFrost() / limit, Palette.CYAN_LIGHT, false);
    }

}
