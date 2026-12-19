package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Decides what the hydra does: the pauses, which attack comes, breaking off a gathered one and the stun after it.
 */
final class HydraBrain {

    private static final int STARS_PERIOD = 10;
    /**
     * The idle animation of every phase and how long one loop of it is. An attack starts when a loop ends, then the
     * model does not jump.
     */
    private static final String[] IDLE = {"idle_p1", "idle_p2", "idle_p3"};
    private static final int[] IDLE_LOOP = {48, 40, 32};
    /**
     * Stuns at least this long use the longer animation.
     */
    private static final int LONG_STUN = 100;
    /**
     * After this many attacks on single players comes one on everybody.
     */
    private static final int MAX_AIMED = 2;
    private static final float IDLE_TURN = 5;

    private final FrostHydraFight fight;
    private final Map<HydraAttackType, Long> usedAt = new EnumMap<>(HydraAttackType.class);
    private HydraAttack attack;
    private long attackStart;
    private HydraAttackType last;
    /**
     * Attacks in a row that went for single players.
     */
    private int aimed;
    /**
     * The attack that opens a new phase and has not come yet.
     */
    private HydraAttackType entry;
    private long pauseUntil;
    /**
     * The attack the hydra has picked and gathers itself for: the players see it coming before it starts.
     */
    private HydraAttackType preparing;
    private long preparedAt;
    private long stunUntil;
    private int hits;
    private final Set<UUID> hitters = new HashSet<>();
    private long restStart;
    private int restLoop = IDLE_LOOP[0];

    HydraBrain(FrostHydraFight fight) {
        this.fight = fight;
    }

    void begin() {
        rest();
    }

    /**
     * The hydra goes back to idle, picks whom to go after next and waits.
     */
    private void rest() {
        fight.aggro().next();
        fight.animate(IDLE[fight.phase() - 1]);
        restStart = fight.now();
        restLoop = IDLE_LOOP[fight.phase() - 1];
        // The pause is made of whole loops.
        pauseUntil = restStart + (long) Math.ceil((double) pause() / restLoop) * restLoop;
    }

    /**
     * Whatever the hydra did is dropped and it turns to the next phase. Its first new attack follows right after.
     */
    void enterPhase(int phase) {
        if (attack != null) {
            attack.abort();
        }
        stunUntil = 0;
        preparing = null;
        entry = phase == 2 ? HydraAttackType.FROST_BREATH : HydraAttackType.ABSOLUTE_ZERO;
        run(new PhaseShiftAttack(fight));
    }

    /**
     * While it turns to the next phase the hydra cannot be hurt.
     */
    boolean isShifting() {
        return attack instanceof PhaseShiftAttack;
    }

    boolean isStunned() {
        return stunUntil > fight.now();
    }

    long stunLeft() {
        return Math.max(0, stunUntil - fight.now());
    }

    private int pause() {
        FrostHydraConfig.Boss boss = fight.config().getBoss();
        return FrostHydraFight.ticks(switch (fight.phase()) {
            case 1 -> boss.getFirstPhasePause();
            case 2 -> boss.getSecondPhasePause();
            default -> boss.getThirdPhasePause();
        });
    }

    /**
     * Every tick of the fight.
     */
    void tick() {
        if (stunUntil > 0) {
            if (isStunned()) {
                if (fight.now() % STARS_PERIOD == 0) {
                    fight.showStun();
                }
                return;
            }
            stunUntil = 0;
            rest();
        }

        if (preparing != null) {
            watch();
            if (fight.now() < preparedAt) {
                return;
            }
            HydraAttackType type = preparing;
            preparing = null;
            run(type.create(fight));
            return;
        }

        if (attack != null) {
            int time = (int) (fight.now() - attackStart);
            if (time < attack.duration()) {
                turn(attack.look(time));
                attack.tick(time);
                return;
            }
            attack = null;
            rest();
        }

        watch();
        boolean loopEnds = (fight.now() - restStart) % restLoop == 0;
        if (!loopEnds || entry == null && fight.now() < pauseUntil) {
            return;
        }
        if (fight.targets().isEmpty()) {
            // Nobody to attack: wait for somebody to thaw.
            return;
        }
        start(entry != null ? entry : choose());
        entry = null;
    }

