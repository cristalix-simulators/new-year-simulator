package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.arena.ArenaSounds;
import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.event.sumo.config.SnowSumoConfig;
import dev.jhonnik.newyear.abuse.arena.ArenaOutcome;
import dev.jhonnik.newyear.event.arena.ArenaGame;
import dev.jhonnik.newyear.event.arena.ArenaMessenger;
import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.arena.ArenaStandings;
import dev.jhonnik.newyear.event.arena.NewYearArena;
import dev.jhonnik.newyear.event.sumo.SnowSumoPayload.Hud;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.particle.data.SpawnZone;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.EulerAngle;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Snowball sumo. The wall around the zone closes in, snowballs push players away, whoever falls off is out and the last
 * one standing wins.
 *
 * <p>The map is in {@link SnowSumoMap}, the wall in {@link SnowSumoBarrier}, the bookkeeping of a round in
 * {@link SnowSumoRound}.
 * All of it runs on the main thread.
 */
@Slf4j
public class SnowSumoService implements ArenaGame {

    private static final int STANDING_ROWS = 5;
    private static final long SHRINK_BANNER_MILLIS = 2500;

    /**
     * A player takes a bonus by coming this close to it along the ground, and at most this far in height.
     */
    private static final double BONUS_PICKUP_RADIUS = 1.6;
    private static final double BONUS_PICKUP_HEIGHT = 2.5;
    private static final int HOTBAR_SLOTS = 9;
    private static final double BONUS_BEAM_HEIGHT = 4;
    /**
     * The block of a bonus turns by this much every two ticks, in radians.
     */
    private static final double BONUS_SPIN = 0.22;
    /**
     * The armor stand stands this much below the spot of the bonus: the block it wears on the head is above it.
     */
    private static final double BONUS_STAND_DROP = 0.5;

    /**
     * A bonus lying on the platform, shown by an invisible armor stand that wears the icon of the bonus.
     */
    private record Bonus(SnowSumoBonus type, ArmorStand stand, Location spot, long expiresAt) {
    }

    private enum State {
        WAITING, PREPARED, RUNNING, ENDING
    }

    private final NewYearArena<?> arena;
    private final ArenaMessenger messenger;
    private final MessageService messageService;
    private final ConfigSupplier<SnowSumoConfig> config;
    private final SnowSumoRound round = new SnowSumoRound();
    private final List<Bonus> bonuses = new ArrayList<>();
    private final SnowSumoMap map;
    private final SnowSumoBarrier barrier;

    private State state = State.WAITING;

    private long gameEnd;
    private long shrinkStart;
    private boolean shrinking;
    private long nextBonus;
    private double spin;
    private boolean warned;

    public SnowSumoService(NewYearArena<?> arena, SnowSumoMap map, ConfigSupplier<SnowSumoConfig> config) {
        this.arena = arena;
        this.messenger = arena.getMessenger();
        this.messageService = arena.getMessageService();
        this.map = map;
        this.barrier = new SnowSumoBarrier(map.getCenter());
        this.config = config;
    }

    @Override
    public Location getSpawnLocation() {
        return map.getSpawn();
    }

    @Override
    public Location getSpectatorLocation() {
        return map.spectatorLocation(config.get().getSpectatorHeight());
    }

    @Override
    public Duration getArrivalTimeout() {
        return config.get().getArrivalTimeout();
    }

    @Override
    public Duration getBriefingDuration() {
        return config.get().getPrepareDuration();
    }

    @Override
    public Duration getLaunchDuration() {
        return config.get().getLaunchDuration();
    }

