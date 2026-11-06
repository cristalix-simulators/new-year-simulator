package dev.jhonnik.newyear.recycler.config;

import dev.matswuuu.simulator.rare.Rarity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class RecyclerConfig {

    @NotBlank
    private String inputTextureBaseUrl;

    @Valid
    @NotEmpty
    private List<@Valid RecyclerStationConfig> flowers;

    @Valid
    @NotEmpty
    private List<@Valid RecyclerStationConfig> wood;

    @NotEmpty
    private Map<@NotNull Rarity, @NotBlank String> paintByRarity;

    @NotBlank
    private String paperName;
}
