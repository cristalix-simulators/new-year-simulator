package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GiftVisualPayload {
    public static final String CHANNEL = "sim:g-visuals";
    private List<View> players;

    @Data
    @NoArgsConstructor
    public static class View {
        private UUID playerId;
        private int entityId;
        private ModelDisplay display;
        private double charge;
        private UUID attemptId;
        private double flightTicks;
        private GiftThrowSettings settings;
        private double power;
        private double x, y, z;
        private double velocityX, velocityY, velocityZ;
    }
}
