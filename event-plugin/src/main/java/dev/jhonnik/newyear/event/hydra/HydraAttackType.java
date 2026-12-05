package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;

/**
 * The attacks of the hydra: from which phase they come, and the cooldown of the strong ones. A strong attack that is
 * ready comes first, in the order they are listed here; the others are taken at random. A general attack threatens
 * everybody, not a single player.
 */
enum HydraAttackType {

    ABSOLUTE_ZERO(3, true, FrostHydraConfig.Attacks::getAbsoluteZeroCooldown),
    ICE_METEOR(3, true, FrostHydraConfig.Attacks::getMeteorCooldown),
    ICE_ELVES(2, false, FrostHydraConfig.Attacks::getElvesCooldown),
    ICE_CROSS(2, true, FrostHydraConfig.Attacks::getCrossCooldown),
    SNOWBALL(1, false, null),
    ICICLE_SHOT(1, false, null),
    SNOWMAN_BOMB(1, false, null),
    SHOCKWAVE(1, true, null),
    SNOW_SPLASH(1, true, null),
    FROST_BREATH(2, false, null),
    ICICLE_RAIN(2, true, null);

    private final int phase;
    private final boolean general;
    private final Function<FrostHydraConfig.Attacks, Duration> cooldown;

    HydraAttackType(int phase, boolean general, Function<FrostHydraConfig.Attacks, Duration> cooldown) {
        this.phase = phase;
        this.general = general;
        this.cooldown = cooldown;
    }

    int phase() {
        return phase;
    }

    boolean isGeneral() {
        return general;
    }

    boolean isStrong() {
        return cooldown != null;
    }

    Duration cooldown(FrostHydraConfig.Attacks attacks) {
        return cooldown.apply(attacks);
    }

    HydraAttack create(FrostHydraFight fight) {
        return switch (this) {
            case ABSOLUTE_ZERO -> new AbsoluteZeroAttack(fight);
            case ICE_METEOR -> new IceMeteorAttack(fight);
            case ICE_ELVES -> new IceElvesAttack(fight);
            case ICE_CROSS -> new IceCrossAttack(fight);
            case SNOWBALL -> new SnowballStrikeAttack(fight,
                    HydraHead.values()[ThreadLocalRandom.current().nextInt(HydraHead.values().length)]);
            case ICICLE_SHOT -> new IcicleShotAttack(fight);
            case SNOWMAN_BOMB -> new SnowmanBombAttack(fight);
            case SHOCKWAVE -> new ShockwaveAttack(fight);
            case SNOW_SPLASH -> new SnowSplashAttack(fight);
            case FROST_BREATH -> new FrostBreathAttack(fight);
            case ICICLE_RAIN -> new IcicleRainAttack(fight);
        };
    }

}