    private void turn(HydraAttack.Look look) {
        if (look != null) {
            fight.turnTo(look.point(), look.side(), look.speed());
        }
    }

    /**
     * Between the attacks the hydra turns after the player it is going to attack.
     */
    private void watch() {
        Fighter victim = fight.aggro().victim();
        if (victim != null) {
            fight.turnTo(victim.player().getLocation(), 0, IDLE_TURN);
        }
    }

    private boolean isPossible(HydraAttackType type) {
        if (type.phase() > fight.phase()) {
            return false;
        }
        return type != HydraAttackType.SNOWMAN_BOMB
                || fight.minions().snowmen() < fight.config().getAttacks().getSnowmanLimit();
    }

    private HydraAttackType choose() {
        List<HydraAttackType> pool = new ArrayList<>();
        for (HydraAttackType type : HydraAttackType.values()) {
            if (!isPossible(type)) {
                continue;
            }
            if (type.isStrong()) {
                Long used = usedAt.get(type);
                if (used == null
                        || fight.now() - used >= FrostHydraFight.ticks(type.cooldown(fight.config().getAttacks()))) {
                    return type;
                }
            } else if (type != last && (aimed < MAX_AIMED || type.isGeneral())) {
                pool.add(type);
            }
        }
        return pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
    }

    private void start(HydraAttackType type) {
        usedAt.put(type, fight.now());
        last = type;
        aimed = type.isGeneral() ? 0 : aimed + 1;
        Duration lead = fight.config().getAttacks().getLeadIn().getOrDefault(type.name(), Duration.ZERO);
        if (lead.isZero()) {
            run(type.create(fight));
            return;
        }
        preparing = type;
        preparedAt = fight.now() + FrostHydraFight.ticks(lead);
        fight.startGathering(type.isStrong());
    }

    private void run(HydraAttack next) {
        hits = 0;
        hitters.clear();
        attack = next;
        attackStart = fight.now();
        fight.animate(attack.animation() + "_full");
        attack.start();
        turn(attack.look(0));
        attack.tick(0);
    }

    /**
     * The window of the attack that can be broken off now, or {@code null}.
     */
    private HydraAttack.Interrupt window() {
        if (attack == null) {
            return null;
        }
        HydraAttack.Interrupt window = attack.interrupt();
        long time = fight.now() - attackStart;
        return window != null && time >= window.fromTick() && time <= window.toTick() ? window : null;
    }

    int interruptHits() {
        return hits;
    }

    /**
     * Hits needed to break off the gathered attack, 0 when nothing can be broken off now.
     */
    int interruptNeed() {
        HydraAttack.Interrupt window = window();
        return window == null ? 0 : (int) Math.ceil(window.hitsPerPlayer() * fight.startPlayers());
    }

    /**
     * A snowball hit the hydra.
     */
    void onHit(Fighter by) {
        HydraAttack.Interrupt window = window();
        if (window == null) {
            return;
        }
        hits++;
        hitters.add(by.getId());
        if (hits < interruptNeed()) {
            return;
        }

        attack.abort();
        attack = null;
        int stun = FrostHydraFight.ticks(window.stun());
        fight.animate(stun >= LONG_STUN ? "stun_6" : "stun_3");
        stunUntil = fight.now() + stun;
        for (UUID id : hitters) {
            Fighter fighter = fight.fighter(id);
            if (fighter != null) {
                fighter.addScore(fight.config().getScore().getInterrupt(), fight.now());
                fight.hudChanged(fighter);
            }
        }
        for (int i = 0; i < window.gifts(); i++) {
            fight.gifts().drop();
        }
        fight.toast(ArenaPayload.STYLE_GOOD, fight.config().getMessages().getInterrupted());
    }

    void stop() {
        if (attack != null) {
            attack.abort();
            attack = null;
        }
        entry = null;
        preparing = null;
        stunUntil = 0;
    }

}
