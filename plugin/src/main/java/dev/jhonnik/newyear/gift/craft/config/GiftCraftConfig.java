package dev.jhonnik.newyear.gift.craft.config;

import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class GiftCraftConfig {

    @NotBlank
    private String assetBaseUrl;

    @NotEmpty
    private Map<Rarity, String> wrappingSpritesheets;

    @Valid
    private GiftCraftFramesConfig wrappingFrames = new GiftCraftFramesConfig();

    @Valid
    private List<GiftCraftStationDefinition> stations;
}