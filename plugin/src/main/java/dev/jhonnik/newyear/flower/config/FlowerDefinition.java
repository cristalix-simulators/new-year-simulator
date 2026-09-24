package dev.jhonnik.newyear.flower.config;

import dev.jhonnik.newyear.flower.Flower;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.bukkit.Material;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class FlowerDefinition implements GameObjectDefinition<Flower>, HasRarityDefinition {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @Valid
    @NotNull
    private ModelDisplay modelDisplay;

    @NotNull
    private Rarity rarity;

    @DecimalMin("0.0")
    private double spawnWeight;

    @NotNull
    @DurationMin(millis = 100)
    private Duration harvestDuration;

    @NotNull
    @DurationMin(millis = 100)
    private Duration recycleDuration;

    @Override
    public Display getDisplay() {
        return modelDisplay;
    }
}
