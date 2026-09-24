package dev.jhonnik.newyear.gift.craft.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class GiftCraftStationDefinition {

    @NotBlank
    private String key;

    @NotBlank
    private String point;

    @Min(1)
    private int level;

    @NotBlank
    private String text;

    @Size(min = 2, max = 2)
    private double[] size = new double[] {3.75, 1.0};

    private String texture;
}