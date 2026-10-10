package dev.jhonnik.newyear.santa.config;

import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class SantaRewardEntryDefinition {

    @NotBlank
    private String id;

    @Min(1)
    private int weight = 1;

    @Valid
    @NotEmpty
    private List<@NotNull @Valid Reward> rewards;
}
