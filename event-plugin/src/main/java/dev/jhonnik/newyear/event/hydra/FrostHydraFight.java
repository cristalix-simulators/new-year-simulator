package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.arena.ArenaSounds;
import dev.jhonnik.newyear.NewYearSound;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import dev.jhonnik.newyear.event.arena.ArenaMessenger;
import dev.matswuuu.message.MessageService;
import gg.cristalix.wada.component.particle.data.SpawnZone;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import java.util.PriorityQueue;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;

/**
 * One fight against the hydra, from its appearance to the end of the last animation: its health and phases, the players
 * and everything on the arena. Time is counted in ticks of the fight. Everything runs on the main thread.
 */
class FrostHydraFight {

    private static final int VULNERABLE_TICK = 230;
    private static final int AWAKE_TICK = 280;
    private static final int COLLAPSE_END_TICK = 456;
    private static final int DEATH_TICKS = 500;
    private static final int DEFEAT_HIDE_TICK = 60;
    private static final int HUD_PERIOD = 10;
    private static final int HOTBAR_SLOTS = 9;
    /**
     * Aiming ahead: this part of the way a player would go, and not farther than this.
     */
    private static final double LEAD = 0.7;
    private static final double MAX_LEAD = 4;
    private static final long MILLIS_PER_TICK = 50;
    /**
     * The state of the hydra goes to the clients at most this often, and at least that often.
     */
    private static final int BOSS_PERIOD = 3;
    private static final int BOSS_REFRESH = 20;
    private static final int SNOWBALL_PERIOD = 20;

    private enum Stage {
        APPEARING, FIGHTING, DYING, DEFEATED, OVER
    }

    private static final int RADAR_PERIOD = 10;

    private record Delayed(long tick, long order, Runnable action) {
    }

    private final FrostHydraConfig config;
    private final FrostHydraMap arena;
    private final ArenaMessenger messenger;
    private final MessageService messageService;
    /**
     * Called once when the fight is decided, with whether the players won.
     */
    private final Consumer<Boolean> onDecided;
    private final Map<UUID, Fighter> fighters = new LinkedHashMap<>();
    private final PriorityQueue<Delayed> delayed = new PriorityQueue<>(
            Comparator.comparingLong(Delayed::tick).thenComparingLong(Delayed::order));
    private long delayedOrder;

    private final HydraFx fx;
    private final HydraZones zones;
    private final HydraFrost frost;
    private final HydraLanterns lanterns;
    private final HydraMinions minions;
    private final HydraHazards hazards;
    private final HydraGifts gifts;
    private final HydraProjectiles projectiles;
    private final HydraWaves waves;
    private final HydraStorm storm;
    /**
     * What the clients were last told about the hydra, and when.
     */
    private FrostHydraPayload.Boss sentBoss;
    private long sentBossAt;
    private final HydraFacing facing;
    private long nextBonus;
    private final HydraSnowballs snowballs;
    private final HydraBrain brain;
    private final HydraAggro aggro;

    private Stage stage = Stage.APPEARING;
    private long tick;
    private long stageStart;
    /**
     * The hydra while it is on the arena.
     */
    private HydraMob mob;
    private int startPlayers;
    private double maxHealth;
    private double health;
    private int phase = 1;
    private int droppedGifts;
    private long fightEnd;

    FrostHydraFight(FrostHydraConfig config, FrostHydraMap arena, ArenaMessenger messenger,
                    MessageService messageService, Collection<Fighter> players, Consumer<Boolean> onDecided) {
        this.config = config;
        this.arena = arena;
        this.messenger = messenger;
        this.messageService = messageService;
        this.onDecided = onDecided;
        players.forEach(fighter -> fighters.put(fighter.getId(), fighter));
        this.fx = new HydraFx(this::players);
        this.zones = new HydraZones(this,
                (player, zone) -> messageService.send(player, FrostHydraPayload.ZONE, zone));
        this.facing = new HydraFacing(arena.getHydra());
        this.projectiles = new HydraProjectiles(this);
        this.waves = new HydraWaves(this);
        this.storm = new HydraStorm(this);
        this.frost = new HydraFrost(this);
        this.lanterns = new HydraLanterns(this);
        this.minions = new HydraMinions(this);
        this.hazards = new HydraHazards(this);
        this.gifts = new HydraGifts(this);
        this.snowballs = new HydraSnowballs(this);
        this.brain = new HydraBrain(this);
        this.aggro = new HydraAggro(this);
    }

