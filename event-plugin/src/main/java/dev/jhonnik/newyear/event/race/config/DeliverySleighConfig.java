package dev.jhonnik.newyear.event.race.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * The part of the gift delivery config that the race needs: the racers fly the sleigh of the delivery.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class DeliverySleighConfig {

    @Valid
    @NotNull
    private Sleigh sleigh;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Sleigh {

        private double modelYaw = 180;

        @NotNull
        @Size(min = 3, max = 3)
        private double[] riderOffset = {-8, -2, 9};

        @Valid
        @NotNull
        private ModelDisplay model;

    }

}
