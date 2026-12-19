package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.common.Ability;
import dev.jhonnik.newyear.event.common.ArenaElements;
import dev.jhonnik.newyear.event.common.Effect;
import dev.jhonnik.newyear.event.common.ArenaHudManager;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.event.render.OrientCamera;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The client side of the snow sumo: the card of the dash and the cards of the own bonuses while the player is in a
 * round, and the icons of the bonuses above the heads of the others, with the time that is left. The game
 * itself is on the server.
 */
public final class SnowSumoManager implements Bean {

    /**
     * The icons above the heads: how high above the feet, how far apart, and how big, in blocks. An icon is
     * {@link BonusIcon#SIZE} pixels, the scale makes it this many blocks.
     */
    private static final double ICON_HEIGHT = 2.95;
    private static final double ICON_SPACING = 0.6;
    private static final double ICON_BLOCKS = 0.5;
    private static final Color[] COLORS = {
            Palette.RED_LIGHT, Palette.CYAN_LIGHT, Palette.BLUE_LIGHT, Palette.WHITE
    };
    private static final String[] KINDS = {"POWER", "SPEED", "SHIELD", "BARRAGE"};
    private static final String[] DESCRIPTIONS = {NewYearI18n.SNOW_SUMO_HUD_POWER_INFO,
            NewYearI18n.SNOW_SUMO_HUD_SPEED_INFO, NewYearI18n.SNOW_SUMO_HUD_SHIELD_INFO,
            NewYearI18n.SNOW_SUMO_HUD_BARRAGE_INFO};
    private static final String[] NAMES = {NewYearI18n.SNOW_SUMO_HUD_POWER, NewYearI18n.SNOW_SUMO_HUD_SPEED,
            NewYearI18n.SNOW_SUMO_HUD_SHIELD, NewYearI18n.SNOW_SUMO_HUD_BARRAGE};

    /**
     * A bonus that a player has, until the time of this clock.
     */
    private static final class Held {

        private final String bonus;
        private final long endsAt;

        private Held(String bonus, long endsAt) {
            this.bonus = bonus;
            this.endsAt = endsAt;
        }
    }

    private final ArenaHudManager arenaHud;
    private final Map<UUID, List<Held>> held = new HashMap<>();
    private final Map<String, BonusIcon> worldIcons = new HashMap<>();
    private Map<String, String> textures = new HashMap<>();

    private boolean active;
    private long dashReadyAt;
    private long dashCooldown;
    private long bonusDuration;

    public SnowSumoManager(ArenaHudManager arenaHud) {
        this.arenaHud = arenaHud;
    }

    @Override
    public void init() {
        MessageService.registerListener(SnowSumoPayload.Hud.class, SnowSumoPayload.HUD,
                payload -> Enginex.getMinecraft().execute(() -> onHud(payload)));
        MessageService.registerListener(SnowSumoPayload.Bonuses.class, SnowSumoPayload.BONUSES,
                payload -> Enginex.getMinecraft().execute(() -> onBonuses(payload)));
        Enginex.registerEvent(GameTickPre.class, event -> render());
        Enginex.registerEvent(OrientCamera.class, event -> updateWorldIcons());
    }

    /**
     * The key of the dash. The server has the last word on the cooldown.
     */
    public void dash() {
        if (active && Enginex.getScreen() == null && System.currentTimeMillis() >= dashReadyAt) {
            MessageService.get().sendJson(SnowSumoPayload.DASH, new SnowSumoPayload.Dash());
        }
    }

    private void onHud(SnowSumoPayload.Hud payload) {
        active = payload.isActive();
        dashReadyAt = System.currentTimeMillis() + payload.getDashReadyIn();
        dashCooldown = payload.getDashCooldown();
        bonusDuration = payload.getBonusDuration();
        if (payload.getBonusTextures() != null) {
            textures = payload.getBonusTextures();
        }
        if (!active) {
            held.clear();
            clearWorldIcons();
            arenaHud.setAbilities(Collections.emptyList());
            arenaHud.setEffects(Collections.emptyList());
        }
        render();
    }

    private void onBonuses(SnowSumoPayload.Bonuses payload) {
        held.clear();
        long now = System.currentTimeMillis();
        if (payload == null || payload.getEntries() == null) {
            return;
        }
        for (SnowSumoPayload.Entry entry : payload.getEntries()) {
            held.computeIfAbsent(UUID.fromString(entry.getPlayerId()), id -> new ArrayList<>())
                    .add(new Held(entry.getBonus(), now + entry.getEndsIn()));
        }
    }

    private static String tenths(long millis) {
        return ArenaElements.tenths(millis / 1000.0);
    }

