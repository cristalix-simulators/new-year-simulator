package dev.jhonnik.newyear.flower.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Data
public class FlowerConfig implements GameObjectConfig {

    @Valid
    @NotNull
    private FlowerBloomConfig bloom = new FlowerBloomConfig();

    @Valid
    @NotEmpty
    private List<FlowerSpawnPointDefinition> spawnPoints;

    @NotNull
    @DurationMin(seconds = 1)
    private Duration respawnInterval;

    @Valid
    @NotEmpty
    private Set<FlowerDefinition> flowers;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return flowers;
    }
}
