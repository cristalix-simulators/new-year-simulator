package dev.jhonnik.newyear.resource;

import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.number.BigNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ResourcePickupPayload {

    public static final String CHANNEL = "sim:resource-pickup";

    private String key;
    private GameObject item;
    private int amount;
    private BigNumber snowflakes;
}
