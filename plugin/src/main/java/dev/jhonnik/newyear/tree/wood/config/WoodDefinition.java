package dev.jhonnik.newyear.tree.wood.config;

import dev.jhonnik.newyear.tree.Wood;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;

@Data
public class WoodDefinition implements GameObjectDefinition<Wood> {

    @NotBlank
    private String name;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @Valid
    @NotNull
    private ItemDisplay itemDisplay;

    @NotNull
    @DurationMin(millis = 100)
    private Duration recycleDuration;

    @Override
    public Display getDisplay() {
        return itemDisplay;
    }
}