    static int ticks(Duration duration) {
        return (int) (duration.toMillis() / MILLIS_PER_TICK);
    }

    FrostHydraConfig config() {
        return config;
    }

    FrostHydraMap arena() {
        return arena;
    }

    ArenaMessenger messenger() {
        return messenger;
    }

    HydraFx fx() {
        return fx;
    }

    HydraZones zones() {
        return zones;
    }

    HydraFrost frost() {
        return frost;
    }

    HydraLanterns lanterns() {
        return lanterns;
    }

    HydraMinions minions() {
        return minions;
    }

    HydraHazards hazards() {
        return hazards;
    }

    HydraGifts gifts() {
        return gifts;
    }

    long now() {
        return tick;
    }

    int phase() {
        return phase;
    }

    /**
     * How many players the fight started with.
     */
    int startPlayers() {
        return startPlayers;
    }

    Collection<Fighter> fighters() {
        return fighters.values();
    }

    Fighter fighter(UUID id) {
        return fighters.get(id);
    }

    boolean isViewer(Player player) {
        return fighters.containsKey(player.getUniqueId());
    }

    List<Player> players() {
        return fighters.values().stream().map(Fighter::player).filter(player -> player != null).toList();
    }

    /**
     * Players the attacks can go for: online and not frozen.
     */
    List<Fighter> targets() {
        return fighters.values().stream().filter(f -> !f.isFrozen() && f.player() != null).toList();
    }

    List<Fighter> targetsIn(Location center, double radius) {
        return targets().stream()
                .filter(f -> FrostHydraMap.flatDistance(center, f.player().getLocation()) <= radius)
                .toList();
    }

    /**
     * Whether a wall protects the player from what comes from the source.
     */
    boolean covered(Location source, Fighter fighter) {
        return arena.covered(source, fighter.player().getLocation());
    }

    /**
     * Players inside the circle that no wall protects from its middle.
     */
    List<Fighter> exposedIn(Location center, double radius) {
        return targetsIn(center, radius).stream().filter(fighter -> !covered(center, fighter)).toList();
    }

    /**
     * A hit from above: walls do not help.
     */
    void strikeCircle(Location center, double radius, double amount) {
        targetsIn(center, radius).forEach(fighter -> frost.add(fighter, amount));
    }

    /**
     * A blast on the floor: walls between its middle and a player protect.
     */
    void blastCircle(Location center, double radius, double amount) {
        exposedIn(center, radius).forEach(fighter -> frost.add(fighter, amount));
    }

    /**
     * @param source where the attack comes from, walls toward it protect
     */
    void strikeLine(Location from, Location to, double width, double amount, Location source) {
        for (Fighter fighter : targets()) {
            if (FrostHydraMap.lineDistance(fighter.player().getLocation(), from, to) <= width / 2
                    && !covered(source, fighter)) {
                frost.add(fighter, amount);
            }
        }
    }

    HydraWaves waves() {
        return waves;
    }

    HydraStorm storm() {
        return storm;
    }

    HydraProjectiles projectiles() {
        return projectiles;
    }

    float yaw() {
        return facing.yaw();
    }

    Vector forward() {
        return FrostHydraMap.forward(facing.yaw());
    }

    Vector left() {
        return FrostHydraMap.left(facing.yaw());
    }

