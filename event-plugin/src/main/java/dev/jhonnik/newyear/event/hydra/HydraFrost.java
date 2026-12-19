package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.List;

/**
 * The frostbite of the players: it is added by the attacks, goes down by itself and faster at a lantern, and a full one
 * turns the player into an ice block. Team mates set them free by sneaking next to them; alone the ice melts only after
 * a long time.
 */
final class HydraFrost {

    private static final double TICKS_PER_SECOND = 20;
    /**
     * The block of ice is the head of an armor stand: this much above the feet of the player.
     */
    private static final double ICE_HEIGHT = 0.7;
    private static final double TEXT_HEIGHT = 2.7;
    private static final double BAR_HEIGHT = 2.35;
    private static final int SHOW_PERIOD = 4;
    /**
     * More helpers than this do not make it faster.
     */
    private static final int MAX_HELPERS = 2;
    /**
     * Without helpers the progress goes back at this part of the speed of one helper.
     */
    private static final double LOSS = 0.5;

    private final FrostHydraFight fight;

    HydraFrost(FrostHydraFight fight) {
        this.fight = fight;
    }

    /**
     * Whether the cold does nothing to the player now.
     */
    private boolean isSafe(Fighter fighter) {
        long tick = fight.now();
        return fighter.isFrozen() || fighter.getImmuneUntil() > tick || fighter.has(HydraBuff.SWEATER, tick);
    }

    void add(Fighter fighter, double amount) {
        if (isSafe(fighter)) {
            return;
        }
        double limit = fight.config().getFrost().getLimit();
        fighter.setFrost(Math.min(limit, fighter.getFrost() + amount));
        if (fighter.getFrost() >= limit) {
            freeze(fighter);
        }
        fight.hudChanged(fighter);
    }

    void freezeAtOnce(Fighter fighter) {
        add(fighter, fight.config().getFrost().getLimit());
    }

    private void freeze(Fighter fighter) {
        Player player = fighter.player();
        if (player == null) {
            return;
        }
        fighter.setFrozenUntil(fight.now() + FrostHydraFight.ticks(fight.config().getFrost().getFrozenDuration()));
        fighter.setRevive(0);
        player.setVelocity(new Vector(0, 0, 0));
        Location at = player.getLocation();
        fighter.setIce(HydraFx.marker(at.clone().add(0, ICE_HEIGHT, 0), Material.ICE, true));
        fighter.setIceText(fight.fx().text(NewYearI18n.FROST_HYDRA_REVIVE_HINT, at.clone().add(0, TEXT_HEIGHT, 0), 1.2));
        fight.fx().burst(WadaParticle.FROSTBITE, at.clone().add(0, 1, 0), 30, 0.8);
        fight.fx().sound(at, Sound.BLOCK_GLASS_BREAK, 1.5f, 0.6f);
        fight.messenger().feed(List.of(player), ArenaPayload.STYLE_DANGER,
                fight.config().getMessages().getFrozen());
        fight.toastOthers(fighter, fight.config().getMessages().getTeammateFrozen());
    }

    private int reviveTicks() {
        return FrostHydraFight.ticks(fight.config().getFrost().getReviveDuration());
    }

    int revivePercent(Fighter fighter) {
        return (int) Math.min(100, fighter.getRevive() * 100 / Math.max(1, reviveTicks()));
    }

    private void thaw(Fighter fighter) {
        FrostHydraConfig.Frost settings = fight.config().getFrost();
        release(fighter);
        fighter.setFrost(settings.getThawedFrost());
        fighter.setImmuneUntil(fight.now() + FrostHydraFight.ticks(settings.getThawedImmunity()));
        Player player = fighter.player();
        if (player != null) {
            fight.fx().burst(WadaParticle.SHATTER, player.getLocation().add(0, 1, 0), 30, 0.8);
            fight.fx().sound(player.getLocation(), Sound.BLOCK_GLASS_BREAK, 1.5f, 1.4f);
        }
        fight.hudChanged(fighter);
    }

