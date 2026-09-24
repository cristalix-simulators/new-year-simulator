package dev.jhonnik.newyear.gift.craft.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GiftCraftFramesConfig {

    @Min(1)
    private int frameWidth = 372;

    @Min(1)
    private int frameHeight = 372;

    @Min(1)
    private int frameCount = 6;

    @NotBlank
    private String layout = "VERTICAL";
}