    private Location relative(List<Double> at) {
        return arena.relative(facing.yaw(), at.get(0), at.get(1), at.get(2));
    }

    Location head(HydraHead head) {
        FrostHydraConfig.Boss boss = config.getBoss();
        return relative(switch (head) {
            case LEFT -> boss.getLeftHead();
            case MID -> boss.getMidHead();
            case RIGHT -> boss.getRightHead();
        });
    }

    void turnTo(Location point, double side, float speed) {
        facing.turn(facing.yawTo(point, side), speed);
    }

    void snapTo(Location point, double side) {
        facing.snap(facing.yawTo(point, side));
    }

    /**
     * The middle of the players the attacks can go for, {@code null} without them.
     */
    Location middle() {
        List<Fighter> targets = targets();
        if (targets.isEmpty()) {
            return null;
        }
        Vector sum = new Vector();
        targets.forEach(fighter -> sum.add(fighter.player().getLocation().toVector()));
        return sum.multiply(1.0 / targets.size()).toLocation(arena.getHydra().getWorld());
    }

    /**
     * The place on the floor where the player is going to be after this many ticks, if they go on like this.
     */
    Location lead(Fighter fighter, int ticks) {
        Vector ahead = fighter.getMotion().clone().multiply(ticks * LEAD);
        if (ahead.length() > MAX_LEAD) {
            ahead.normalize().multiply(MAX_LEAD);
        }
        return arena.floor(fighter.player().getLocation().add(ahead));
    }

    void later(int ticks, Runnable action) {
        delayed.add(new Delayed(tick + ticks, delayedOrder++, action));
    }

    /**
     * @param style one of the styles of {@link ArenaPayload}
     */
    void toast(String style, String key) {
        messenger.feed(players(), style, key);
    }

    /**
     * Tells everybody else something about a player, the message gets their name.
     */
    void toastOthers(Fighter about, String key) {
        Player subject = about.player();
        messenger.feed(players().stream().filter(player -> player != subject).toList(), ArenaPayload.STYLE_INFO, key,
                messenger.displayName(about.getId()));
    }

    void animate(String animation) {
        if (mob != null) {
            mob.animate(animation);
            syncBoss(true);
        }
    }

    HydraAggro aggro() {
        return aggro;
    }

    /**
     * The hydra picked its next attack: the heads flash once, and before a strong attack it roars.
     */
    void startGathering(boolean roar) {
        if (roar) {
            fx.sound(arena.getHydra(), Sound.ENTITY_ENDERDRAGON_GROWL, 3f, 1.1f);
        }
        for (HydraHead head : HydraHead.values()) {
            fx.burst(WadaParticle.SHATTER, head(head), 4, 0.3);
        }
    }

    void showStun() {
        for (HydraHead head : HydraHead.values()) {
            fx.burst(WadaParticle.STARS, head(head).add(0, 1.2, 0), 5, 0.8);
        }
    }

    void start() {
        startPlayers = fighters.size();
        maxHealth = Math.max(config.getBoss().getMinHealth(), config.getBoss().getHealthPerPlayer() * startPlayers);
        health = maxHealth;
        mob = new HydraMob(arena.getHydra(), config.getBoss(), "spawn");
        toast(ArenaPayload.STYLE_INFO, config.getMessages().getSpawnStart());

        Location floor = arena.getHydra().add(0, 0.3, 0);
        fx.repeat(WadaParticle.VOID, floor, SpawnZone.circle(config.getBoss().getHitboxRadius()), 5, AWAKE_TICK);
        fx.sound(floor, Sound.BLOCK_PORTAL_AMBIENT, 3f, 0.6f);
        fighters.values().forEach(this::hudChanged);
        syncBoss(true);
    }

    boolean isOver() {
        return stage == Stage.OVER;
    }

    /**
     * Time left to beat the hydra, 0 while the clock does not run.
     */
    long timeLeftMillis() {
        return stage == Stage.FIGHTING ? Math.max(0, fightEnd - tick) * MILLIS_PER_TICK : 0;
    }