    /**
     * The bar under the words over the ice: it is there while somebody sets the player free.
     */
    private void showRevive(Fighter fighter, Location at) {
        if (fighter.getRevive() <= 0) {
            removeBar(fighter);
            return;
        }
        double part = revivePercent(fighter) / 100.0;
        if (fighter.getIceBar() == null) {
            fighter.setIceBar(fight.fx().bar(at, part, Palette.BLUE_LIGHT));
        } else {
            fight.fx().moveBar(fighter.getIceBar(), at);
            fight.fx().setBar(fighter.getIceBar(), part);
        }
    }

    private void removeBar(Fighter fighter) {
        if (fighter.getIceBar() != null) {
            fight.fx().removeBar(fighter.getIceBar());
            fighter.setIceBar(null);
        }
    }

    /**
     * Removes the ice of a player without anything else.
     */
    void release(Fighter fighter) {
        fighter.setFrozenUntil(0);
        fighter.setRevive(0);
        if (fighter.getIce() != null) {
            fighter.getIce().remove();
            fighter.setIce(null);
        }
        if (fighter.getIceText() != null) {
            fight.fx().removeText(fighter.getIceText());
            fighter.setIceText(null);
        }
        removeBar(fighter);
    }

    void thawEverybody() {
        for (Fighter fighter : fight.fighters()) {
            if (fighter.isFrozen()) {
                thaw(fighter);
            }
        }
    }

    /**
     * Every tick.
     */
    void tick() {
        FrostHydraConfig.Frost settings = fight.config().getFrost();
        for (Fighter fighter : fight.fighters()) {
            Player player = fighter.player();
            if (player == null) {
                continue;
            }
            if (fighter.isFrozen()) {
                tickFrozen(fighter, player);
                continue;
            }
            double decay = fight.lanterns().warms(player.getLocation())
                    ? settings.getLanternDecayPerSecond() : settings.getDecayPerSecond();
            if (fighter.has(HydraBuff.WARMTH, fight.now())) {
                decay *= fight.config().getGifts().getWarmthDecayMultiplier();
            }
            fighter.setFrost(Math.max(0, fighter.getFrost() - decay / TICKS_PER_SECOND));
        }
    }

    private void tickFrozen(Fighter fighter, Player player) {
        if (fight.now() >= fighter.getFrozenUntil()) {
            thaw(fighter);
            return;
        }
        double radius = fight.config().getFrost().getReviveRadius();
        Location at = player.getLocation();
        List<Fighter> helpers = fight.targetsIn(at, radius).stream()
                .filter(helper -> helper.player().isSneaking())
                .toList();
        fighter.setRevive(helpers.isEmpty()
                ? Math.max(0, fighter.getRevive() - LOSS)
                : fighter.getRevive() + Math.min(MAX_HELPERS, helpers.size()));

        if (fighter.getRevive() >= reviveTicks()) {
            for (Fighter helper : helpers) {
                helper.addScore(fight.config().getScore().getRevive(), fight.now());
                fight.hudChanged(helper);
            }
            thaw(fighter);
            return;
        }

        if (fight.now() % SHOW_PERIOD != 0) {
            return;
        }
        // A player who was frozen in the air still falls.
        fighter.getIce().teleport(at.clone().add(0, ICE_HEIGHT, 0));
        fight.fx().moveText(fighter.getIceText(), at.clone().add(0, TEXT_HEIGHT, 0));
        showRevive(fighter, at.clone().add(0, BAR_HEIGHT, 0));
        // The circle in which the team mates have to sneak.
        fight.fx().ring(helpers.isEmpty() ? WadaParticle.FROST : WadaParticle.STARDUST, fight.arena().floor(at), radius);
        if (!helpers.isEmpty()) {
            fight.fx().sound(at, Sound.BLOCK_NOTE_CHIME, 0.4f, 0.8f + revivePercent(fighter) / 100f);
        }
        fight.hudChanged(fighter);
    }

}
