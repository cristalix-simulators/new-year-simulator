package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.Gift;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class GiftThrowStatePayload {

    public static final String CHANNEL = "sim:g-throw-state";

    private UUID attemptId;
    private State state;
    private String message = "";

    private Gift gift;
    private GiftThrowSettings settings;
    private List<GiftThrowTarget> targets = new ArrayList<>();

    private double x;
    private double y;
    private double z;

    private double velocityX;
    private double velocityY;
    private double velocityZ;

    public enum State {
        CHARGING,
        FLYING,
        CANCELLED,
        REJECTED
    }
}