    @Override
    public ArenaPayload.Guide getGuide() {
        SnowSumoConfig current = config.get();
        long cooldown = current.getDashCooldown().toSeconds();
        List<String> rules = List.of(
                NewYearI18n.SNOW_SUMO_GUIDE_PUSH,
                SimulatorI18n.of(NewYearI18n.SNOW_SUMO_GUIDE_SHRINK, current.getShrinkDelay().toSeconds()),
                NewYearI18n.SNOW_SUMO_GUIDE_BONUS);
        List<ArenaPayload.Control> controls = List.of(
                new ArenaPayload.Control(List.of(NewYearI18n.ARENA_KEY_USE), NewYearI18n.SNOW_SUMO_CONTROL_THROW),
                new ArenaPayload.Control(List.of(ArenaPayload.KEY_BIND + NewYearI18n.KEYBIND_SUMO_DASH),
                        SimulatorI18n.of(NewYearI18n.SNOW_SUMO_CONTROL_DASH, cooldown)));
        return new ArenaPayload.Guide(NewYearI18n.SNOW_SUMO_GUIDE_TITLE, NewYearI18n.SNOW_SUMO_GUIDE_GOAL,
                rules, controls);
    }

    /**
     * Whether the player is in a running round and may throw snowballs.
     */
    boolean canThrow(Player player) {
        return state == State.RUNNING && round.isAlive(player.getUniqueId());
    }

    /**
     * Once a second.
     */
    void tick() {
        if (state == State.RUNNING) {
            run(System.currentTimeMillis());
        }
    }

    @Override
    public void prepare(List<Player> players) {
        SnowSumoConfig current = config.get();
        for (Player player : players) {
            round.join(player.getUniqueId());
            player.teleport(map.spawnAround(current.getSpawnSpread()));
        }
        barrier.reset(map.halfSize(), arena.getPlayers());
        state = State.PREPARED;
        log.info("Snow sumo prepared. players={}", players.size());
    }

    @Override
    public void start() {
        if (state != State.PREPARED) {
            return;
        }
        long now = System.currentTimeMillis();
        SnowSumoConfig current = config.get();
        state = State.RUNNING;
        round.start();
        shrinkStart = now + current.getShrinkDelay().toMillis();
        gameEnd = now + current.getGameDuration().toMillis();
        warned = false;
        shrinking = false;
        for (Player player : arena.onlinePlayers(round.getParticipants())) {
            giveSnowballs(player, current);
            player.getInventory().setHeldItemSlot(0);
        }
        nextBonus = now + current.getBonusFirstDelay().toMillis();
        for (Player player : arena.onlinePlayers(round.getParticipants())) {
            sendHud(player, true, 0);
        }
        log.info("Snow sumo started. players={}, radius={}", round.getStartPlayers(), map.halfSize());
    }

    private void run(long now) {
        SnowSumoConfig current = config.get();
        if (now >= gameEnd) {
            finish();
            return;
        }

        for (Player player : arena.onlinePlayers(round.getAlive())) {
            giveSnowballs(player, current);
        }
        updateBonuses(now, current);

        shrink(now, current);
    }

    /**
     * Starts the next segment of the wall when the last one is over.
     */
    private void shrink(long now, SnowSumoConfig current) {
        if (now < shrinkStart || barrier.isMoving(now) || barrier.radius(now) <= current.getMinRadius()) {
            return;
        }
        if (!warned) {
            warned = true;
            arena.banner(arena.getPlayers(), current.getShrinkMessage(), ArenaPayload.STYLE_DANGER,
                    Duration.ofMillis(SHRINK_BANNER_MILLIS));
        }

        // The remaining part of the way to the minimum falls with the power of the time left: the fastest at the start.
        long step = current.getShrinkStep().toMillis();
        double progress = Math.min(1, (now + step - shrinkStart) / (double) current.getShrinkDuration().toMillis());
        double target = current.getMinRadius()
                + (map.halfSize() - current.getMinRadius()) * Math.pow(1 - progress, current.getShrinkPower());
        barrier.shrinkTo(target, now, step, arena.getPlayers());
        if (!shrinking) {
            shrinking = true;
            arena.getPlayers().forEach(player -> ArenaSounds.play(player, NewYearSound.ZONE_SHRINK, 0.7f, 1f));
        }
    }

    /**
     * Often: nobody who plays stays beyond the wall.
     */
    void holdInside() {
        if (state != State.PREPARED && state != State.RUNNING) {
            return;
        }

        long now = System.currentTimeMillis();
        for (Player player : arena.onlinePlayers(round.getAlive())) {
            barrier.holdInside(player, now);
        }
    }