    /**
     * Tells a client that became ready late what it has missed.
     */
    void resend(Player player) {
        Fighter fighter = fighters.get(player.getUniqueId());
        if (fighter != null && stage != Stage.OVER) {
            hudChanged(fighter);
            syncBoss(true);
            zones.resend(player);
        }
    }

    private boolean isVulnerable() {
        return stage == Stage.FIGHTING || stage == Stage.APPEARING && tick >= VULNERABLE_TICK;
    }

    boolean canThrow(Player player) {
        Fighter fighter = fighters.get(player.getUniqueId());
        return fighter != null && !fighter.isFrozen() && isVulnerable();
    }

    boolean isFrozen(Player player) {
        Fighter fighter = fighters.get(player.getUniqueId());
        return fighter != null && fighter.isFrozen();
    }

    /**
     * Every tick.
     */
    void tick() {
        if (stage == Stage.OVER) {
            return;
        }
        tick++;
        fighters.values().forEach(Fighter::follow);
        runDelayed();

        switch (stage) {
            case APPEARING -> appear();
            case FIGHTING -> {
                if (tick >= fightEnd || isWipedOut()) {
                    defeat();
                } else {
                    brain.tick();
                    if (!brain.isShifting() && !brain.isStunned()) {
                        storm.tick();
                    }
                    dropBonuses();
                }
            }
            case DYING -> die();
            case DEFEATED -> retreat();
            default -> {
            }
        }
        if (stage == Stage.OVER) {
            return;
        }

        aggro.tick();
        frost.tick();
        lanterns.tick();
        minions.tick();
        hazards.tick();
        gifts.tick();
        waves.tick();
        projectiles.tick();
        snowballs.tick();
        zones.tick();

        syncBoss(false);
        if (tick % SNOWBALL_PERIOD == 0 && isVulnerable()) {
            fighters.values().forEach(this::giveSnowballs);
        }
        if (tick % RADAR_PERIOD == 0) {
            sendRadar();
        }
        if (tick % HUD_PERIOD == 0) {
            fighters.values().forEach(this::hudChanged);
            keepOnArena();
        }
    }

    /**
     * Whether nobody is left standing.
     */
    private boolean isWipedOut() {
        return !fighters.isEmpty() && fighters.values().stream().allMatch(Fighter::isFrozen);
    }

    private void runDelayed() {
        if (delayed.isEmpty() || delayed.peek().tick() > tick) {
            return;
        }
        // Taken out first: an action added while these run waits for the next tick.
        List<Delayed> due = new ArrayList<>();
        while (!delayed.isEmpty() && delayed.peek().tick() <= tick) {
            due.add(delayed.poll());
        }
        due.forEach(entry -> entry.action().run());
    }

    private void appear() {
        if (tick == VULNERABLE_TICK) {
            toast(ArenaPayload.STYLE_GOOD, config.getMessages().getVulnerable());
            fighters.values().forEach(this::giveSnowballs);
        }
        if (tick >= AWAKE_TICK) {
            stage = Stage.FIGHTING;
            fightEnd = tick + ticks(config.getFightDuration());
            toast(ArenaPayload.STYLE_DANGER, config.getMessages().getAwakened());
            fx.sound(arena.getHydra(), Sound.ENTITY_WITHER_SPAWN, 2f, 0.8f);
            brain.begin();
            storm.delay();
            nextBonus = tick + bonusPause();
        }
    }

    private int bonusPause() {
        return (int) (ticks(config.getGifts().getInterval()) * ThreadLocalRandom.current().nextDouble(0.7, 1.3));
    }

    /**
     * Now and then a gift falls by itself.
     */
    private void dropBonuses() {
        if (tick < nextBonus) {
            return;
        }
        nextBonus = tick + bonusPause();
        if (gifts.count() < config.getGifts().getMaxActive()) {
            gifts.drop();
        }
    }

