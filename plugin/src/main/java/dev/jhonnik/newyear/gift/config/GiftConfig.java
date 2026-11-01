package dev.jhonnik.newyear.gift.config;

import dev.jhonnik.newyear.gift.GiftWrapping;
import dev.matswuuu.simulator.game.GameObjectConfig;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Collection;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

@Data
public class GiftConfig implements GameObjectConfig {

    @Valid
    @NotEmpty
    private Set<GiftDefinition> gifts;

    @Valid
    @NotNull
    private GiftPriceBonusesDefinition priceBonuses;

    @Valid
    @NotNull
    private Map<GiftWrapping, ModelDisplay> wrappingModels = new EnumMap<>(GiftWrapping.class);

    @Override
    public Collection<? extends GameObjectDefinition<?>> getDefinitions() {
        return gifts;
    }
}
