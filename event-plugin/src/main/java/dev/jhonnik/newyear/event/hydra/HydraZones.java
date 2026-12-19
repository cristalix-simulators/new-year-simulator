package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * The zones of the attacks: where it will hit, when, and where it is safe. A zone is sent to the clients once, they draw
 * and animate it themselves; this remembers the living ones, so a client that came late gets them too.
 */
final class HydraZones {

    private static final long MILLIS_PER_TICK = 50;
    /**
     * The end of a zone that stays until it is taken away.
     */
    private static final long FOREVER = Long.MAX_VALUE;

    private record Active(FrostHydraPayload.Zone zone, long impactAt, long until) {
    }

    private final FrostHydraFight fight;
    private final BiConsumer<Player, FrostHydraPayload.Zone> sender;
    private final Map<Integer, Active> zones = new LinkedHashMap<>();
    private int created;

    HydraZones(FrostHydraFight fight, BiConsumer<Player, FrostHydraPayload.Zone> sender) {
        this.fight = fight;
        this.sender = sender;
    }

    /**
     * A circle that is hit from above after this many ticks.
     */
    int strikeCircle(Location center, double radius, int ticks) {
        return add(circle(FrostHydraPayload.ZONE_STRIKE, center, radius), ticks, ticks);
    }

    /**
     * A circle that blows up after this many ticks, walls between its middle and a player protect.
     */
    int blastCircle(Location center, double radius, int ticks) {
        FrostHydraPayload.Zone zone = circle(FrostHydraPayload.ZONE_STRIKE, center, radius);
        cover(zone, center);
        return add(zone, ticks, ticks);
    }

    /**
     * A line that hits after this many ticks, walls toward {@code source} protect.
     */
    int strikeLine(Location from, Location to, double width, int ticks, Location source) {
        FrostHydraPayload.Zone zone = line(FrostHydraPayload.ZONE_STRIKE, from, to, width);
        cover(zone, source);
        return add(zone, ticks, ticks);
    }

    /**
     * A circle that follows the player while an attack takes aim.
     */
    int aimAt(Player player, double radius, int ticks) {
        FrostHydraPayload.Zone zone = circle(FrostHydraPayload.ZONE_AIM, fight.arena().floor(player.getLocation()),
                radius);
        zone.setFollows(true);
        zone.setEntityId(player.getEntityId());
        return add(zone, ticks, ticks);
    }

    /**
     * A line from a mouth that turns with the hydra while it takes aim.
     */
    int aimLine(List<Double> head, double width, int ticks) {
        FrostHydraPayload.Zone zone = anchored(FrostHydraPayload.ZONE_AIM, head, width);
        zone.setLine(true);
        zone.setReach(fight.config().getArenaRadius());
        return add(zone, ticks, ticks);
    }

    /**
     * The area around a mouth that pulls into it.
     */
    int pull(List<Double> head, double radius, int ticks) {
        FrostHydraPayload.Zone zone = anchored(FrostHydraPayload.ZONE_PULL, head, radius);
        coverFromAnchor(zone);
        return add(zone, ticks, ticks);
    }

    /**
     * The place at a mouth that hurts all the time.
     */
    int mouth(List<Double> head, double radius, int ticks) {
        FrostHydraPayload.Zone zone = anchored(FrostHydraPayload.ZONE_STRIKE, head, radius);
        coverFromAnchor(zone);
        return add(zone, 0, ticks);
    }

    /**
     * A ring that runs from the center to the edge of the arena.
     */
    void wave(Location center, double startRadius, double blocksPerTick, double width) {
        FrostHydraPayload.Zone zone = circle(FrostHydraPayload.ZONE_WAVE, center, width);
        zone.setRadius(startRadius);
        zone.setSpeed(blocksPerTick * 1000 / MILLIS_PER_TICK);
        cover(zone, center);
        int ticks = (int) Math.ceil((fight.config().getArenaRadius() - startRadius) / blocksPerTick);
        add(zone, ticks, ticks);
    }

