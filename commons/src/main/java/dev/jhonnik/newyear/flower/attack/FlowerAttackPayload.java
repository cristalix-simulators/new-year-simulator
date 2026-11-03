package dev.jhonnik.newyear.flower.attack;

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

    public static final String CHANNEL = "sim:flower-attack";

    private UUID flowerId;
    private boolean attacking;
}
