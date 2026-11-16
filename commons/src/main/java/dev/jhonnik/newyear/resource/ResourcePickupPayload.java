package dev.jhonnik.newyear.resource;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ResourcePickupPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_RESOURCE_PICKUP;

    @SerializedName("key")
    private String key;
    @SerializedName("item")
    private GameObject item;
    @SerializedName("amount")
    private int amount;
    @SerializedName("snowflakes")
    private BigNumber snowflakes;
    @SerializedName("totalCollected")
    private long totalCollected;
}