    /**
     * A few times a second: players who fell off the platform are out.
     */
    void checkFallen() {
        if (state != State.RUNNING) {
            return;
        }

        double limit = map.fallLimit();
        for (Player player : arena.onlinePlayers(round.getAlive())) {
            if (player.getLocation().getY() < limit) {
                eliminate(player.getUniqueId(), player);
            }
        }
        takeBonuses();
    }

    /**
     * Once a second: a new bonus when it is time, and the old ones that are too old or lie beyond the wall go.
     */
    private void updateBonuses(long now, SnowSumoConfig current) {
        Iterator<Bonus> iterator = bonuses.iterator();
        while (iterator.hasNext()) {
            Bonus bonus = iterator.next();
            if (now >= bonus.expiresAt() || !barrier.contains(bonus.spot(), now)) {
                bonus.stand().remove();
                iterator.remove();
            }
        }

        if (now < nextBonus || current.getBonuses().isEmpty()) {
            return;
        }
        nextBonus = now + current.getBonusInterval().toMillis();
        if (bonuses.size() >= current.getBonusMaxActive()) {
            return;
        }

        SnowSumoBonus type = current.getBonuses().get(ThreadLocalRandom.current().nextInt(current.getBonuses().size()));
        map.randomGround(barrier.radius(now) * current.getBonusSpread(), current.getBonusHeightReach())
                .ifPresent(at -> spawnBonus(type, at, now, current));
    }

    private void spawnBonus(SnowSumoBonus type, Location at, long now, SnowSumoConfig current) {
        ArmorStand stand = at.getWorld().spawn(at.clone().add(0, -BONUS_STAND_DROP, 0), ArmorStand.class);
        stand.setVisible(false);
        stand.setGravity(false);
        stand.setMarker(true);
        stand.setGlowing(true);
        stand.setHelmet(new ItemStack(Material.GOLD_BLOCK));
        bonuses.add(new Bonus(type, stand, at, now + current.getBonusLifetime().toMillis()));
        messenger.feed(arena.onlinePlayers(round.getParticipants()), ArenaPayload.STYLE_GOOD,
                current.getBonusSpawnedMessage());
    }

    /**
     * A few times a second: a player who stands at a bonus takes it. The bonuses sparkle so they can be found.
     */
    private void takeBonuses() {
        if (bonuses.isEmpty()) {
            return;
        }

        SnowSumoConfig current = config.get();
        long now = System.currentTimeMillis();
        Player[] viewers = arena.onlinePlayers(round.getParticipants()).toArray(new Player[0]);
        Iterator<Bonus> iterator = bonuses.iterator();
        while (iterator.hasNext()) {
            Bonus bonus = iterator.next();
            Location at = bonus.spot();
            Player taker = null;
            for (Player player : arena.onlinePlayers(round.getAlive())) {
                Location where = player.getLocation();
                if (Math.hypot(where.getX() - at.getX(), where.getZ() - at.getZ()) <= BONUS_PICKUP_RADIUS
                        && Math.abs(where.getY() - at.getY()) <= BONUS_PICKUP_HEIGHT) {
                    taker = player;
                    break;
                }
            }

            if (taker == null) {
                sparkle(at, viewers);
                continue;
            }
            bonus.stand().remove();
            iterator.remove();
            applyBonus(taker, bonus.type(), now, current);
        }
    }

    /**
     * A column of light over the bonus and sparks around it, so it can be seen from afar.
     */
    private static void sparkle(Location at, Player[] viewers) {
        Location top = at.clone().add(0, BONUS_BEAM_HEIGHT, 0);
        Wada.get().getParticleManager().spawn(WadaParticle.GOLDDUST, at, 6, SpawnZone.line(top), viewers);
        Wada.get().getParticleManager().spawn(WadaParticle.STARDUST, at.clone().add(0, 1.2, 0), 3, 0.5, 0.5, 0.5,
                viewers);
    }

