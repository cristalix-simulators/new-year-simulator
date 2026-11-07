package dev.jhonnik.newyear.flower.attack;

import com.google.gson.annotations.SerializedName;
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

    @SerializedName("flowerId")
    private UUID flowerId;
    @SerializedName("attacking")
    private boolean attacking;
    @SerializedName("health")
    private BigNumber health;
    @SerializedName("maxHealth")
    private BigNumber maxHealth;
    @SerializedName("totalCooldownMillis")
    private long totalCooldownMillis;
    @SerializedName("remainingCooldownMillis")
    private long remainingCooldownMillis;
}
