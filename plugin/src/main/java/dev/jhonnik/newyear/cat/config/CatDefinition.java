package dev.jhonnik.newyear.cat.config;

import dev.jhonnik.newyear.cat.CatPayload;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CatDefinition {

    @NotBlank
    private String title;

    @NotBlank
    private String texture;

    @Min(1)
    @Max(256)
    private int frames = 4;

    @Min(1)
    private int frameDurationMs = 160;

    @NotNull
    private CatPayload.Source source = CatPayload.Source.REWARD;

    @Min(0)
    @Max(1_000_000_000_000L)
    private long price;

    private String description = "";
    private String productId;

    @AssertTrue(message = "Snowflake cats must have a positive price")
    public boolean isPriceValid() {
        return source != CatPayload.Source.SNOWFLAKES || price > 0;
    }

    @AssertTrue(message = "Donate cats must specify productId")
    public boolean isProductValid() {
        return source != CatPayload.Source.DONATE || productId != null && !productId.isBlank();
    }
}