    private static Color color(String bonus) {
        for (int i = 0; i < KINDS.length; i++) {
            if (KINDS[i].equals(bonus)) {
                return COLORS[i];
            }
        }
        return Palette.WHITE;
    }

    private void render() {
        if (!active) {
            return;
        }

        long now = System.currentTimeMillis();
        arenaHud.setAbilities(Collections.singletonList(dashAbility(dashReadyAt - now)));

        // The own bonuses, in the cards at the left.
        List<Effect> own = new ArrayList<>();
        UUID ownId = Enginex.getMinecraft().getPlayer().getUniqueID();
        List<Held> mine = held.get(ownId);
        if (mine != null) {
            for (Held bonus : mine) {
                if (bonus.endsAt > now) {
                    own.add(effect(bonus, now));
                }
            }
        }
        arenaHud.setEffects(own);
    }

    private Effect effect(Held bonus, long now) {
        long left = bonus.endsAt - now;
        String name = "";
        String description = "";
        for (int i = 0; i < KINDS.length; i++) {
            if (KINDS[i].equals(bonus.bonus)) {
                name = ArenaElements.localize(NAMES[i]);
                description = ArenaElements.localize(DESCRIPTIONS[i]);
            }
        }
        String texture = textures.get(bonus.bonus);
        return new Effect(name, (double) left / Math.max(1, bonusDuration), color(bonus.bonus),
                texture == null ? "" : texture, description);
    }

    private Ability dashAbility(long left) {
        String title = ArenaElements.localize(NewYearI18n.SNOW_SUMO_HUD_DASH);
        if (left <= 0 || dashCooldown <= 0) {
            return new Ability(title, ArenaElements.localize(NewYearI18n.ARENA_ABILITY_READY), 1,
                    AbstractMenu.ACCENT_HOVER);
        }
        return new Ability(title,
                ArenaElements.localize(SimulatorI18n.of(NewYearI18n.ARENA_SECONDS, tenths(left))),
                1 - (double) left / dashCooldown, Palette.BLUE_LIGHT);
    }

    /**
     * Every frame: the icons of the other players turn to the camera and follow the head, so they do not lag.
     */
    private void updateWorldIcons() {
        if (!active || held.isEmpty()) {
            clearWorldIcons();
            return;
        }

        long now = System.currentTimeMillis();
        UUID ownId = Enginex.getMinecraft().getPlayer().getUniqueID();
        V3 camera = Enginex.getGameSettings().getCameraPosition();
        double partial = Enginex.getRenderPartialTicks();
        Set<String> used = new HashSet<>();
        for (Entity entity : Enginex.getWorld().getLoadedEntityList()) {
            UUID id = entity.getUniqueID();
            List<Held> bonuses = held.get(id);
            if (bonuses == null || id.equals(ownId)) {
                continue;
            }

            List<Held> running = new ArrayList<>();
            for (Held bonus : bonuses) {
                if (bonus.endsAt > now) {
                    running.add(bonus);
                }
            }
            double x = entity.getLastX() + (entity.getX() - entity.getLastX()) * partial;
            double y = entity.getLastY() + (entity.getY() - entity.getLastY()) * partial;
            double z = entity.getLastZ() + (entity.getZ() - entity.getLastZ()) * partial;
            // The icons face the camera: turned by the direction from the camera to the head, and laid in a row
            // across that direction.
            double yaw = Math.toDegrees(Math.atan2(-(x - camera.getX()), z - camera.getZ()));
            double radians = Math.toRadians(yaw);
            for (int i = 0; i < running.size(); i++) {
                Held bonus = running.get(i);
                String key = id + ":" + bonus.bonus;
                used.add(key);
                BonusIcon icon = worldIcons.get(key);
                if (icon == null) {
                    icon = new BonusIcon();
                    icon.setScale(ICON_BLOCKS / BonusIcon.SIZE);
                    WorldContext.add(icon);
                    worldIcons.put(key, icon);
                }
                double offset = (i - (running.size() - 1) / 2.0) * ICON_SPACING;
                icon.setPos(new V3(x + Math.cos(radians) * offset, y + ICON_HEIGHT, z + Math.sin(radians) * offset));
                icon.setRotation(new V3(0, yaw, 0));
                icon.show(textures.get(bonus.bonus), color(bonus.bonus), tenths(bonus.endsAt - now));
            }
        }

        Iterator<Map.Entry<String, BonusIcon>> iterator = worldIcons.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, BonusIcon> entry = iterator.next();
            if (!used.contains(entry.getKey())) {
                WorldContext.remove(entry.getValue());
                iterator.remove();
            }
        }
    }

    private void clearWorldIcons() {
        for (BonusIcon icon : worldIcons.values()) {
            WorldContext.remove(icon);
        }
        worldIcons.clear();
    }

}