    /**
     * A safe place while an attack gathers that hits everywhere else.
     */
    int safe(Location center, double radius, int ticks) {
        return add(circle(FrostHydraPayload.ZONE_SAFE, center, radius), ticks, ticks);
    }

    /**
     * The light of a lantern, it stays until it is taken away.
     */
    int warm(Location center, double radius) {
        return add(circle(FrostHydraPayload.ZONE_WARM, center, radius), 0, FOREVER);
    }

    void slowCircle(Location center, double radius, int ticks) {
        add(circle(FrostHydraPayload.ZONE_SLOW, center, radius), 0, ticks);
    }

    void slowLine(Location from, Location to, double width, int ticks) {
        add(line(FrostHydraPayload.ZONE_SLOW, from, to, width), 0, ticks);
    }

    private static FrostHydraPayload.Zone circle(String kind, Location center, double size) {
        FrostHydraPayload.Zone zone = new FrostHydraPayload.Zone();
        zone.setKind(kind);
        zone.setX(center.getX());
        zone.setY(center.getY());
        zone.setZ(center.getZ());
        zone.setSize(size);
        return zone;
    }

    private static FrostHydraPayload.Zone line(String kind, Location from, Location to, double width) {
        FrostHydraPayload.Zone zone = circle(kind, from, width);
        zone.setLine(true);
        zone.setToX(to.getX());
        zone.setToZ(to.getZ());
        return zone;
    }

    private FrostHydraPayload.Zone anchored(String kind, List<Double> head, double size) {
        Location hydra = fight.arena().getHydra();
        hydra.setY(fight.arena().getPlayerSpawn().getY());
        FrostHydraPayload.Zone zone = circle(kind, hydra, size);
        zone.setAnchored(true);
        zone.setHeadLeft(head.get(0));
        zone.setHeadForward(head.get(2));
        return zone;
    }

    private static void cover(FrostHydraPayload.Zone zone, Location source) {
        coverFromAnchor(zone);
        zone.setSourceX(source.getX());
        zone.setSourceZ(source.getZ());
    }

    /**
     * The source of an anchored zone is its own place, the client knows it.
     */
    private static void coverFromAnchor(FrostHydraPayload.Zone zone) {
        zone.setCoverable(true);
        zone.setCoverReach(FrostHydraMap.COVER_REACH);
    }

    private int add(FrostHydraPayload.Zone zone, int impactTicks, int lastTicks) {
        return add(zone, impactTicks, fight.now() + lastTicks);
    }

    private int add(FrostHydraPayload.Zone zone, int impactTicks, long until) {
        zone.setId(++created);
        Active active = new Active(zone, fight.now() + impactTicks, until);
        zones.put(zone.getId(), active);
        fight.players().forEach(player -> send(player, active));
        return zone.getId();
    }

    private void send(Player player, Active active) {
        FrostHydraPayload.Zone zone = active.zone();
        zone.setImpactIn(Math.max(0, active.impactAt() - fight.now()) * MILLIS_PER_TICK);
        zone.setLastsFor(active.until() == FOREVER ? 0 : Math.max(0, active.until() - fight.now()) * MILLIS_PER_TICK);
        sender.accept(player, zone);
    }

    /**
     * Takes a zone away before its time, nothing happens for one that is gone.
     */
    void remove(int id) {
        Active active = zones.remove(id);
        if (active == null || active.until() <= fight.now()) {
            return;
        }
        FrostHydraPayload.Zone gone = new FrostHydraPayload.Zone();
        gone.setId(id);
        gone.setRemoved(true);
        fight.players().forEach(player -> sender.accept(player, gone));
    }

    /**
     * Waves are left out: they are over in a moment and would start again from the middle.
     */
    void resend(Player player) {
        zones.values().stream()
                .filter(active -> active.until() > fight.now()
                        && !FrostHydraPayload.ZONE_WAVE.equals(active.zone().getKind()))
                .forEach(active -> send(player, active));
    }

    /**
     * Every tick: the clients drop the zones whose time is over by themselves.
     */
    void tick() {
        zones.values().removeIf(active -> active.until() <= fight.now());
    }

    void clear() {
        new ArrayList<>(zones.keySet()).forEach(this::remove);
    }

}
