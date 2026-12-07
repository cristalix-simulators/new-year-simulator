package dev.jhonnik.newyear.abuse.config;

import dev.matswuuu.simulator.visual.display.Display;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * The banners of the abuse roulette in the world.
 */
@Data
public class AbuseBannerConfig {

    private boolean enabled = false;

    @NotEmpty
    private List<@NotNull @Valid Banner> banners = new ArrayList<>();
    /**
     * Price shown on the button, the donate menu charges it.
     */
    @Min(1)
    private int price;
    /**
     * The picture in the middle.
     */
    @NotNull
    private Display display;

    @Data
    public static class Banner {

        /**
         * Map point of the banner.
         */
        @NotBlank
        private String location;

    }

}
