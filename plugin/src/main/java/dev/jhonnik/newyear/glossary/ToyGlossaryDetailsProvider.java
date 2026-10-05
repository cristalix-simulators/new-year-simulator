package dev.jhonnik.newyear.glossary;

import dev.jhonnik.newyear.toy.config.ToyDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.glossary.GlossaryDetailsProvider;
import dev.matswuuu.simulator.glossary.GlossaryObjectDetails;
import dev.matswuuu.simulator.world.SimulatorWorldService;

import java.util.LinkedHashMap;
import java.util.Map;

public class ToyGlossaryDetailsProvider implements GlossaryDetailsProvider {

    private final GameObjectService gameObjectService;
    private final SimulatorWorldService worldService;

    public ToyGlossaryDetailsProvider(GameObjectService gameObjectService, SimulatorWorldService worldService) {
        this.gameObjectService = gameObjectService;
        this.worldService = worldService;
    }

    @Override
    public Map<String, GlossaryObjectDetails> getDetails() {
        Map<String, GlossaryObjectDetails> details = new LinkedHashMap<>();

        for (ToyDefinition definition : gameObjectService.getAllDefinitions(ToyDefinition.class)) {
            String worldId = definition.getWorldId();

            if (worldService.getWorld(worldId).isEmpty()) {
                throw new IllegalStateException(
                        "Unknown toy world. toy=%s, worldId=%s".formatted(definition.getName(), worldId)
                );
            }

            details.put(
                    definition.getName(),
                    GlossaryObjectDetails.builder()
                            .worldId(worldId)
                            .build()
            );
        }

        return details;
    }
}
