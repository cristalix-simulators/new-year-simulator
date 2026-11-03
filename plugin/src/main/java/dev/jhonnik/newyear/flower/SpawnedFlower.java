package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.flower.visual.FlowerVisualObject;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.Getter;
import lombok.Setter;

@Getter
public class SpawnedFlower {

    private final FlowerPoint point;
    private final FlowerVisualObject visualObject;
    private FlowerDefinition definition;

    @Setter
    private boolean spawned;

    @Setter
    private long respawnAt;

    private BigNumber health = BigNumber.ZERO;
    private BigNumber maxHealth = BigNumber.ZERO;

    public SpawnedFlower(
            FlowerPoint point,
            FlowerVisualObject visualObject
    ) {
        this.point = point;
        this.visualObject = visualObject;
    }

    public void setDefinition(FlowerDefinition definition) {
        BigNumber configuredHealth = definition.getMaxHealth();
        if (configuredHealth == null || !Double.isFinite(configuredHealth.getMantissa())
                || configuredHealth.lessThanOrEqual(BigNumber.ZERO)) {
            throw new IllegalArgumentException("Flower health must be finite and positive: " + definition.getName());
        }
        this.definition = definition;
        maxHealth = configuredHealth;
        resetHealth();
    }

    public BigNumber damage(BigNumber amount) {
        if (!spawned || isDestroyed()) {
            return BigNumber.ZERO;
        }
        if (amount == null || !Double.isFinite(amount.getMantissa())
                || amount.lessThanOrEqual(BigNumber.ZERO)) {
            throw new IllegalArgumentException("Flower damage must be finite and positive");
        }
        BigNumber removed = amount.atMost(health);
        health = health.subtract(removed).atLeast(BigNumber.ZERO);
        visualObject.setHealth(health, maxHealth);
        return removed;
    }

    public boolean isDestroyed() {
        return health.lessThanOrEqual(BigNumber.ZERO);
    }

    public void resetHealth() {
        health = maxHealth;
        visualObject.setHealth(health, maxHealth);
    }
}