    private void decide(Stage next) {
        stage = next;
        stageStart = tick;
        brain.stop();
        delayed.clear();
        minions.clear();
        hazards.clear();
        gifts.clear();
        waves.clear();
        projectiles.clear();
        snowballs.clear();
        zones.clear();
        frost.thawEverybody();
        fighters.values().forEach(this::takeSnowballs);
    }

    private void win() {
        decide(Stage.DYING);
        animate("death");
        fx.sound(arena.getHydra(), Sound.ENTITY_ENDERDRAGON_DEATH, 3f, 1f);
        onDecided.accept(true);
    }

    private void die() {
        long time = tick - stageStart;
        if (time == COLLAPSE_END_TICK) {
            Location center = arena.floor(arena.getHydra()).add(0, 1, 0);
            fx.burst(WadaParticle.VOID, center, 80, config.getBoss().getHitboxRadius());
            gifts.rain(center, 8);
        }
        if (time >= DEATH_TICKS) {
            stage = Stage.OVER;
        }
    }

    private void defeat() {
        decide(Stage.DEFEATED);
        animate("idle");
        toast(ArenaPayload.STYLE_DANGER, config.getMessages().getDefeat());
        fx.repeat(WadaParticle.VOID, arena.floor(arena.getHydra()).add(0, 2, 0),
                SpawnZone.sphere(config.getBoss().getHitboxRadius()), 4, ticks(config.getDefeatDuration()));
        onDecided.accept(false);
    }

    private void retreat() {
        long time = tick - stageStart;
        if (time == DEFEAT_HIDE_TICK) {
            removeMob();
            syncBoss(true);
        }
        if (time >= ticks(config.getDefeatDuration())) {
            stage = Stage.OVER;
        }
    }

    /**
     * The pause between two snowballs of the player.
     */
    int cooldownTicks(Player player) {
        Fighter fighter = fighters.get(player.getUniqueId());
        return fighter != null && fighter.has(HydraBuff.FLURRY, tick)
                ? config.getGifts().getFlurryCooldownTicks() : config.getSnowballs().getCooldownTicks();
    }

    void onThrow(Snowball snowball, Player shooter) {
        snowballs.track(snowball, shooter);
    }

    void onLand(Snowball snowball) {
        snowballs.land(snowball);
    }

    private void removeMob() {
        mob = null;
    }

    List<HydraTarget> snowTargets() {
        List<HydraTarget> targets = minions.targets();
        if (mob != null) {
            // The heads come before the body: they stick out of it, and a hit on one counts more.
            for (HydraHead head : HydraHead.values()) {
                targets.add(new HydraTarget() {
                    @Override
                    public boolean contains(double x, double y, double z) {
                        return mob != null && inHead(head(head), x, y, z);
                    }

                    @Override
                    public void hit(Fighter by) {
                        hitHead(by, head);
                    }
                });
            }
            targets.add(new HydraTarget() {
                @Override
                public boolean contains(double x, double y, double z) {
                    return mob != null && mob.contains(x, y, z);
                }

                @Override
                public void hit(Fighter by) {
                    damage(by);
                }
            });
        }
        return targets;
    }

    private boolean inHead(Location mouth, double x, double y, double z) {
        double reach = config.getBoss().getHeadHitboxRadius();
        return Math.abs(x - mouth.getX()) <= reach && Math.abs(y - mouth.getY()) <= reach
                && Math.abs(z - mouth.getZ()) <= reach;
    }

    private void hitHead(Fighter by, HydraHead head) {
        fx.burst(WadaParticle.STARS, head(head), 4, 0.5);
        damage(by, config.getBoss().getHeadDamageMultiplier());
    }

    private boolean isShielded() {
        return minions.hasElves();
    }

    void damage(Fighter by) {
        damage(by, 1);
    }

