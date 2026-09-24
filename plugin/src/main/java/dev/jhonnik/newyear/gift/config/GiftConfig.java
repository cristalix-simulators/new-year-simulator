package dev.jhonnik.newyear.gift.config;

import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

@Data
public class GiftConfig implements GameObjectConfig {

    @Valid
    @NotEmpty
    private Set<GiftDefinition> gifts;

    @Valid
    @NotNull
    private GiftPriceBonusesDefinition priceBonuses;

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return gifts;
    }
}
