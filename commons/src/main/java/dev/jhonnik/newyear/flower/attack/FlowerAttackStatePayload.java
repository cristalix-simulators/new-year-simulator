package dev.jhonnik.newyear.flower.attack;

import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FlowerAttackStatePayload {

    public static final String CHANNEL = "sim:fl-attack-state";

    private UUID flowerId;
    private boolean attacking;
    private BigNumber health;
    private BigNumber maxHealth;
    private long totalCooldownMillis;
    private long remainingCooldownMillis;
}
