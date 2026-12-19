package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.arena.ArenaPayload;
import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.EulerAngle;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The gifts that fall while the hydra loses health. A player takes one by walking into it and gets a random buff.
 */
final class HydraGifts {

    private static final double PICKUP_RADIUS = 1.6;
    private static final double PICKUP_HEIGHT = 2.5;
    /**
     * The armor stand is this much below the floor, the block on its head is above it.
     */
    private static final double STAND_DROP = 0.9;
    private static final double SPIN = 0.22;
    private static final int PERIOD = 2;
    private static final int SPARKLE_PERIOD = 10;
    private static final double COLUMN = 5;

    private record Gift(ArmorStand stand, Location at, long until) {
    }

    private final FrostHydraFight fight;
    private final List<Gift> gifts = new ArrayList<>();
    private double spin;

    HydraGifts(FrostHydraFight fight) {
        this.fight = fight;
    }

    int count() {
        return gifts.size();
    }

    List<FrostHydraPayload.Mark> marks() {
        return gifts.stream().map(gift -> HydraMarks.of(FrostHydraPayload.MARK_GIFT, gift.at())).toList();
    }

    void drop() {
        FrostHydraConfig.Gifts settings = fight.config().getGifts();
        Location at = fight.arena().randomPoint(settings.getMinHydraDistance(), fight.config().getArenaRadius() - 1,
                fight.yaw(), 180);
        ArmorStand stand = HydraFx.marker(at.clone().add(0, -STAND_DROP, 0), Material.CHEST, true);
        gifts.add(new Gift(stand, at, fight.now() + FrostHydraFight.ticks(settings.getLifetime())));
        fight.fx().line(WadaParticle.GOLDDUST, at.clone().add(0, 6, 0), at, 20);
    }

    /**
     * Every tick.
     */
    void tick() {
        if (gifts.isEmpty() || fight.now() % PERIOD != 0) {
            return;
        }
        spin += SPIN;
        EulerAngle pose = new EulerAngle(0, spin, 0);
        Iterator<Gift> iterator = gifts.iterator();
        while (iterator.hasNext()) {
            Gift gift = iterator.next();
            Fighter taker = null;
            for (Fighter fighter : fight.targets()) {
                Location where = fighter.player().getLocation();
                if (FrostHydraMap.flatDistance(where, gift.at()) <= PICKUP_RADIUS
                        && Math.abs(where.getY() - gift.at().getY()) <= PICKUP_HEIGHT) {
                    taker = fighter;
                    break;
                }
            }
            if (taker == null && gift.until() > fight.now()) {
                gift.stand().setHeadPose(pose);
                if (fight.now() % SPARKLE_PERIOD == 0) {
                    // A column of light, so it is found from afar.
                    fight.fx().line(WadaParticle.GOLDDUST, gift.at().clone().add(0, COLUMN, 0), gift.at(), 8);
                    fight.fx().burst(WadaParticle.STARDUST, gift.at().clone().add(0, 1, 0), 4, 0.5);
                }
                continue;
            }
            gift.stand().remove();
            iterator.remove();
            if (taker != null) {
                give(taker);
            }
        }
    }

    private void give(Fighter fighter) {
        FrostHydraConfig.Gifts settings = fight.config().getGifts();
        HydraBuff buff = HydraBuff.values()[ThreadLocalRandom.current().nextInt(HydraBuff.values().length)];
        int duration = FrostHydraFight.ticks(settings.getBuffDuration());
        fighter.getBuffs().put(buff, fight.now() + duration);
        Player player = fighter.player();
        if (buff == HydraBuff.SLED) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, duration, settings.getSledAmplifier()), true);
        }
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.4f);
        fight.messenger().feed(List.of(player), ArenaPayload.STYLE_GOOD, switch (buff) {
            case SWEATER -> NewYearI18n.FROST_HYDRA_GIFT_SWEATER;
            case VOLLEY -> NewYearI18n.FROST_HYDRA_GIFT_VOLLEY;
            case SLED -> NewYearI18n.FROST_HYDRA_GIFT_SLED;
            case WARMTH -> NewYearI18n.FROST_HYDRA_GIFT_WARMTH;
            case FLURRY -> NewYearI18n.FROST_HYDRA_GIFT_FLURRY;
        });
        fight.hudChanged(fighter);
    }

    /**
     * Gifts that only look nice, for the end of a victory.
     */
    void rain(Location center, int count) {
        for (int i = 0; i < count; i++) {
            fight.fx().burst(WadaParticle.CONFETTI, center.clone().add(0, 4 + i % 4, 0), 25, 4);
        }
    }

    void clear() {
        gifts.forEach(gift -> gift.stand().remove());
        gifts.clear();
    }

}