    /**
     * Often: the blocks of the bonuses turn.
     */
    void spinBonuses() {
        if (bonuses.isEmpty()) {
            return;
        }

        spin += BONUS_SPIN;
        EulerAngle pose = new EulerAngle(0, spin, 0);
        for (Bonus bonus : bonuses) {
            bonus.stand().setHeadPose(pose);
        }
    }

    private void applyBonus(Player player, SnowSumoBonus bonus, long now, SnowSumoConfig current) {
        UUID id = player.getUniqueId();
        long duration = current.getBonusDuration().toMillis();
        round.grant(id, bonus, now + duration);
        if (bonus == SnowSumoBonus.SPEED) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, (int) (duration / 50),
                    current.getSpeedAmplifier()));
        }
        broadcastBonuses(now);

        String message = current.getBonusMessages().get(bonus);
        if (message != null && !message.isEmpty()) {
            messenger.feed(arena.onlinePlayers(round.getParticipants()), ArenaPayload.STYLE_INFO, message,
                    messenger.displayName(id));
        }
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
    }

    /**
     * Tells the clients of the round who has which bonus and for how long, for the icons above the heads and next to
     * the hotbar. The clients count the time down themselves, so this is sent only when something changes.
     */
    private void broadcastBonuses(long now) {
        List<SnowSumoPayload.Entry> entries = new ArrayList<>();
        round.getBonusEnds().forEach((id, ends) -> {
            if (!round.isAlive(id)) {
                return;
            }
            ends.forEach((bonus, end) -> {
                if (end > now) {
                    entries.add(new SnowSumoPayload.Entry(id.toString(), bonus.name(), end - now));
                }
            });
        });
        SnowSumoPayload.Bonuses payload = new SnowSumoPayload.Bonuses(entries);
        for (Player player : arena.onlinePlayers(round.getParticipants())) {
            messageService.send(player, SnowSumoPayload.BONUSES, payload);
        }
    }

    private void clearBonuses() {
        bonuses.forEach(bonus -> bonus.stand().remove());
        bonuses.clear();
    }

    /**
     * The dash, on its key: a quick push where the player looks, which carries about as far
     * up as along the ground. It has its own cooldown. Careful, it can push a player into a hole too.
     */
    void onDash(Player player) {
        if (!canThrow(player)) {
            return;
        }

        UUID id = player.getUniqueId();
        long now = System.currentTimeMillis();
        if (now < round.getDashReadyAt(id)) {
            return;
        }
        SnowSumoConfig current = config.get();
        player.setVelocity(dashVelocity(player, current));
        long cooldown = current.getDashCooldown().toMillis();
        round.setDashReadyAt(id, now + cooldown);
        sendHud(player, true, cooldown);
        player.playSound(player.getLocation(), Sound.ENTITY_FIREWORK_LAUNCH, 1f, 1.3f);
        Wada.get().getParticleManager().spawn(WadaParticle.POOF, player.getLocation(), 6, 0.3, 0.1, 0.3,
                arena.onlinePlayers(round.getParticipants()).toArray(new Player[0]));
    }

    /**
     * Gravity takes less from a flight than friction takes from a slide, so the same speed would carry much farther up
     * than along the ground: the upward part is weakened, and a push from the ground gets a small hop to leave it.
     */
    private static Vector dashVelocity(Player player, SnowSumoConfig current) {
        Vector velocity = player.getLocation().getDirection().multiply(current.getDashPower());
        if (velocity.getY() > 0) {
            velocity.setY(velocity.getY() * current.getDashVerticalScale());
        }
        if (player.isOnGround()) {
            velocity.setY(Math.max(velocity.getY(), current.getDashGroundLift()));
        }
        return velocity;
    }

    void onThrow(Player shooter) {
        if (!canThrow(shooter)) {
            return;
        }

        SnowSumoConfig current = config.get();
        boolean barrage = round.hasBonus(shooter.getUniqueId(), SnowSumoBonus.BARRAGE, System.currentTimeMillis());
        shooter.setCooldown(Material.SNOW_BALL, barrage ? 0 : current.getThrowCooldownTicks());
        // The thrown snowball is gone from the stack, put it back right after the throw.
        arena.getContext().after(1, task -> giveSnowballs(shooter, current));
    }

    void onHit(Snowball snowball, Player shooter, Player target) {
        if (state != State.RUNNING || target.equals(shooter) || !round.isAlive(target.getUniqueId())) {
            return;
        }

        SnowSumoConfig current = config.get();
        Vector push = snowball.getVelocity().clone().setY(0);
        if (push.lengthSquared() == 0) {
            push = shooter.getLocation().getDirection().setY(0);
        }
        long now = System.currentTimeMillis();
        double strength = 1;
        if (round.hasBonus(shooter.getUniqueId(), SnowSumoBonus.POWER, now)) {
            strength *= current.getPowerKnockbackMultiplier();
        }
        if (round.hasBonus(target.getUniqueId(), SnowSumoBonus.SHIELD, now)) {
            strength *= current.getShieldKnockbackMultiplier();
        }
        push.normalize().multiply(current.getKnockbackHorizontal() * strength).setY(current.getKnockbackVertical());
        target.setVelocity(push);
        round.hit(target.getUniqueId(), shooter.getUniqueId(), now);
        ArenaSounds.play(target, NewYearSound.SNOWBALL_HIT, 0.8f, 1f);
        ArenaSounds.play(shooter, NewYearSound.SNOWBALL_HIT, 0.5f, 1.2f);
    }

    /**
     * A leaving player is out.
     */
    @Override
    public void leave(Player player) {
        UUID id = player.getUniqueId();
        if (!round.isParticipant(id)) {
            return;
        }

        if (state == State.RUNNING && round.isAlive(id)) {
            eliminate(id, null);
        }
        round.leave(id);
    }

    @Override
    public void onLateClient(Player player) {
        barrier.show(player);
        if (state == State.RUNNING && round.isAlive(player.getUniqueId())) {
            sendHud(player, true, round.getDashReadyAt(player.getUniqueId()) - System.currentTimeMillis());
            broadcastBonuses(System.currentTimeMillis());
        }
    }

    private void eliminate(UUID id, Player player) {
        SnowSumoConfig current = config.get();
        UUID pusher = round.eliminate(id, System.currentTimeMillis(), current.getLastHitWindow().toMillis());
        broadcastBonuses(System.currentTimeMillis());
        if (player != null) {
            spectate(player, current);
            ArenaSounds.play(player, NewYearSound.EVENT_PLAYER_ELIMINATED, 0.8f, 1f);
        }
        if (pusher != null) {
            arena.onlinePlayers(List.of(pusher))
                    .forEach(killer -> ArenaSounds.play(killer, NewYearSound.EVENT_PLAYER_KILLED, 0.8f, 1f));
        }

        List<Player> participants = arena.onlinePlayers(round.getParticipants());
        if (pusher != null) {
            messenger.feed(participants, ArenaPayload.STYLE_DANGER, current.getEliminatedByMessage(),
                    messenger.displayName(pusher), messenger.displayName(id));
        } else {
            messenger.feed(participants, ArenaPayload.STYLE_DANGER, current.getEliminatedMessage(),
                    messenger.displayName(id));
        }

        if (round.getStartPlayers() >= current.getMinPlayersToEnd() && round.aliveCount() <= 1) {
            finish();
        }
    }

    private void finish() {
        if (state != State.RUNNING) {
            return;
        }

        SnowSumoConfig current = config.get();
        List<UUID> ranking = round.ranking();

        clearBonuses();
        for (Player player : arena.onlinePlayers(round.getParticipants())) {
            sendHud(player, false, 0);
        }
        state = State.ENDING;

        List<String> winners = round.getAlive().stream().map(messenger::displayName).toList();
        sendResults(current, ranking, winners);

        Map<UUID, ArenaOutcome> outcomes = new HashMap<>();
        for (int place = 1; place <= ranking.size(); place++) {
            // A player who left gets no reward.
            if (arena.getPlayersMap().containsKey(ranking.get(place - 1))) {
                outcomes.put(ranking.get(place - 1), new ArenaOutcome(place, true));
            }
        }
        arena.report(outcomes, winners);
        arena.end(current.getEndDuration());
        log.info("Snow sumo finished. players={}", round.getStartPlayers());
    }

    private void sendResults(SnowSumoConfig current, List<UUID> ranking, List<String> winners) {
        String summary = winners.size() == 1
                ? SimulatorI18n.of(NewYearI18n.ARENA_RESULTS_WINNER, winners.getFirst())
                : NewYearI18n.ARENA_RESULTS_TIME_OVER;
        for (Player player : arena.getPlayers()) {
            UUID id = player.getUniqueId();
            int place = ranking.indexOf(id) + 1;
            arena.sendResults(player, new ArenaPayload.Results("", summary, place,
                    place == 1, NewYearI18n.SNOW_SUMO_VALUE_TITLE, podium(ranking, id),
                    current.getEndDuration().toMillis()));
        }
    }

    private List<ArenaPayload.Row> standings(List<UUID> ranking, UUID viewer) {
        return ArenaStandings.rows(ranking, viewer, STANDING_ROWS, messenger, this::value, this::out);
    }

    private List<ArenaPayload.Row> podium(List<UUID> ranking, UUID viewer) {
        return ArenaStandings.podium(ranking, viewer, messenger, this::value, this::out);
    }

    /**
     * The knockouts of a player, the value of their row.
     */
    private String value(UUID id) {
        return Integer.toString(round.knockouts(id));
    }

    private boolean out(UUID id) {
        return !round.isAlive(id);
    }

    @Override
    public ArenaPayload.Hud getHud(Player player) {
        if (state != State.RUNNING) {
            return null;
        }
        UUID id = player.getUniqueId();
        List<UUID> ranking = round.ranking();
        List<String> stats = new ArrayList<>();
        String note = "";
        if (!round.isParticipant(id)) {
            note = NewYearI18n.ARENA_NOTE_SPECTATOR;
        } else {
            stats.add(SimulatorI18n.of(NewYearI18n.SNOW_SUMO_STAT_KNOCKOUTS, round.knockouts(id)));
            if (!round.isAlive(id)) {
                note = SimulatorI18n.of(NewYearI18n.ARENA_NOTE_OUT, ranking.indexOf(id) + 1);
            }
        }
        return new ArenaPayload.Hud(Math.max(0, gameEnd - System.currentTimeMillis()),
                SimulatorI18n.of(NewYearI18n.SNOW_SUMO_HEADLINE, round.aliveCount(), round.getStartPlayers()),
                standings(ranking, id), stats, note);
    }

    /**
     * The controls on the screen of the player: shown while they play, with the time until the dash is ready.
     */
    private void sendHud(Player player, boolean active, long dashReadyIn) {
        Map<String, String> textures = new HashMap<>();
        config.get().getBonusTextures().forEach((bonus, texture) -> textures.put(bonus.name(), texture));
        messageService.send(player, SnowSumoPayload.HUD, new Hud(active, Math.max(0, dashReadyIn),
                config.get().getDashCooldown().toMillis(), config.get().getBonusDuration().toMillis(), textures));
    }

    private void spectate(Player player, SnowSumoConfig current) {
        sendHud(player, false, 0);
        player.getInventory().clear();
        player.removePotionEffect(PotionEffectType.SPEED);
        player.setGameMode(GameMode.SPECTATOR);
        player.teleport(map.spectatorLocation(current.getSpectatorHeight()));
    }

    private void giveSnowballs(Player player, SnowSumoConfig current) {
        // Only what is missing is sent again: items that are set over and over flicker in the hand.
        for (int slot = 0; slot < HOTBAR_SLOTS; slot++) {
            ItemStack held = player.getInventory().getItem(slot);
            if (held == null || held.getType() != Material.SNOW_BALL || held.getAmount() != current.getSnowballs()) {
                player.getInventory().setItem(slot, new ItemStack(Material.SNOW_BALL, current.getSnowballs()));
            }
        }
    }

}
