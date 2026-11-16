package dev.jhonnik.newyear.flower.attack;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FlowerAttackPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_FLOWER_ATTACK;

    @SerializedName("flowerId")
    private UUID flowerId;
    @SerializedName("attacking")
    private boolean attacking;
}