    /**
     * @param multiplier how much more than a plain hit of the body it counts
     */
    private void damage(Fighter by, double multiplier) {
        if (!isVulnerable()) {
            return;
        }
        if (brain.isShifting()) {
            fx.burst(WadaParticle.SHATTER, head(HydraHead.MID), 3, 1);
            return;
        }
        FrostHydraConfig.Snowballs settings = config.getSnowballs();
        double amount = (by.has(HydraBuff.VOLLEY, tick) ? settings.getVolleyDamage() : settings.getDamage())
                * multiplier;
        if (brain.isStunned()) {
            amount *= settings.getStunMultiplier();
        }
        if (isShielded()) {
            amount *= settings.getShieldMultiplier();
        }
        health = Math.max(0, health - amount);
        by.addScore(config.getScore().getHydraHit(), tick);
        Player player = by.player();
        if (player != null) {
            ArenaSounds.play(player, NewYearSound.SNOWBALL_HIT, 0.5f, 1f);
        }

        if (health <= 0) {
            win();
            return;
        }
        // The share of the health that is gone, in whole steps: one gift each.
        int steps = (int) Math.floor((1 - health / maxHealth) / config.getGifts().getHealthStep() + 1.0E-9);
        while (droppedGifts < steps) {
            droppedGifts++;
            gifts.drop();
        }
        aggro.onHit(by);
        brain.onHit(by);

        double share = health / maxHealth;
        int reached = share <= config.getBoss().getThirdPhaseHealth() ? 3
                : share <= config.getBoss().getSecondPhaseHealth() ? 2 : 1;
        if (reached > phase) {
            phase = reached;
            brain.enterPhase(phase);
        }
    }

    private void giveSnowballs(Fighter fighter) {
        Player player = fighter.player();
        if (player == null) {
            return;
        }
        // Only what is missing is sent again: items that are set every second flicker in the hand.
        for (int slot = 0; slot < HOTBAR_SLOTS; slot++) {
            ItemStack held = player.getInventory().getItem(slot);
            if (held == null || held.getType() != Material.SNOW_BALL
                    || held.getAmount() != config.getSnowballs().getStack()) {
                player.getInventory().setItem(slot,
                        new ItemStack(Material.SNOW_BALL, config.getSnowballs().getStack()));
            }
        }
    }

    void refill(Player player) {
        Fighter fighter = fighters.get(player.getUniqueId());
        if (fighter != null && isVulnerable()) {
            giveSnowballs(fighter);
        }
    }

    private void takeSnowballs(Fighter fighter) {
        Player player = fighter.player();
        if (player != null) {
            player.getInventory().clear();
        }
    }

    private FrostHydraPayload.Boss boss() {
        if (mob == null) {
            return new FrostHydraPayload.Boss();
        }
        int need = brain.interruptNeed();
        return new FrostHydraPayload.Boss(
                true,
                mob.display(),
                mob.position(),
                mob.modelYaw(),
                Math.round(facing.yaw()),
                Math.round(health / maxHealth * 1000) / 1000.0,
                config.getBoss().getSecondPhaseHealth(),
                config.getBoss().getThirdPhaseHealth(),
                phase,
                isVulnerable() || stage == Stage.DYING,
                isShielded(),
                brain.isStunned(),
                need > 0 ? Math.min(need, brain.interruptHits()) : 0,
                need);
    }

    /**
     * Tells the clients about the hydra when something changed, a few times a second at most.
     */
    private void syncBoss(boolean now) {
        if (!now && tick - sentBossAt < BOSS_PERIOD) {
            return;
        }
        FrostHydraPayload.Boss state = boss();
        if (!now && state.equals(sentBoss) && tick - sentBossAt < BOSS_REFRESH) {
            return;
        }
        sentBoss = state;
        sentBossAt = tick;
        players().forEach(player -> messageService.send(player, FrostHydraPayload.BOSS, state));
    }

