package dev.jhonnik.newyear.tool.config;

import dev.jhonnik.newyear.tool.Tool;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.display.Display;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Data
public class ToolDefinition implements GameObjectDefinition<Tool> {

    @NotBlank
    private String name;

    private String donateProductId;

    @DecimalMin("1.0")
    private double elfWorkSpeedMultiplier = 1.0;

    @DurationMin(millis = 1)
    private Duration useCooldown;

    @NotBlank
    private String category;

    @NotBlank
    private String displayName;

    @NotBlank
    private String description;

    @Valid
    @NotNull
    private ItemDisplay itemDisplay;

    @NotEmpty
    private Map<String, @Valid ToolUpgradeDefinition> upgrades = new LinkedHashMap<>();

    @Override
    public Display getDisplay() {
        return itemDisplay;
    }

    public Optional<ToolUpgradeDefinition> getUpgrade(String upgradeId) {
        return Optional.ofNullable(upgrades.get(upgradeId));
    }
}
