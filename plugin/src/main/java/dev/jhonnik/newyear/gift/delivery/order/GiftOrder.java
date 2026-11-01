package dev.jhonnik.newyear.gift.delivery.order;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.jhonnik.newyear.gift.delivery.Chimney;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;

@Getter
public class GiftOrder {

    private final UUID id = UUID.randomUUID();

    private final Chimney chimney;

    private final String worldId;
    private final String giftName;
    private final String giftDisplayName;

    private final Display giftDisplay;
    private final Rarity giftRarity;
    private final int giftLevel;
    private final GiftWrapping wrapping;

    private final long startedAtMillis;
    private final long expiresAtMillis;

    private final double minBonus;
    private final double maxBonus;

    public GiftOrder(
            Chimney chimney,
            Gift gift,
            long startedAtMillis,
            int durationSeconds,
            double minBonus,
            double maxBonus
    ) {
        this.chimney = Objects.requireNonNull(chimney);
        this.worldId = chimney.worldId();
        this.giftName = Objects.requireNonNull(gift.getName());
        this.giftDisplayName = gift.getDisplayName();

        this.giftDisplay = gift.getDisplay() == null ? null : gift.getDisplay().copy();
        this.giftRarity = gift.getRarity();
        this.giftLevel = gift.getLevel();
        this.wrapping = gift.getWrapping();

        this.startedAtMillis = startedAtMillis;
        this.expiresAtMillis = startedAtMillis + durationSeconds * 1000L;

        this.minBonus = minBonus;
        this.maxBonus = maxBonus;
    }

    public boolean isExpired(long nowMillis) {
        return nowMillis >= expiresAtMillis;
    }

    public boolean matches(Gift gift) {
        return gift != null
                && giftRarity == gift.getRarity()
                && giftRarity == gift.getToyRarity()
                && giftLevel == gift.getLevel()
                && wrapping == gift.getWrapping();
    }

    public double getBonus(long nowMillis) {
        if (isExpired(nowMillis)) {
            return 0.0;
        }

        double remaining = (expiresAtMillis - nowMillis) / (double) (expiresAtMillis - startedAtMillis);

        remaining = Math.max(0.0, Math.min(1.0, remaining));

        return minBonus + (maxBonus - minBonus) * remaining;
    }
}