    /**
     * Sends the player everything the HUD shows.
     */
    void hudChanged(Fighter fighter) {
        Player player = fighter.player();
        if (player == null) {
            return;
        }
        List<FrostHydraPayload.Buff> buffs = new ArrayList<>();
        fighter.getBuffs().forEach((buff, end) -> {
            if (end > tick) {
                buffs.add(new FrostHydraPayload.Buff(buff.name(), (end - tick) * MILLIS_PER_TICK,
                        config.getGifts().getBuffDuration().toMillis(),
                        config.getGifts().getBuffTextures().getOrDefault(buff.name(), "")));
            }
        });
        messageService.send(player, FrostHydraPayload.HUD, new FrostHydraPayload.Hud(
                true,
                (int) Math.round(fighter.getFrost()),
                (int) Math.round(config.getFrost().getLimit()),
                fighter.isFrozen() ? Math.max(0, fighter.getFrozenUntil() - tick) * MILLIS_PER_TICK : 0,
                fighter.isFrozen() ? frost.revivePercent(fighter) : 0,
                buffs));
    }

    /**
     * Sends every player the map of the fight: the things on the arena and the team mates.
     */
    private void sendRadar() {
        List<FrostHydraPayload.Mark> things = new ArrayList<>();
        things.addAll(lanterns.marks());
        things.addAll(gifts.marks());
        things.addAll(minions.marks());
        Location hydra = arena.getHydra();
        for (Player player : players()) {
            List<FrostHydraPayload.Mark> marks = new ArrayList<>(things);
            for (Fighter other : fighters.values()) {
                Player mate = other.player();
                if (mate != null && mate != player) {
                    marks.add(HydraMarks.of(other.isFrozen() ? FrostHydraPayload.MARK_ALLY_FROZEN
                            : FrostHydraPayload.MARK_ALLY, mate.getLocation(), mate.getUniqueId()));
                }
            }
            messageService.send(player, FrostHydraPayload.RADAR,
                    new FrostHydraPayload.Radar(config.getArenaRadius(), hydra.getX(), hydra.getZ(), marks));
        }
    }

    private void keepOnArena() {
        double limit = arena.getPlayerSpawn().getY() - config.getFallDepth();
        for (Player player : players()) {
            if (player.getLocation().getY() < limit) {
                player.setFallDistance(0);
                player.teleport(arena.spawnAround(config.getSpawnSpread()));
            }
        }
    }

    /**
     * The player left the fight for good, their points are gone.
     */
    void leave(UUID id) {
        Fighter fighter = fighters.remove(id);
        if (fighter != null) {
            frost.release(fighter);
            Player player = fighter.player();
            if (player != null) {
                clearPlayer(player);
            }
        }
    }

    private void clearPlayer(Player player) {
        messageService.send(player, FrostHydraPayload.HUD, new FrostHydraPayload.Hud());
        messageService.send(player, FrostHydraPayload.BOSS, new FrostHydraPayload.Boss());
        player.resetPlayerWeather();
        player.getInventory().clear();
        player.removePotionEffect(PotionEffectType.SPEED);
        player.removePotionEffect(PotionEffectType.SLOW);
    }

    /**
     * Players by points, the best first.
     */
    List<Fighter> ranking() {
        return fighters.values().stream()
                .sorted(Comparator.comparingInt(Fighter::getScore).reversed()
                        .thenComparingLong(Fighter::getScoredAt))
                .toList();
    }

    /**
     * Removes everything of the fight from the arena and the screens of the players.
     */
    void dispose() {
        stage = Stage.OVER;
        lanterns.clear();
        removeMob();
        brain.stop();
        delayed.clear();
        minions.clear();
        hazards.clear();
        gifts.clear();
        waves.clear();
        projectiles.clear();
        snowballs.clear();
        zones.clear();
        for (Fighter fighter : fighters.values()) {
            frost.release(fighter);
            Player player = fighter.player();
            if (player != null) {
                clearPlayer(player);
            }
        }
        fx.clear();
    }

}
